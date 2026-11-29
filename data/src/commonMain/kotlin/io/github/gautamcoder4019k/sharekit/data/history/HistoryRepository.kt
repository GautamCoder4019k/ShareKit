package io.github.gautamcoder4019k.sharekit.data.history

import io.github.gautamcoder4019k.sharekit.data.models.Direction
import io.github.gautamcoder4019k.sharekit.data.models.TransferRecord
import io.github.gautamcoder4019k.sharekit.data.models.TransferStatus
import io.github.gautamcoder4019k.sharekit.data.storage.JsonFile
import io.github.gautamcoder4019k.sharekit.data.transfer.TransferPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.builtins.ListSerializer
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

interface HistoryRepository {
    val records: StateFlow<List<TransferRecord>>
    fun add(record: TransferRecord)
    fun remove(id: String)
    fun restore(record: TransferRecord, index: Int)
    fun clear()
}

private const val HISTORY_LIMIT = 200

@Single(binds = [HistoryRepository::class])
class StoredHistoryRepository(platform: TransferPlatform) : HistoryRepository {
    private val file = JsonFile(platform.dataDirectory, "history.json", ListSerializer(TransferRecord.serializer()))

    override val records: StateFlow<List<TransferRecord>>
        field = MutableStateFlow(file.read().orEmpty())

    init {
        file.saveChanges(records, CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }

    override fun add(record: TransferRecord) = records.update { (listOf(record) + it).take(HISTORY_LIMIT) }

    override fun remove(id: String) = records.update { list -> list.filterNot { it.id == id } }

    override fun restore(record: TransferRecord, index: Int) = records.update { list ->
        list.toMutableList().apply { add(index.coerceIn(0, size), record) }
    }

    override fun clear() = records.update { emptyList() }
}

class SampleHistoryRepository : HistoryRepository {
    override val records: StateFlow<List<TransferRecord>>
        field = MutableStateFlow(
            listOf(
                TransferRecord("1", "IMG_2042.HEIC and 2 more", "Priya's iPhone", Direction.Sent, 12_400_000, ago(1.hours), TransferStatus.Done),
                TransferRecord("2", "Q3-report-final.pdf", "My MacBook Pro", Direction.Received, 2_100_000, ago(3.hours), TransferStatus.Done),
                TransferRecord("3", "IMG_2045.HEIC and 2 more", "Priya's iPhone", Direction.Received, 12_400_000, ago(5.hours), TransferStatus.Partial),
                TransferRecord("4", "Trip to Coorg", "Arjun's Galaxy S24", Direction.Sent, 6_800_000_000, ago(1.days), TransferStatus.Stopped),
                TransferRecord("5", "ShareKit-design.zip", "DESKTOP-7Q2K9LM", Direction.Sent, 48_600_000, ago(3.days), TransferStatus.Declined),
            ),
        )

    override fun add(record: TransferRecord) = records.update { listOf(record) + it }

    override fun remove(id: String) = records.update { list -> list.filterNot { it.id == id } }

    override fun restore(record: TransferRecord, index: Int) = records.update { list ->
        list.toMutableList().apply { add(index.coerceIn(0, size), record) }
    }

    override fun clear() = records.update { emptyList() }
}

private fun ago(duration: Duration) = (Clock.System.now() - duration).toEpochMilliseconds()
