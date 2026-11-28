package io.github.gautamcoder4019k.sharekit.transfer.transport

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class NsdDiscovery(context: Context) : ServiceDiscovery {
    private val nsd = context.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val executor = Executors.newSingleThreadExecutor()

    override fun browse(): Flow<List<ServiceRecord>> = callbackFlow {
        val found = mutableMapOf<String, ServiceRecord>()
        val resolving = mutableMapOf<String, Any>()

        fun publish(name: String, record: ServiceRecord?) {
            synchronized(found) {
                if (record == null) found.remove(name) else found[name] = record
                trySend(found.values.toList())
            }
        }

        val discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                close(IllegalStateException("Discovery failed ($errorCode)"))
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit

            override fun onServiceFound(info: NsdServiceInfo) {
                val name = info.serviceName
                synchronized(resolving) { if (name in resolving) return }
                if (Build.VERSION.SDK_INT >= 34) {
                    val callback = object : NsdManager.ServiceInfoCallback {
                        override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) = Unit
                        override fun onServiceUpdated(updated: NsdServiceInfo) = publish(name, updated.toRecord())
                        override fun onServiceLost() = publish(name, null)
                        override fun onServiceInfoCallbackUnregistered() = Unit
                    }
                    synchronized(resolving) { resolving[name] = callback }
                    nsd.registerServiceInfoCallback(info, executor, callback)
                } else {
                    synchronized(resolving) { resolving[name] = Unit }
                    @Suppress("DEPRECATION")
                    nsd.resolveService(
                        info,
                        object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                                synchronized(resolving) { resolving.remove(name) }
                            }
                            override fun onServiceResolved(serviceInfo: NsdServiceInfo) = publish(name, serviceInfo.toRecord())
                        },
                    )
                }
            }

            override fun onServiceLost(info: NsdServiceInfo) {
                val name = info.serviceName
                val callback = synchronized(resolving) { resolving.remove(name) }
                if (Build.VERSION.SDK_INT >= 34 && callback is NsdManager.ServiceInfoCallback) {
                    runCatching { nsd.unregisterServiceInfoCallback(callback) }
                }
                publish(name, null)
            }
        }

        trySend(emptyList())
        nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        awaitClose {
            runCatching { nsd.stopServiceDiscovery(discoveryListener) }
            if (Build.VERSION.SDK_INT >= 34) {
                synchronized(resolving) { resolving.values.toList() }
                    .filterIsInstance<NsdManager.ServiceInfoCallback>()
                    .forEach { runCatching { nsd.unregisterServiceInfoCallback(it) } }
            }
        }
    }

    override suspend fun register(advertisement: Advertisement, port: Int): Registration {
        val info = NsdServiceInfo().apply {
            serviceName = advertisement.deviceId
            serviceType = SERVICE_TYPE
            setPort(port)
            advertisement.toTxt().forEach { (key, value) -> setAttribute(key, value) }
        }
        val listener = suspendCancellableCoroutine { continuation ->
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                    if (continuation.isActive) continuation.resume(this)
                }
                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    if (continuation.isActive) continuation.resumeWithException(IllegalStateException("Registration failed ($errorCode)"))
                }
                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
            }
            nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
        return Registration { runCatching { nsd.unregisterService(listener) } }
    }

    private fun NsdServiceInfo.toRecord(): ServiceRecord? {
        val txt = attributes.mapValues { (_, value) -> value?.decodeToString() ?: "" }
        val advertisement = advertisementFromTxt(txt) ?: return null
        val host = if (Build.VERSION.SDK_INT >= 34) {
            hostAddresses.firstOrNull { it is java.net.Inet4Address }?.hostAddress ?: hostAddresses.firstOrNull()?.hostAddress
        } else {
            @Suppress("DEPRECATION")
            host?.hostAddress
        } ?: return null
        return ServiceRecord(advertisement, host, port)
    }
}
