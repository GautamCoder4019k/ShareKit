package io.github.gautamcoder4019k.sharekit.feature.send

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import io.github.gautamcoder4019k.sharekit.core.formatBytes
import io.github.gautamcoder4019k.sharekit.core.pluralize
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.ui.components.ButtonStyle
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
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher

@Composable
fun SendScreen(component: SendComponent, onSettings: (() -> Unit)?, contentPadding: PaddingValues) {
    val state by component.state.collectAsStateWithLifecycle()
    val sheet by component.sheet.subscribeAsState()
    val identity by component.identity.collectAsStateWithLifecycle()
    val mediaPicker = rememberFilePickerLauncher(type = FileKitType.ImageAndVideo, mode = FileKitMode.Multiple()) { files ->
        files?.let(component::add)
    }
    val filePicker = rememberFilePickerLauncher(type = FileKitType.File(), mode = FileKitMode.Multiple()) { files ->
        files?.let(component::add)
    }

    SendContent(
        state = state,
        deviceName = identity.deviceName,
        visibility = identity.visibility,
        onSettings = onSettings,
        onChangeVisibility = component.onChangeVisibility,
        onPickMedia = { mediaPicker.launch() },
        onPickFiles = { filePicker.launch() },
        onAddText = component::addText,
        onRemove = component::remove,
        onClear = component::clear,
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
    onPickMedia: () -> Unit,
    onPickFiles: () -> Unit,
    onRemove: (String) -> Unit,
    onAddText: (String) -> Unit = {},
    onClear: () -> Unit,
    onChooseDevice: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val density = LocalDensity.current
    var trayHeight by remember { mutableStateOf(0.dp) }
    var writing by remember { mutableStateOf(false) }
    if (writing) {
        TextNoteDialog(
            onAdd = {
                onAddText(it)
                writing = false
            },
            onDismiss = { writing = false },
        )
    }
    ShareKitScaffold("Send", contentPadding = contentPadding, onSettings = onSettings) { padding ->
        val bottom = padding.calculateBottomPadding() + if (state.files.isEmpty()) 16.dp else trayHeight + 24.dp
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = bottom),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize().hazeContent(),
            ) {
                item { IdentityLine(deviceName, visibility, onChangeVisibility) }
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        PickAction(Icons.Outlined.PhotoLibrary, "Photos & videos", onPickMedia, Modifier.weight(1f))
                        PickAction(Icons.Outlined.FolderOpen, "Files", onPickFiles, Modifier.weight(1f))
                        PickAction(Icons.Outlined.TextFields, "Text", { writing = true }, Modifier.weight(1f))
                    }
                }
                if (state.files.isEmpty()) {
                    item {
                        Text(
                            "Pick photos, videos or any file. Then choose a nearby device to send them to.",
                            style = ShareKitTheme.typography.bodySmall,
                            color = ShareKitTheme.colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
                        )
                    }
                } else {
                    item {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SectionLabel("Selected", modifier = Modifier.weight(1f))
                                ShareKitButton("Clear", onClear, style = ButtonStyle.Text)
                            }
                            GlassGroup {
                                state.files.forEachIndexed { index, file ->
                                    if (index > 0) GroupDivider()
                                    ListRow(
                                        title = file.name,
                                        subtitle = formatBytes(file.size),
                                        leading = { DeviceIcon(file.kind.icon()) },
                                        trailing = {
                                            IconButton(onClick = { onRemove(file.key) }) {
                                                Icon(Icons.Outlined.Close, contentDescription = "Remove ${file.name}", tint = ShareKitTheme.colors.onSurfaceVariant)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (state.files.isNotEmpty()) {
                SelectionTray(
                    count = state.files.size,
                    bytes = state.totalBytes,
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
private fun TextNoteDialog(onAdd: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send text") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Type or paste a link, address or note") },
                minLines = 3,
                maxLines = 8,
                supportingText = { Text("The other device shows it to copy; it isn't saved as a file.") },
            )
        },
        confirmButton = { ShareKitButton("Add", { onAdd(text) }, enabled = text.isNotBlank()) },
        dismissButton = { ShareKitButton("Cancel", onDismiss, style = ButtonStyle.Text) },
    )
}

@Composable
private fun PickAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        modifier = modifier
            .heightIn(min = 112.dp)
            .glass(ShareKitTheme.shapes.large)
            .debounceClickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        DeviceIcon(icon, accent = true)
        Text(label, style = ShareKitTheme.typography.titleSmall, color = ShareKitTheme.colors.onSurface, textAlign = TextAlign.Center)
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

private fun FileKind.icon(): ImageVector = when (this) {
    FileKind.Photo -> Icons.Outlined.Image
    FileKind.Video -> Icons.Outlined.Movie
    FileKind.Document -> Icons.Outlined.Description
    FileKind.Text -> Icons.Outlined.TextFields
}

private val previewFiles = listOf(
    SelectedFile("1", "IMG_2042.HEIC", 3_900_000, FileKind.Photo),
    SelectedFile("2", "Trip to Coorg.mp4", 248_000_000, FileKind.Video),
    SelectedFile("3", "Q3-report-final.pdf", 2_100_000, FileKind.Document),
)

@Composable
private fun SendPreview(files: List<SelectedFile>) {
    SendContent(
        state = SendState(files),
        deviceName = "Gautam's Pixel 9",
        visibility = Visibility.Contacts,
        onSettings = {},
        onChangeVisibility = {},
        onPickMedia = {},
        onPickFiles = {},
        onRemove = {},
        onClear = {},
        onChooseDevice = {},
    )
}

@Preview
@Composable
private fun SendEmptyPreview() = ScreenPreview { SendPreview(emptyList()) }

@Preview
@Composable
private fun SendSelectedPreview() = ScreenPreview { SendPreview(previewFiles) }

@ScreenVariants
@Composable
private fun SendVariants() = VariantPreview { SendPreview(previewFiles) }
