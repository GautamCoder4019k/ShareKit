package io.github.gautamcoder4019k.sharekit.feature.history

import androidx.compose.ui.graphics.ImageBitmap
import com.arkivanov.decompose.ComponentContext
import io.github.gautamcoder4019k.sharekit.core.decompose.componentScope
import io.github.gautamcoder4019k.sharekit.core.flow.safeCatch
import io.github.gautamcoder4019k.sharekit.data.files.FileOpener
import io.github.gautamcoder4019k.sharekit.data.files.FileThumbnails
import io.github.gautamcoder4019k.sharekit.data.files.OpenResult
import io.github.gautamcoder4019k.sharekit.data.history.HistoryRepository
import io.github.gautamcoder4019k.sharekit.data.models.Direction
import io.github.gautamcoder4019k.sharekit.data.models.SavedFile
import io.github.gautamcoder4019k.sharekit.data.models.TransferRecord
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.decodeToImageBitmap

enum class HistoryFilter { All, Sent, Received }

data class HistoryState(
    val filter: HistoryFilter = HistoryFilter.All,
    val records: List<TransferRecord> = emptyList(),
    val hasAny: Boolean = false,
)

private const val THUMBNAIL_PX = 160

data class RemovedRecord(val record: TransferRecord, val index: Int)

class HistoryComponent(
    componentContext: ComponentContext,
    private val history: HistoryRepository,
    private val opener: FileOpener,
    private val thumbnails: FileThumbnails,
) : ComponentContext by componentContext {

    private val scope = componentScope()
    private val filter = MutableStateFlow(HistoryFilter.All)

    val removed: StateFlow<RemovedRecord?>
        field = MutableStateFlow<RemovedRecord?>(null)

    val choosing: StateFlow<TransferRecord?>
        field = MutableStateFlow<TransferRecord?>(null)

    private val thumbnailCache = mutableMapOf<String, Deferred<ImageBitmap?>>()

    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = messageChannel.receiveAsFlow()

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
        removed.value?.let { releaseUnused(it.record.files) }
        val index = history.records.value.indexOfFirst { it.id == record.id }
        history.remove(record.id)
        removed.value = RemovedRecord(record, index)
    }

    fun undoRemove() {
        removed.value?.let { history.restore(it.record, it.index) }
        removed.value = null
    }

    fun dismissUndo() {
        removed.value?.let { releaseUnused(it.record.files) }
        removed.value = null
    }

    fun clearAll() {
        val files = history.records.value.flatMap { it.files }
        history.clear()
        releaseUnused(files)
    }

    private fun releaseUnused(files: List<SavedFile>) {
        val kept = history.records.value.flatMapTo(mutableSetOf()) { record -> record.files.map { it.location } }
        opener.release(files.map { it.location }.filterNot { it in kept })
    }

    fun open(record: TransferRecord) {
        when {
            record.files.size > 1 -> choosing.value = record
            record.files.size == 1 -> open(record.files.single())
            record.direction == Direction.Sent -> messageChannel.trySend("This file can't be opened from here. ShareKit doesn't keep a copy of files you send.")
            else -> messageChannel.trySend("Nothing from this transfer was saved.")
        }
    }

    fun open(file: SavedFile) {
        choosing.value = null
        scope.launch {
            when (opener.open(file.location)) {
                OpenResult.Opened -> Unit
                OpenResult.Missing -> messageChannel.send("${file.name} is no longer on this device.")
                OpenResult.Unsupported -> messageChannel.send("No app here can open ${file.name}.")
            }
        }
    }

    suspend fun thumbnail(record: TransferRecord): ImageBitmap? {
        val file = record.files.firstOrNull()?.takeIf { fileKind(it.name) != FileKind.Document } ?: return null
        return thumbnailCache.getOrPut(file.location) {
            scope.async(Dispatchers.Default) {
                thumbnails.load(file.location, THUMBNAIL_PX)?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() }
            }
        }.await()
    }

    fun dismissChooser() {
        choosing.value = null
    }

    private fun TransferRecord.matches(filter: HistoryFilter) = when (filter) {
        HistoryFilter.All -> true
        HistoryFilter.Sent -> direction == Direction.Sent
        HistoryFilter.Received -> direction == Direction.Received
    }
}
