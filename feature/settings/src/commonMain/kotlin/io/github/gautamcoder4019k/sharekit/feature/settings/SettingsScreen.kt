package io.github.gautamcoder4019k.sharekit.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gautamcoder4019k.sharekit.data.models.AppSettings
import io.github.gautamcoder4019k.sharekit.data.models.Appearance
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.ui.components.ButtonStyle
import io.github.gautamcoder4019k.sharekit.ui.components.Chevron
import io.github.gautamcoder4019k.sharekit.ui.components.GlassGroup
import io.github.gautamcoder4019k.sharekit.ui.components.GroupDivider
import io.github.gautamcoder4019k.sharekit.ui.components.ListRow
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitButton
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitScaffold
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenVariants
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.VariantPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.hazeContent

@Composable
fun SettingsScreen(component: SettingsComponent, showBack: Boolean, contentPadding: PaddingValues) {
    val settings by component.state.collectAsStateWithLifecycle()
    val trusted by component.trustedDevices.collectAsStateWithLifecycle()
    SettingsContent(
        settings = settings,
        trustedCount = trusted.size,
        onTrustedDevices = component.onOpenTrustedDevices,
        onBack = if (showBack) component.onBack else null,
        onAppearance = component::setAppearance,
        onKnockToConnect = component::setKnockToConnect,
        onRename = component::rename,
        onToggleVisibility = component::toggleVisibility,
        savedFolder = component.savedFolder,
        contentPadding = contentPadding,
    )
}

@Composable
fun SettingsContent(
    settings: AppSettings,
    trustedCount: Int,
    onTrustedDevices: () -> Unit,
    onBack: (() -> Unit)?,
    onAppearance: (Appearance) -> Unit,
    onKnockToConnect: (Boolean) -> Unit,
    onRename: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    savedFolder: String,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var renaming by remember { mutableStateOf(false) }
    if (renaming) {
        RenameDialog(settings.deviceName, onSave = {
            onRename(it)
            renaming = false
        }, onDismiss = { renaming = false })
    }
    SettingsScaffold("Settings", onBack, contentPadding) {
        GlassGroup {
            ValueRow(Icons.Outlined.Smartphone, "Device name", settings.deviceName, onClick = { renaming = true })
            GroupDivider()
            ValueRow(
                Icons.Outlined.Group,
                "Who can send to you",
                if (settings.visibility == Visibility.Everyone) "Everyone for 10 min" else "Contacts",
                onClick = onToggleVisibility,
                indicator = Icons.Outlined.UnfoldMore,
            )
            GroupDivider()
            ValueRow(Icons.Outlined.Folder, "Save files to", savedFolder, indicator = null, showIndicator = false)
        }
        GlassGroup {
            AppearanceRow(selected = settings.appearance, onSelect = onAppearance)
            GroupDivider()
            SwitchRow(
                Icons.Outlined.Vibration,
                "Knock to connect",
                "Tap top edges together. Connecting comes later.",
                settings.knockToConnect,
                onKnockToConnect,
                tag = "Preview",
            )
        }
        GlassGroup {
            ValueRow(Icons.Outlined.Lock, "Encryption", "Always end‑to‑end", showIndicator = false)
            GroupDivider()
            ValueRow(Icons.Outlined.VerifiedUser, "Trusted devices", trustedCount.toString(), onClick = onTrustedDevices)
        }
        GlassGroup {
            ValueRow(Icons.Outlined.Info, "ShareKit", "Version 1.0", showIndicator = false)
        }
    }
}

@Composable
private fun RenameDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Device name") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                singleLine = true,
                supportingText = { Text("Nearby devices see this name.") },
            )
        },
        confirmButton = { ShareKitButton("Save", { onSave(name) }, enabled = name.isNotBlank()) },
        dismissButton = { ShareKitButton("Cancel", onDismiss, style = ButtonStyle.Text) },
    )
}

