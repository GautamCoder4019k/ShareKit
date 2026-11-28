package io.github.gautamcoder4019k.sharekit.feature.send

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import io.github.gautamcoder4019k.sharekit.core.formatBytes
import io.github.gautamcoder4019k.sharekit.core.formatDuration
import io.github.gautamcoder4019k.sharekit.core.pluralize
import io.github.gautamcoder4019k.sharekit.data.media.SampleMediaRepository
import io.github.gautamcoder4019k.sharekit.data.models.MediaGroup
import io.github.gautamcoder4019k.sharekit.data.models.MediaItem
import io.github.gautamcoder4019k.sharekit.data.models.MediaKind
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.ui.components.DeviceIcon
import io.github.gautamcoder4019k.sharekit.ui.components.GlassGroup
import io.github.gautamcoder4019k.sharekit.ui.components.GroupDivider
import io.github.gautamcoder4019k.sharekit.ui.components.ListRow
import io.github.gautamcoder4019k.sharekit.ui.components.SectionLabel
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitButton
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitScaffold
import io.github.gautamcoder4019k.sharekit.ui.core.debounceClickable
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenVariants
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.VariantPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.GlassBackdrop
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.GlassStrength
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.glass
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.hazeContent

@Composable
fun SendScreen(component: SendComponent, onSettings: (() -> Unit)?, contentPadding: PaddingValues) {
    val state by component.state.collectAsStateWithLifecycle()
    val sheet by component.sheet.subscribeAsState()
    val identity by component.identity.collectAsStateWithLifecycle()

    SendContent(
        state = state,
        deviceName = identity.deviceName,
        visibility = identity.visibility,
        onSettings = onSettings,
        onChangeVisibility = component.onChangeVisibility,
        onSelectTab = component::selectTab,
        onToggle = component::toggle,
        onChooseDevice = component::chooseDevice,
        contentPadding = contentPadding,
    )
    sheet.child?.instance?.let { DevicePickerSheet(it) }
}

@Composable
fun SendContent(
    state: SendState,
    deviceName: String,
    visibility: Visibility,
    onSettings: (() -> Unit)?,
    onChangeVisibility: () -> Unit,
    onSelectTab: (MediaTab) -> Unit,
    onToggle: (String) -> Unit,
    onChooseDevice: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val density = LocalDensity.current
    var trayHeight by remember { mutableStateOf(0.dp) }
    ShareKitScaffold("Send", contentPadding = contentPadding, onSettings = onSettings) { padding ->
        val bottom = padding.calculateBottomPadding() + if (state.selectedIds.isEmpty()) 16.dp else trayHeight + 24.dp
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
                IdentityLine(deviceName, visibility, onChangeVisibility)
                CategoryTabs(state.tab, onSelectTab)
                when (state.tab) {
                    MediaTab.Photos -> MediaGrid(state.photos, state.selectedIds, onToggle, bottom)
                    MediaTab.Videos -> MediaGrid(state.videos, state.selectedIds, onToggle, bottom)
                    MediaTab.Files -> FileList(state.files, state.selectedIds, onToggle, bottom)
                }
            }
            if (state.selectedIds.isNotEmpty()) {
                SelectionTray(
                    count = state.selectedIds.size,
                    bytes = state.selectedBytes,
                    onChooseDevice = onChooseDevice,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = padding.calculateBottomPadding())
                        .padding(12.dp)
                        .onSizeChanged { trayHeight = with(density) { it.height.toDp() } },
                )
            }
        }
    }
}

@Composable
private fun IdentityLine(deviceName: String, visibility: Visibility, onChange: () -> Unit) {
    val who = when (visibility) {
        Visibility.Contacts -> "Contacts can see you as $deviceName."
        Visibility.Everyone -> "Everyone nearby can see you as $deviceName."
        Visibility.Hidden -> "Nobody can find $deviceName right now."
    }
    val colors = ShareKitTheme.colors
    val text = buildAnnotatedString {
        append(who)
        append(" ")
        withStyle(SpanStyle(color = colors.primary, fontWeight = FontWeight.Medium)) { append("Change") }
    }
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ShareKitTheme.sizes.touch)
            .debounceClickable(onClickLabel = "Change who can see you", role = Role.Button, onClick = onChange)
            .padding(horizontal = 16.dp),
    ) {
        Text(text, style = ShareKitTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryTabs(selected: MediaTab, onSelect: (MediaTab) -> Unit) {
    val colors = ShareKitTheme.colors
    PrimaryScrollableTabRow(
        selectedTabIndex = selected.ordinal,
        edgePadding = 8.dp,
        containerColor = Color.Transparent,
        contentColor = colors.primary,
        divider = {},
    ) {
        MediaTab.entries.forEach { tab ->
            val isSelected = tab == selected
            Tab(
                selected = isSelected,
                onClick = { onSelect(tab) },
                selectedContentColor = colors.onBackground,
                unselectedContentColor = colors.onSurfaceVariant,
                text = {
                    Text(
                        tab.name,
                        style = ShareKitTheme.typography.label.copy(fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium),
                    )
                },
            )
        }
    }
}

@Composable
private fun MediaGrid(items: List<MediaItem>, selected: Set<String>, onToggle: (String) -> Unit, bottomPadding: Dp) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding),
        modifier = Modifier.fillMaxSize().hazeContent(),
    ) {
        items.groupBy { it.group }.forEach { (group, groupItems) ->
            item(span = { GridItemSpan(maxLineSpan) }, key = "header-$group") {
                Text(
                    when (group) {
                        MediaGroup.Today -> "Today"
                        MediaGroup.Yesterday -> "Yesterday"
                        MediaGroup.Earlier -> "Earlier"
                    },
                    style = ShareKitTheme.typography.label,
                    color = ShareKitTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                )
            }
            items(groupItems, key = { it.id }) { item ->
                MediaTile(item, item.id in selected) { onToggle(item.id) }
            }
        }
    }
}

