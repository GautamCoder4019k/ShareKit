package io.github.gautamcoder4019k.sharekit.transfer.transport

import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pGroup
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.net.wifi.p2p.nsd.WifiP2pDnsSdServiceInfo
import android.net.wifi.p2p.nsd.WifiP2pDnsSdServiceRequest
import android.os.Looper
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

data class WifiDirectGroup(val networkName: String, val passphrase: String, val port: Int)

data class WifiDirectEndpoint(val group: WifiDirectGroup) : Endpoint

class WifiDirectException(val reason: Int) : Exception("Wi-Fi Direct request failed (${reasonName(reason)})")

private fun reasonName(reason: Int) = when (reason) {
    WifiP2pManager.P2P_UNSUPPORTED -> "unsupported"
    WifiP2pManager.BUSY -> "busy"
    WifiP2pManager.NO_SERVICE_REQUESTS -> "no service requests"
    else -> "error"
}

private const val TXT_PORT = "port"
private const val TXT_SSID = "ssid"
private const val TXT_PSK = "psk"
private val PEER_TTL = 45.seconds
private val DISCOVERY_INTERVAL = 15.seconds
private val GROUP_TIMEOUT = 10.seconds

@SuppressLint("MissingPermission")
@TargetApi(29)
class WifiDirectTransport(private val context: Context) : Transport {
    override val name = "wifi-direct"

    private val manager: WifiP2pManager? = context.getSystemService(WifiP2pManager::class.java)
    private val channel: WifiP2pManager.Channel? by lazy { manager?.initialize(context, Looper.getMainLooper(), null) }
    private val calls = Mutex()
    private val lan = LanTransport(GroupAdvertiser())
    private var hostedGroup: WifiDirectGroup? = null
    private var localService: WifiP2pDnsSdServiceInfo? = null

    /** The group this device is hosting, with the port it accepts transfers on; null when not hosting. */
    val hosted: StateFlow<WifiDirectGroup?>
        field = MutableStateFlow<WifiDirectGroup?>(null)

    private fun ready(): Pair<WifiP2pManager, WifiP2pManager.Channel> {
        if (!WifiDirectPermissions.isSupported(context)) throw UnsupportedOperationException("Wi-Fi Direct is not available")
        if (!WifiDirectPermissions.isGranted(context)) throw SecurityException("Nearby devices permission not granted")
        val manager = manager ?: throw UnsupportedOperationException("Wi-Fi Direct is not available")
        return manager to (channel ?: throw UnsupportedOperationException("Wi-Fi Direct is not available"))
    }

    override fun discover(): Flow<List<DiscoveredPeer>> {
        if (!WifiDirectPermissions.isSupported(context) || !WifiDirectPermissions.isGranted(context)) return emptyFlow()
        return callbackFlow {
            val (manager, channel) = ready()
            val seen = MutableStateFlow<Map<String, Pair<DiscoveredPeer, TimeSource.Monotonic.ValueTimeMark>>>(emptyMap())
            manager.setDnsSdResponseListeners(
                channel,
                { _, _, _ -> },
                { domain, txt, _ ->
                    if (!domain.contains(SERVICE_TYPE)) return@setDnsSdResponseListeners
                    val peer = txt.toPeer() ?: return@setDnsSdResponseListeners
                    seen.update { it + (peer.advertisement.deviceId to (peer to TimeSource.Monotonic.markNow())) }
                },
            )
            val request = WifiP2pDnsSdServiceRequest.newInstance()
            launch {
                seen.collect { all -> trySend(all.values.map { it.first }) }
            }
            launch {
                calls.withLock { action { manager.addServiceRequest(channel, request, it) } }
                while (true) {
                    runCatching { calls.withLock { action { manager.discoverServices(channel, it) } } }
                    delay(DISCOVERY_INTERVAL)
                    seen.update { all -> all.filterValues { (_, at) -> at.elapsedNow() < PEER_TTL } }
                }
            }
            awaitClose {
                manager.removeServiceRequest(channel, request, null)
                manager.stopPeerDiscovery(channel, null)
            }
        }
    }

