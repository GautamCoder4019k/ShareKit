package io.github.gautamcoder4019k.sharekit.data.transfer

import io.github.gautamcoder4019k.sharekit.core.flow.safeCatch
import io.github.gautamcoder4019k.sharekit.data.history.HistoryRepository
import io.github.gautamcoder4019k.sharekit.data.models.DeviceType
import io.github.gautamcoder4019k.sharekit.data.models.Direction
import io.github.gautamcoder4019k.sharekit.data.models.TransferRecord
import io.github.gautamcoder4019k.sharekit.data.models.TransferStatus
import io.github.gautamcoder4019k.sharekit.data.settings.SettingsRepository
import io.github.gautamcoder4019k.sharekit.transfer.crypto.Sodium
import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingRequest
import io.github.gautamcoder4019k.sharekit.transfer.engine.OutgoingFile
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.core.annotation.Single
import kotlin.time.Clock

data class NearbyPeer(val id: String, val name: String, val type: DeviceType)

class PeerUnavailableException : Exception("That device is no longer nearby")

interface TransferRepository {
    val receivedFolderLabel: String

    fun nearby(): Flow<List<NearbyPeer>>

    fun incoming(): Flow<IncomingRequest>

    suspend fun startReceiving()

    suspend fun stopReceiving()

    suspend fun send(peerId: String, files: List<OutgoingFile>): Transfer
}

@Single(binds = [TransferRepository::class])
class EngineTransferRepository(
    private val platform: TransferPlatform,
    private val settings: SettingsRepository,
    private val history: HistoryRepository,
) : TransferRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val peers = MutableStateFlow<List<DiscoveredPeer>>(emptyList())

    private val engine = scope.async(start = CoroutineStart.LAZY) {
        Sodium.init()
        val stored = withContext(Dispatchers.IO) { IdentityStore.loadOrCreate(platform.dataDirectory) }
        val device = DeviceInfo(stored.deviceId, settings.settings.value.deviceName, platform.deviceType)
        TransferEngine(stored.identity, device, CombinedTransport(listOf(LanTransport(platform.discovery)) + platform.offlineTransports) { transport, error -> println("ShareKit ${transport.name}: $error") }, scope).also { engine ->
            scope.launch { engine.incoming.collect { record(it.transfer) } }
        }
    }

    override val receivedFolderLabel: String get() = platform.receivedFolderLabel

    override fun nearby(): Flow<List<NearbyPeer>> = flow { emitAll(engine.await().nearby()) }
        .onEach { peers.value = it }
        .map { found -> found.map { NearbyPeer(it.advertisement.deviceId, it.advertisement.name, deviceTypeOf(it.advertisement.type)) } }
        .safeCatch { emit(emptyList()) }

    override fun incoming(): Flow<IncomingRequest> = flow { emitAll(engine.await().incoming) }

    override suspend fun startReceiving() = engine.await().startReceiving(platform.incomingStore)

    override suspend fun stopReceiving() {
        if (engine.isCompleted) engine.await().stopReceiving()
    }

    override suspend fun send(peerId: String, files: List<OutgoingFile>): Transfer {
        val peer = peers.value.firstOrNull { it.advertisement.deviceId == peerId } ?: throw PeerUnavailableException()
        return engine.await().send(peer, files).also { record(it) }
    }

    private fun record(transfer: Transfer) {
        scope.launch {
            val done = transfer.progress.first { it.status.isFinished }
            if (done.files.isNotEmpty()) history.add(done.toRecord())
        }
    }

    private fun TransferProgress.toRecord(): TransferRecord {
        val first = files.first().name
        val title = if (files.size == 1) first else "$first and ${files.size - 1} more"
        val time = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).time
        return TransferRecord(
            id = transferId,
            title = title,
            deviceName = peer?.name ?: "Unknown device",
            direction = if (direction == TransferDirection.Outgoing) Direction.Sent else Direction.Received,
            sizeBytes = bytesTotal,
            time = "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}",
            today = true,
            status = when (status) {
                is io.github.gautamcoder4019k.sharekit.transfer.engine.TransferStatus.Completed -> TransferStatus.Done
                is io.github.gautamcoder4019k.sharekit.transfer.engine.TransferStatus.Declined -> TransferStatus.Declined
                else -> if (bytesDone > 0) TransferStatus.Partial else TransferStatus.Stopped
            },
        )
    }

    private fun deviceTypeOf(type: String) = when (type) {
        "tablet" -> DeviceType.Tablet
        "laptop" -> DeviceType.Laptop
        "desktop" -> DeviceType.Desktop
        else -> DeviceType.Phone
    }
}
