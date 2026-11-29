package io.github.gautamcoder4019k.sharekit.feature.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gautamcoder4019k.sharekit.core.formatBytes
import io.github.gautamcoder4019k.sharekit.data.history.SampleHistoryRepository
import io.github.gautamcoder4019k.sharekit.data.models.Direction
import io.github.gautamcoder4019k.sharekit.data.models.TransferRecord
import io.github.gautamcoder4019k.sharekit.data.models.TransferStatus
import io.github.gautamcoder4019k.sharekit.ui.components.ButtonStyle
import io.github.gautamcoder4019k.sharekit.ui.components.DeviceIcon
import io.github.gautamcoder4019k.sharekit.ui.components.GlassGroup
import io.github.gautamcoder4019k.sharekit.ui.components.GroupDivider
import io.github.gautamcoder4019k.sharekit.ui.components.SectionLabel
import io.github.gautamcoder4019k.sharekit.ui.components.SegmentedControl
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitButton
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitScaffold
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenVariants
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.VariantPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.hazeContent

@Composable
fun HistoryScreen(
    component: HistoryComponent,
    onSettings: (() -> Unit)?,
    contentPadding: PaddingValues,
    snackbar: SnackbarHostState,
) {
    val state by component.state.collectAsStateWithLifecycle()
    val removed by component.removed.collectAsStateWithLifecycle()
    val choosing by component.choosing.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(removed) {
        if (removed != null) {
            val result = snackbar.showSnackbar("Removed from history. Files are kept.", actionLabel = "Undo", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) component.undoRemove() else component.dismissUndo()
        }
    }

    LaunchedEffect(component) {
        component.messages.collect { snackbar.showSnackbar(it, duration = SnackbarDuration.Short) }
    }

    HistoryContent(
        state = state,
        onSettings = onSettings,
        onFilter = component::setFilter,
        onOpen = component::open,
        onRemove = component::remove,
        thumbnail = component::thumbnail,
        onClear = { confirmClear = true },
        contentPadding = contentPadding,
    )

    choosing?.let { record ->
        AlertDialog(
            onDismissRequest = component::dismissChooser,
            title = { Text("Open a file") },
            text = {
                LazyColumn {
                    items(record.files) { file ->
                        Text(
                            file.name,
                            style = ShareKitTheme.typography.body,
                            color = ShareKitTheme.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().clickable { component.open(file) }.padding(vertical = 12.dp),
                        )
                    }
                }
            },
            confirmButton = { ShareKitButton("Close", component::dismissChooser, style = ButtonStyle.Text) },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all history?") },
            text = { Text("This removes the list of transfers from this device. Received files stay where they were saved. You can't undo this.") },
            confirmButton = {
                ShareKitButton("Clear history", {
                    component.clearAll()
                    confirmClear = false
                }, style = ButtonStyle.Danger)
            },
            dismissButton = { ShareKitButton("Cancel", { confirmClear = false }, style = ButtonStyle.Text) },
        )
    }
}

@Composable
fun HistoryContent(
    state: HistoryState,
    onSettings: (() -> Unit)?,
    onFilter: (HistoryFilter) -> Unit,
    onOpen: (TransferRecord) -> Unit,
    onRemove: (TransferRecord) -> Unit,
    onClear: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    thumbnail: suspend (TransferRecord) -> ImageBitmap? = { null },
) {
    ShareKitScaffold("History", contentPadding = contentPadding, onSettings = onSettings) { padding ->
        Column(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            SegmentedControl(
                options = HistoryFilter.entries,
                selected = state.filter,
                onSelect = onFilter,
                label = { it.name },
                modifier = Modifier.padding(16.dp),
            )
            val bottom = padding.calculateBottomPadding()
            when {
                !state.hasAny -> EmptyHistory("Nothing sent yet", "Files you send and receive show up here, so you can find them again.", bottom)
                state.records.isEmpty() -> EmptyHistory("No ${state.filter.name.lowercase()} files", "Try another filter.", bottom)
                else -> HistoryList(state.records, onOpen, onRemove, onClear, thumbnail, bottom)
            }
        }
    }
}

