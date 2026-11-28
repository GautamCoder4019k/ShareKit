package io.github.gautamcoder4019k.sharekit.data.models

enum class Direction { Sent, Received }

enum class TransferStatus { Done, Partial, Stopped, Declined }

data class TransferRecord(
    val id: String,
    val title: String,
    val deviceName: String,
    val direction: Direction,
    val sizeBytes: Long,
    val time: String,
    val today: Boolean,
    val status: TransferStatus,
)
