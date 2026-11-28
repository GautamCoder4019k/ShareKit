package io.github.gautamcoder4019k.sharekit.data.history

import io.github.gautamcoder4019k.sharekit.data.models.Direction
import io.github.gautamcoder4019k.sharekit.data.models.TransferRecord
import io.github.gautamcoder4019k.sharekit.data.models.TransferStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Single

interface HistoryRepository {
    val records: StateFlow<List<TransferRecord>>
    fun add(record: TransferRecord)
    fun remove(id: String)
    fun restore(record: TransferRecord, index: Int)
    fun clear()
}

@Single(binds = [HistoryRepository::class])
class InMemoryHistoryRepository : HistoryRepository {
    override val records: StateFlow<List<TransferRecord>>
        field = MutableStateFlow(emptyList<TransferRecord>())

    override fun add(record: TransferRecord) = records.update { listOf(record) + it }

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
                TransferRecord("1", "IMG_2042.HEIC and 2 more", "Priya's iPhone", Direction.Sent, 12_400_000, "14:02", true, TransferStatus.Done),
                TransferRecord("2", "Q3-report-final.pdf", "My MacBook Pro", Direction.Received, 2_100_000, "11:37", true, TransferStatus.Done),
                TransferRecord("3", "IMG_2045.HEIC and 2 more", "Priya's iPhone", Direction.Received, 12_400_000, "09:15", true, TransferStatus.Partial),
                TransferRecord("4", "Trip to Coorg", "Arjun's Galaxy S24", Direction.Sent, 6_800_000_000, "Yesterday", false, TransferStatus.Stopped),
                TransferRecord("5", "ShareKit-design.zip", "DESKTOP-7Q2K9LM", Direction.Sent, 48_600_000, "Mon", false, TransferStatus.Declined),
            ),
        )

    override fun add(record: TransferRecord) = records.update { listOf(record) + it }

    override fun remove(id: String) = records.update { list -> list.filterNot { it.id == id } }

    override fun restore(record: TransferRecord, index: Int) = records.update { list ->
        list.toMutableList().apply { add(index.coerceIn(0, size), record) }
    }

    override fun clear() = records.update { emptyList() }
}