    override suspend fun host(advertisement: Advertisement, onConnection: suspend (Connection) -> Unit): Hosting {
        val (manager, channel) = ready()
        val networkName = "DIRECT-${randomText(2)}-ShareKit"
        val passphrase = randomText(16)
        calls.withLock {
            runCatching { action { manager.removeGroup(channel, it) } }
            val config = WifiP2pConfig.Builder()
                .setNetworkName(networkName)
                .setPassphrase(passphrase)
                .build()
            action { manager.createGroup(channel, config, it) }
        }
        val active = MutableStateFlow(0)
        val hosting = try {
            withTimeout(GROUP_TIMEOUT) {
                while (requestGroup(manager, channel)?.networkName != networkName) delay(250)
            }
            hostedGroup = WifiDirectGroup(networkName, passphrase, 0)
            lan.host(advertisement) { connection ->
                active.update { it + 1 }
                try {
                    onConnection(connection)
                } finally {
                    active.update { it - 1 }
                }
            }
        } catch (e: Exception) {
            calls.withLock { runCatching { action { manager.removeGroup(channel, it) } } }
            throw e
        }
        return object : Hosting {
            override suspend fun stop() {
                hosting.stop()
                active.first { it == 0 }
                calls.withLock { runCatching { action { manager.removeGroup(channel, it) } } }
            }
        }
    }

    override suspend fun connect(peer: DiscoveredPeer): Connection {
        val group = (peer.endpoint as? WifiDirectEndpoint)?.group ?: throw IllegalArgumentException("Not a Wi-Fi Direct peer")
        val (manager, channel) = ready()
        val info = CompletableDeferred<WifiP2pInfo>()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                manager.requestConnectionInfo(channel) { current ->
                    if (current != null && current.groupFormed && !current.isGroupOwner && current.groupOwnerAddress != null) info.complete(current)
                }
            }
        }
        context.registerReceiver(receiver, IntentFilter(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION))
        try {
            calls.withLock {
                runCatching { action { manager.stopPeerDiscovery(channel, it) } }
                runCatching { action { manager.cancelConnect(channel, it) } }
                runCatching { action { manager.removeGroup(channel, it) } }
                val config = WifiP2pConfig.Builder()
                    .setNetworkName(group.networkName)
                    .setPassphrase(group.passphrase)
                    .build()
                action { manager.connect(channel, config, it) }
            }
            val owner = withTimeout(30.seconds) { info.await() }.groupOwnerAddress.hostAddress ?: throw WifiDirectException(WifiP2pManager.ERROR)
            val connection = lan.connect(DiscoveredPeer(peer.advertisement, LanEndpoint(owner, group.port)))
            return object : Connection by connection {
                override suspend fun close() {
                    connection.close()
                    calls.withLock { runCatching { action { manager.removeGroup(channel, it) } } }
                }
            }
        } catch (e: Exception) {
            calls.withLock { runCatching { action { manager.removeGroup(channel, it) } } }
            throw e
        } finally {
            context.unregisterReceiver(receiver)
        }
    }

    private inner class GroupAdvertiser : ServiceDiscovery {
        override fun browse(): Flow<List<ServiceRecord>> = flow { }

        override suspend fun register(advertisement: Advertisement, port: Int): Registration {
            val (manager, channel) = ready()
            val group = hostedGroup ?: throw IllegalStateException("No Wi-Fi Direct group")
            val txt = advertisement.toTxt() + mapOf(TXT_PORT to port.toString(), TXT_SSID to group.networkName, TXT_PSK to group.passphrase)
            val service = WifiP2pDnsSdServiceInfo.newInstance(advertisement.deviceId, SERVICE_TYPE, txt)
            calls.withLock {
                localService?.let { old -> runCatching { action { manager.removeLocalService(channel, old, it) } } }
                action { manager.addLocalService(channel, service, it) }
            }
            localService = service
            hosted.value = group.copy(port = port)
            return Registration {
                hosted.value = null
                calls.withLock { runCatching { action { manager.removeLocalService(channel, service, it) } } }
                localService = null
            }
        }
    }

    private suspend fun requestGroup(manager: WifiP2pManager, channel: WifiP2pManager.Channel): WifiP2pGroup? = suspendCancellableCoroutine { continuation ->
        manager.requestGroupInfo(channel) { continuation.resume(it) }
    }

    private suspend fun action(call: (WifiP2pManager.ActionListener) -> Unit) = suspendCancellableCoroutine { continuation ->
        call(
            object : WifiP2pManager.ActionListener {
                override fun onSuccess() = continuation.resume(Unit)

                override fun onFailure(reason: Int) = continuation.resumeWithException(WifiDirectException(reason))
            },
        )
    }

    private fun Map<String, String>.toPeer(): DiscoveredPeer? {
        val advertisement = advertisementFromTxt(this) ?: return null
        val port = get(TXT_PORT)?.toIntOrNull() ?: return null
        val ssid = get(TXT_SSID) ?: return null
        val psk = get(TXT_PSK) ?: return null
        return DiscoveredPeer(advertisement, WifiDirectEndpoint(WifiDirectGroup(ssid, psk, port)))
    }

    private fun randomText(length: Int): String {
        val alphabet = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..length).map { alphabet[Random.nextInt(alphabet.length)] }.joinToString("")
    }
}