private val tilePalette = listOf(
    Color(0xFF7FA7E6) to Color(0xFF2F5BD8),
    Color(0xFFF2C46B) to Color(0xFFD9822B),
    Color(0xFF86D19C) to Color(0xFF2E8B57),
    Color(0xFFE79A9A) to Color(0xFFB4464B),
    Color(0xFFB9A7E8) to Color(0xFF6A4FBF),
)

@Composable
private fun MediaTile(item: MediaItem, isSelected: Boolean, onToggle: () -> Unit) {
    val (start, end) = tilePalette[item.id.hashCode().mod(tilePalette.size)]
    val colors = ShareKitTheme.colors
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(ShareKitTheme.shapes.small)
            .background(Brush.linearGradient(listOf(start, end)))
            .toggleable(value = isSelected, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { contentDescription = item.name },
    ) {
        Icon(
            if (item.kind == MediaKind.Video) Icons.Outlined.Movie else Icons.Outlined.Image,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.align(Alignment.Center).size(28.dp),
        )
        if (isSelected) Box(Modifier.fillMaxSize().background(colors.scrim.copy(alpha = 0.28f)))
        item.durationSeconds?.let { seconds ->
            Text(
                formatDuration(seconds),
                style = ShareKitTheme.typography.caption,
                color = Color.White,
                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                    .clip(RoundedCornerShape(6.dp)).background(colors.scrim.copy(alpha = 0.55f)).padding(horizontal = 5.dp),
            )
        }
        SelectionMark(isSelected, Modifier.align(Alignment.TopEnd).padding(6.dp))
    }
}

@Composable
private fun SelectionMark(isSelected: Boolean, modifier: Modifier = Modifier) {
    val colors = ShareKitTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (isSelected) colors.primary else colors.scrim.copy(alpha = 0.12f))
            .border(1.5.dp, Color.White, CircleShape),
    ) {
        if (isSelected) Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun FileList(items: List<MediaItem>, selected: Set<String>, onToggle: (String) -> Unit, bottomPadding: Dp) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier.fillMaxSize().hazeContent(),
    ) {
        item {
            SectionLabel("Recently picked")
            GlassGroup {
                items.forEachIndexed { index, item ->
                    if (index > 0) GroupDivider()
                    ListRow(
                        title = item.name,
                        subtitle = listOfNotNull(formatBytes(item.sizeBytes), item.location).joinToString(" · "),
                        leading = { DeviceIcon(if (item.kind == MediaKind.Folder) Icons.Outlined.Folder else Icons.Outlined.Description) },
                        trailing = { SelectionMark(item.id in selected) },
                        onClick = { onToggle(item.id) },
                    )
                }
            }
        }
        item {
            GlassGroup {
                ListRow(
                    title = "Browse files",
                    subtitle = "Opens your device's file picker",
                    leading = { DeviceIcon(Icons.Outlined.FolderOpen, accent = true) },
                    titleColor = ShareKitTheme.colors.primary,
                    trailing = null,
                    onClick = {},
                )
            }
        }
    }
}

@Composable
private fun SelectionTray(count: Int, bytes: Long, onChooseDevice: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .glass(ShareKitTheme.shapes.pill, GlassStrength.Strong, elevation = 6.dp, backdrop = GlassBackdrop.Content)
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(pluralize(count, "item"), style = ShareKitTheme.typography.titleSmall, color = ShareKitTheme.colors.onSurface)
            Text(formatBytes(bytes), style = ShareKitTheme.typography.caption, color = ShareKitTheme.colors.onSurfaceVariant)
        }
        ShareKitButton("Choose device", onChooseDevice)
    }
}

private val previewMedia = SampleMediaRepository()

@Composable
private fun SendPreview(tab: MediaTab, selected: Set<String>) {
    ScreenPreview {
        SendContent(
            state = SendState(tab, previewMedia.photos(), previewMedia.videos(), previewMedia.recentFiles(), selected),
            deviceName = "Gautam's Pixel 9",
            visibility = Visibility.Contacts,
            onSettings = {},
            onChangeVisibility = {},
            onSelectTab = {},
            onToggle = {},
            onChooseDevice = {},
        )
    }
}

@Preview
@Composable
private fun SendPhotosSelectedPreview() = SendPreview(MediaTab.Photos, setOf("photo-2", "photo-3", "photo-5"))

@Preview
@Composable
private fun SendNothingSelectedPreview() = SendPreview(MediaTab.Photos, emptySet())

@Preview
@Composable
private fun SendVideosPreview() = SendPreview(MediaTab.Videos, setOf("video-1"))

@Preview
@Composable
private fun SendFilesPreview() = SendPreview(MediaTab.Files, emptySet())

@ScreenVariants
@Composable
private fun SendVariants() = VariantPreview {
    SendContent(
        state = SendState(MediaTab.Photos, previewMedia.photos(), previewMedia.videos(), previewMedia.recentFiles(), setOf("photo-2", "photo-3")),
        deviceName = "Gautam's Pixel 9",
        visibility = Visibility.Contacts,
        onSettings = {},
        onChangeVisibility = {},
        onSelectTab = {},
        onToggle = {},
        onChooseDevice = {},
    )
}
