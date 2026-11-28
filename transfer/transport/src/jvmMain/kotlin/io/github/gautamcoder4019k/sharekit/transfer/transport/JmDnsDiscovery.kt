package io.github.gautamcoder4019k.sharekit.transfer.transport

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import javax.jmdns.JmDNS
import javax.jmdns.ServiceEvent
import javax.jmdns.ServiceInfo
import javax.jmdns.ServiceListener

private const val JMDNS_TYPE = "$SERVICE_TYPE.local."

class JmDnsDiscovery : ServiceDiscovery {
    private val jmdns: JmDNS by lazy {
        val address = lanAddress()
        JmDNS.create(address, "sharekit-" + address.hostAddress.replace(Regex("[^A-Za-z0-9]"), "-"))
    }

    override fun browse(): Flow<List<ServiceRecord>> = callbackFlow {
        val found = mutableMapOf<String, ServiceRecord>()
        val listener = object : ServiceListener {
            override fun serviceAdded(event: ServiceEvent) {
                jmdns.requestServiceInfo(event.type, event.name, true)
            }

            override fun serviceRemoved(event: ServiceEvent) {
                synchronized(found) {
                    found.remove(event.name)
                    trySend(found.values.toList())
                }
            }

            override fun serviceResolved(event: ServiceEvent) {
                val record = event.info.toRecord() ?: return
                synchronized(found) {
                    found[event.name] = record
                    trySend(found.values.toList())
                }
            }
        }
        trySend(emptyList())
        jmdns.addServiceListener(JMDNS_TYPE, listener)
        awaitClose { jmdns.removeServiceListener(JMDNS_TYPE, listener) }
    }.flowOn(Dispatchers.IO)

    override suspend fun register(advertisement: Advertisement, port: Int): Registration = withContext(Dispatchers.IO) {
        val info = ServiceInfo.create(JMDNS_TYPE, advertisement.deviceId, port, 0, 0, advertisement.toTxt())
        jmdns.registerService(info)
        Registration { withContext(Dispatchers.IO) { jmdns.unregisterService(info) } }
    }

    private fun ServiceInfo.toRecord(): ServiceRecord? {
        val txt = propertyNames.toList().associateWith { getPropertyString(it) ?: "" }
        val advertisement = advertisementFromTxt(txt) ?: return null
        val host = inet4Addresses.firstOrNull()?.hostAddress ?: return null
        return ServiceRecord(advertisement, host, port)
    }

    private fun lanAddress(): InetAddress =
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback && !it.isVirtual && !it.isPointToPoint }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }
            ?: InetAddress.getLocalHost()
}
