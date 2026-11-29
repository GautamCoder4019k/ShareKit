package io.github.gautamcoder4019k.sharekit.transfer.engine

import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeclineReason
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeviceInfo
import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow

enum class TransferDirection { Outgoing, Incoming }

sealed interface TransferStatus {
    data object Connecting : TransferStatus
    data object AwaitingResponse : TransferStatus
    data object Transferring : TransferStatus
    data object Completed : TransferStatus
    data class Declined(val reason: DeclineReason) : TransferStatus
    data class Failed(val message: String) : TransferStatus
    data object Cancelled : TransferStatus

    val isFinished: Boolean get() = this is Completed || this is Declined || this is Failed || this is Cancelled
}

data class TransferProgress(
    val transferId: String,
    val direction: TransferDirection,
    val status: TransferStatus,
    val peer: DeviceInfo? = null,
    val shortCode: String? = null,
    val peerTrust: PeerTrust? = null,
    val files: List<FileEntry> = emptyList(),
    val bytesDone: Long = 0,
    val savedTo: Map<Int, String> = emptyMap(),
) {
    val bytesTotal: Long get() = files.sumOf { it.size }
    val fraction: Float get() = if (bytesTotal == 0L) 0f else bytesDone.toFloat() / bytesTotal
}

class Transfer internal constructor(
    val progress: StateFlow<TransferProgress>,
    internal val job: Job,
) {
    fun cancel() = job.cancel()
}

class IncomingRequest internal constructor(
    val transferId: String,
    val peer: DeviceInfo,
    val shortCode: String,
    val trust: PeerTrust,
    val files: List<FileEntry>,
    val transfer: Transfer,
    private val decision: CompletableDeferred<Boolean>,
) {
    fun accept() = decision.complete(true)

    fun decline() = decision.complete(false)
}
