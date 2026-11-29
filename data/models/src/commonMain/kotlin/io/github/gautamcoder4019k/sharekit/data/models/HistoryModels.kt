package io.github.gautamcoder4019k.sharekit.data.models

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Instant

@Serializable
enum class Direction { Sent, Received }

@Serializable
enum class TransferStatus { Done, Partial, Stopped, Declined }

@Serializable
data class SavedFile(val name: String, val location: String)

@Serializable
data class TransferRecord(
    val id: String,
    val title: String,
    val deviceName: String,
    val direction: Direction,
    val sizeBytes: Long,
    val timestamp: Long,
    val status: TransferStatus,
    val files: List<SavedFile> = emptyList(),
) {
    private val local get() = timestamp.toLocalDateTime()

    val today: Boolean get() = local.date == today()

    val time: String
        get() = if (today) {
            "${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
        } else {
            "${local.day} ${local.month.shortName()}"
        }
}

internal fun Long.toLocalDateTime() = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.currentSystemDefault())

internal fun Month.shortName() = name.take(3).lowercase().replaceFirstChar { it.uppercase() }

private fun today(): LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