@Composable
private fun HistoryList(records: List<TransferRecord>, onOpen: (TransferRecord) -> Unit, onRemove: (TransferRecord) -> Unit, onClear: () -> Unit, thumbnail: suspend (TransferRecord) -> ImageBitmap?, bottomPadding: Dp) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding + 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier.fillMaxSize().hazeContent(),
    ) {
        records.groupBy { it.today }.entries.sortedByDescending { it.key }.forEach { (today, group) ->
            item(key = "group-$today") {
                SectionLabel(if (today) "Today" else "Earlier")
                GlassGroup {
                    group.forEachIndexed { index, record ->
                        if (index > 0) GroupDivider()
                        HistoryRow(record, thumbnail, onClick = { onOpen(record) }, onLongPress = { onRemove(record) })
                    }
                }
            }
        }
        item(key = "clear") {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ShareKitButton("Clear history", onClear, style = ButtonStyle.Text)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryRow(record: TransferRecord, thumbnail: suspend (TransferRecord) -> ImageBitmap?, onClick: () -> Unit, onLongPress: () -> Unit) {
    val colors = ShareKitTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onClickLabel = "Open", onLongClick = onLongPress, onLongClickLabel = "Remove from history")
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        RecordIcon(record, thumbnail)
        Column(Modifier.weight(1f)) {
            Text(record.title, style = ShareKitTheme.typography.titleSmall, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${if (record.direction == Direction.Sent) "To" else "From"} ${record.deviceName} · ${formatBytes(record.sizeBytes)}",
                style = ShareKitTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            StatusText(record.status)
            Text(record.time, style = ShareKitTheme.typography.caption, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun RecordIcon(record: TransferRecord, thumbnail: suspend (TransferRecord) -> ImageBitmap?) {
    val kind = record.kind
    val image by produceState<ImageBitmap?>(null, record.id) { value = thumbnail(record) }
    val loaded = image
    if (loaded != null) {
        Image(
            loaded,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)),
        )
    } else {
        DeviceIcon(
            when (kind) {
                FileKind.Photo -> Icons.Outlined.Image
                FileKind.Video -> Icons.Outlined.Movie
                FileKind.Document -> Icons.Outlined.Description
            },
        )
    }
}

@Composable
private fun StatusText(status: TransferStatus) {
    val colors = ShareKitTheme.colors
    val (text, color, icon) = when (status) {
        TransferStatus.Done -> Triple("Done", colors.success, Icons.Outlined.CheckCircle)
        TransferStatus.Partial -> Triple("Partly", colors.error, Icons.Outlined.ErrorOutline)
        TransferStatus.Stopped -> Triple("Stopped", colors.error, Icons.Outlined.ErrorOutline)
        TransferStatus.Declined -> Triple("Declined", colors.onSurfaceVariant, null)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (icon != null) Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Text(text, style = ShareKitTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold), color = color)
    }
}

@Composable
private fun EmptyHistory(title: String, body: String, bottomPadding: Dp) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding).padding(32.dp),
    ) {
        Icon(Icons.Outlined.History, contentDescription = null, tint = ShareKitTheme.colors.onSurfaceVariant, modifier = Modifier.size(40.dp))
        Text(title, style = ShareKitTheme.typography.title, color = ShareKitTheme.colors.onSurface)
        Text(body, style = ShareKitTheme.typography.bodySmall, color = ShareKitTheme.colors.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Preview
@Composable
private fun HistoryLoadedPreview() = ScreenPreview {
    val records = SampleHistoryRepository().records.value
    HistoryContent(HistoryState(records = records, hasAny = true), onSettings = {}, onFilter = {}, onOpen = {}, onRemove = {}, onClear = {})
}

@Preview
@Composable
private fun HistoryEmptyPreview() = ScreenPreview {
    HistoryContent(HistoryState(), onSettings = {}, onFilter = {}, onOpen = {}, onRemove = {}, onClear = {})
}

@Preview
@Composable
private fun HistoryNoResultsPreview() = ScreenPreview {
    HistoryContent(HistoryState(filter = HistoryFilter.Received, hasAny = true), onSettings = {}, onFilter = {}, onOpen = {}, onRemove = {}, onClear = {})
}

@ScreenVariants
@Composable
private fun HistoryVariants() = VariantPreview {
    val records = SampleHistoryRepository().records.value
    HistoryContent(HistoryState(records = records, hasAny = true), onSettings = {}, onFilter = {}, onOpen = {}, onRemove = {}, onClear = {})
}