@Composable
private fun AppearanceRow(selected: Appearance, onSelect: (Appearance) -> Unit) {
    val colors = ShareKitTheme.colors
    var expanded by remember { mutableStateOf(false) }
    Box {
        ValueRow(
            icon = Icons.Outlined.BrightnessMedium,
            title = "Appearance",
            value = selected.label(),
            onClick = { expanded = true },
            indicator = Icons.Outlined.UnfoldMore,
        )
        Box(Modifier.align(Alignment.BottomEnd)) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = ShareKitTheme.shapes.medium,
                containerColor = colors.surfaceContainerHigh,
            ) {
                Appearance.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label(), style = ShareKitTheme.typography.label) },
                        leadingIcon = { Icon(option.icon(), contentDescription = null) },
                        trailingIcon = {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = if (option == selected) "Selected" else null,
                                tint = colors.primary,
                                modifier = Modifier.alpha(if (option == selected) 1f else 0f),
                            )
                        },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsScaffold(title: String, onBack: (() -> Unit)?, contentPadding: PaddingValues, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        ShareKitScaffold(
            title,
            Modifier.widthIn(max = 600.dp),
            contentPadding = contentPadding,
            large = false,
            onBack = onBack,
            scrollsUnderTopBar = true,
        ) { padding ->
            Column(
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .hazeContent()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(16.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SettingIcon(icon: ImageVector) {
    val colors = ShareKitTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(30.dp).clip(ShareKitTheme.shapes.small).background(colors.primary),
    ) {
        Icon(icon, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun ValueRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: (() -> Unit)? = null,
    indicator: ImageVector? = null,
    showIndicator: Boolean = true,
) {
    val stacked = LocalDensity.current.fontScale >= 1.3f
    ListRow(
        title = title,
        subtitle = if (stacked) value else null,
        leading = { SettingIcon(icon) },
        trailing = {
            if (!stacked) {
                Text(value, style = ShareKitTheme.typography.bodySmall, color = ShareKitTheme.colors.onSurfaceVariant, maxLines = 1)
            }
            when {
                !showIndicator -> Unit
                indicator != null -> Icon(indicator, contentDescription = null, tint = ShareKitTheme.colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                else -> Chevron()
            }
        },
        onClick = onClick,
    )
}

@Composable
private fun SwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String? = null) {
    val colors = ShareKitTheme.colors
    ListRow(
        title = title,
        subtitle = subtitle,
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        leading = { SettingIcon(icon) },
        trailing = {
            if (tag != null) {
                Text(
                    tag,
                    style = ShareKitTheme.typography.caption,
                    color = colors.primary,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clip(ShareKitTheme.shapes.small)
                        .background(colors.primary.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = colors.primary,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = colors.outlineVariant,
                    uncheckedThumbColor = Color.White,
                    uncheckedBorderColor = colors.outlineVariant,
                ),
            )
        },
    )
}

private fun Appearance.label() = when (this) {
    Appearance.System -> "Match system"
    Appearance.Light -> "Light"
    Appearance.Dark -> "Dark"
}

private fun Appearance.icon() = when (this) {
    Appearance.System -> Icons.Outlined.BrightnessMedium
    Appearance.Light -> Icons.Outlined.LightMode
    Appearance.Dark -> Icons.Outlined.DarkMode
}

@Preview
@Composable
private fun SettingsPreview() = ScreenPreview {
    SettingsContent(
        AppSettings(deviceName = "Gautam's Pixel 9"),
        trustedCount = 1,
        onTrustedDevices = {},
        onBack = {},
        onAppearance = {},
        onKnockToConnect = {},
        onRename = {},
        onToggleVisibility = {},
        savedFolder = "Downloads/ShareKit",
    )
}

@ScreenVariants
@Composable
private fun SettingsVariants() = VariantPreview {
    SettingsContent(
        AppSettings(deviceName = "Gautam's Pixel 9"),
        trustedCount = 1,
        onTrustedDevices = {},
        onBack = {},
        onAppearance = {},
        onKnockToConnect = {},
        onRename = {},
        onToggleVisibility = {},
        savedFolder = "Downloads/ShareKit",
    )
}
