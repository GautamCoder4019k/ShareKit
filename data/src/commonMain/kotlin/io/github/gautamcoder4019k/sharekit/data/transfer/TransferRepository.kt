package io.github.gautamcoder4019k.sharekit.data.transfer

import io.github.gautamcoder4019k.sharekit.core.flow.safeCatch
import io.github.gautamcoder4019k.sharekit.data.history.HistoryRepository
import io.github.gautamcoder4019k.sharekit.data.models.DeviceType
import io.github.gautamcoder4019k.sharekit.data.models.Direction
import io.github.gautamcoder4019k.sharekit.data.models.NetworkInvite
import io.github.gautamcoder4019k.sharekit.data.models.SavedFile
import io.github.gautamcoder4019k.sharekit.data.models.TransferRecord
import io.github.gautamcoder4019k.sharekit.data.models.TransferStatus
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.data.settings.SettingsRepository
import io.github.gautamcoder4019k.sharekit.data.trust.TrustRepository
import io.github.gautamcoder4019k.sharekit.data.trust.deviceTypeOf
import io.github.gautamcoder4019k.sharekit.transfer.crypto.Sodium
import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingRequest
import io.github.gautamcoder4019k.sharekit.transfer.engine.OutgoingFile
import io.github.gautamcoder4019k.sharekit.transfer.engine.PeerTrust
import io.github.gautamcoder4019k.sharekit.transfer.engine.Transfer
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferDirection
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferEngine
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferProgress
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeviceInfo
import io.github.gautamcoder4019k.sharekit.transfer.transport.CombinedTransport
import io.github.gautamcoder4019k.sharekit.transfer.transport.DiscoveredPeer
import io.github.gautamcoder4019k.sharekit.transfer.transport.LanTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import kotlin.time.Clock

data class NearbyPeer(val id: String, val name: String, val type: DeviceType, val trusted: Boolean)

class PeerUnavailableException : Exception("That device is no longer nearby")

interface TransferRepository {
    val receivedFolderLabel: String

    /** The network others can join to reach this device while it is receiving, if it hosts one. */
    val networkInvite: Flow<NetworkInvite?>

    fun nearby(): Flow<List<NearbyPeer>>

    fun incoming(): Flow<IncomingRequest>

    suspend fun startReceiving()

    /** Text received in [transferId], shown to the user instead of being saved. */
    fun receivedText(transferId: String): String?

    suspend fun stopReceiving()

    suspend fun send(peerId: String, files: List<OutgoingFile>): Transfer
}

@Single(binds = [TransferRepository::class])
class EngineTransferRepository(
    private val platform: TransferPlatform,
    private val settings: SettingsRepository,
    private val history: HistoryRepository,
    private val trust: TrustRepository,
) : TransferRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val peers = MutableStateFlow<List<DiscoveredPeer>>(emptyList())

    private val engine = scope.async(start = CoroutineStart.LAZY) {
        Sodium.init()
        val stored = withContext(Dispatchers.IO) { IdentityStore.loadOrCreate(platform.dataDirectory) }
        val device = DeviceInfo(stored.deviceId, settings.settings.value.deviceName, platform.deviceType)
        val transport = CombinedTransport(listOf(LanTransport(platform.discovery)) + platform.offlineTransports) { transport, error -> println("ShareKit ${transport.name}: $error") }
        TransferEngine(
            identity = stored.identity,
            device = device,
            transport = transport,
            scope = scope,
            trustStore = trust,
            acceptsFrom = { peerTrust -> settings.settings.value.visibility == Visibility.Everyone || peerTrust == PeerTrust.Trusted },
        ).also { engine ->
            scope.launch { engine.incoming.collect { record(it.transfer) } }
            scope.launch {
                settings.settings.map { it.deviceName }.distinctUntilChanged().collect { name -> runCatching { engine.rename(name) } }
            }
        }
    }

    override val receivedFolderLabel: String get() = platform.receivedFolderLabel

    override val networkInvite: Flow<NetworkInvite?> get() = platform.networkInvite

    override fun nearby(): Flow<List<NearbyPeer>> = flow { emitAll(engine.await().nearby()) }
        .onEach { peers.value = it }
        .combine(trust.devices) { found, trusted ->
            val trustedIds = trusted.mapTo(mutableSetOf()) { it.deviceId }
            found.map { NearbyPeer(it.advertisement.deviceId, it.advertisement.name, deviceTypeOf(it.advertisement.type), it.advertisement.deviceId in trustedIds) }
        }
        .safeCatch { emit(emptyList()) }

    override fun incoming(): Flow<IncomingRequest> = flow { emitAll(engine.await().incoming) }

    private val notes = MutableStateFlow<Map<String, String>>(emptyMap())
    private val incomingStore by lazy { TextNoteStore(platform.incomingStore) { id, text -> notes.update { it + (id to text) } } }

    override suspend fun startReceiving() = engine.await().startReceiving(incomingStore)

    override fun receivedText(transferId: String): String? = notes.value[transferId]

    override suspend fun stopReceiving() {
        if (engine.isCompleted) engine.await().stopReceiving()
    }

    override suspend fun send(peerId: String, files: List<OutgoingFile>): Transfer {
        val peer = peers.value.firstOrNull { it.advertisement.deviceId == peerId } ?: throw PeerUnavailableException()
        val locations = files.map { it.reopenLocation() }
        return engine.await().send(peer, files).also { record(it, locations) }
    }

    private fun record(transfer: Transfer, sentFrom: List<String?> = emptyList()) {
        scope.launch {
            val done = transfer.progress.first { it.status.isFinished }
            if (done.files.isNotEmpty()) history.add(done.toRecord(sentFrom))
        }
    }

    private fun TransferProgress.toRecord(sentFrom: List<String?>): TransferRecord {
        val first = files.first().name
        val note = notes.value[transferId]?.takeIf { files.size == 1 }
        val title = when {
            note != null -> "“${note.lineSequence().first().take(60)}”"
            files.size == 1 -> first
            else -> "$first and ${files.size - 1} more"
        }
        return TransferRecord(
            id = transferId,
            title = title,
            deviceName = peer?.name ?: "Unknown device",
            direction = if (direction == TransferDirection.Outgoing) Direction.Sent else Direction.Received,
            sizeBytes = bytesTotal,
            timestamp = Clock.System.now().toEpochMilliseconds(),
            status = when (status) {
                is io.github.gautamcoder4019k.sharekit.transfer.engine.TransferStatus.Completed -> TransferStatus.Done
                is io.github.gautamcoder4019k.sharekit.transfer.engine.TransferStatus.Declined -> TransferStatus.Declined
                else -> if (bytesDone > 0) TransferStatus.Partial else TransferStatus.Stopped
            },
            files = files.mapNotNull { entry -> (savedTo[entry.id] ?: sentFrom.getOrNull(entry.id))?.takeIf { it.isNotBlank() }?.let { SavedFile(entry.name, it) } },
        )
    }
}
