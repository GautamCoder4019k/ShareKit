package io.github.gautamcoder4019k.sharekit.feature.history

import com.arkivanov.decompose.ComponentContext
import io.github.gautamcoder4019k.sharekit.core.decompose.componentScope
import io.github.gautamcoder4019k.sharekit.core.flow.safeCatch
import io.github.gautamcoder4019k.sharekit.data.history.HistoryRepository
import io.github.gautamcoder4019k.sharekit.data.models.Direction
import io.github.gautamcoder4019k.sharekit.data.models.TransferRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class HistoryFilter { All, Sent, Received }

data class HistoryState(
    val filter: HistoryFilter = HistoryFilter.All,
    val records: List<TransferRecord> = emptyList(),
    val hasAny: Boolean = false,
)

data class RemovedRecord(val record: TransferRecord, val index: Int)

class HistoryComponent(
    componentContext: ComponentContext,
    private val history: HistoryRepository,
) : ComponentContext by componentContext {

    private val scope = componentScope()
    private val filter = MutableStateFlow(HistoryFilter.All)

    val removed: StateFlow<RemovedRecord?>
        field = MutableStateFlow<RemovedRecord?>(null)

    val state: StateFlow<HistoryState> = combine(filter, history.records) { selected, all ->
        HistoryState(
            filter = selected,
            records = all.filter { it.matches(selected) },
            hasAny = all.isNotEmpty(),
        )
    }
        .safeCatch()
        .stateIn(scope, SharingStarted.Eagerly, HistoryState())

    fun setFilter(value: HistoryFilter) {
        filter.value = value
    }

    fun remove(record: TransferRecord) {
        val index = history.records.value.indexOfFirst { it.id == record.id }
        history.remove(record.id)
        removed.value = RemovedRecord(record, index)
    }

    fun undoRemove() {
        removed.value?.let { history.restore(it.record, it.index) }
        removed.value = null
    }

    fun dismissUndo() {
        removed.value = null
    }

    fun clearAll() = history.clear()

    private fun TransferRecord.matches(filter: HistoryFilter) = when (filter) {
        HistoryFilter.All -> true
        HistoryFilter.Sent -> direction == Direction.Sent
        HistoryFilter.Received -> direction == Direction.Received
    }
}
