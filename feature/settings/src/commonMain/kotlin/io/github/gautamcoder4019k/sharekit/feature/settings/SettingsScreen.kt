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
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import io.github.gautamcoder4019k.sharekit.ui.components.Chevron
import io.github.gautamcoder4019k.sharekit.ui.components.GlassGroup
import io.github.gautamcoder4019k.sharekit.ui.components.GroupDivider
import io.github.gautamcoder4019k.sharekit.ui.components.ListRow
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitScaffold
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenVariants
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.VariantPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme

@Composable
fun SettingsScreen(component: SettingsComponent, showBack: Boolean, contentPadding: PaddingValues) {
    val settings by component.state.collectAsStateWithLifecycle()
    SettingsContent(
        settings = settings,
        onBack = if (showBack) component.onBack else null,
        onOpenAppearance = component.openAppearance,
        onKnockToConnect = component::setKnockToConnect,
        onEncryption = component::setEncryption,
        contentPadding = contentPadding,
    )
}

@Composable
fun SettingsContent(
    settings: AppSettings,
    onBack: (() -> Unit)?,
    onOpenAppearance: () -> Unit,
    onKnockToConnect: (Boolean) -> Unit,
    onEncryption: (Boolean) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    SettingsScaffold("Settings", onBack, contentPadding) {
        GlassGroup {
            ValueRow(Icons.Outlined.Smartphone, "Device name", settings.deviceName)
            GroupDivider()
            ValueRow(Icons.Outlined.Group, "Who can send to you", if (settings.visibility == Visibility.Everyone) "Everyone" else "Contacts")
            GroupDivider()
            ValueRow(Icons.Outlined.Folder, "Save files to", "Photos & Files")
        }
        GlassGroup {
            ValueRow(Icons.Outlined.BrightnessMedium, "Appearance", settings.appearance.label(), onClick = onOpenAppearance)
            GroupDivider()
            SwitchRow(Icons.Outlined.Vibration, "Knock to connect", "Tap phones together to pair", settings.knockToConnect, onKnockToConnect)
        }
        GlassGroup {
            SwitchRow(Icons.Outlined.Lock, "Encrypt transfers", "Keeps files private on the way", settings.encryptTransfers, onEncryption)
            GroupDivider()
            ValueRow(Icons.Outlined.VerifiedUser, "Trusted devices", "3")
        }
        GlassGroup {
            ValueRow(Icons.Outlined.Info, "About ShareKit", "Version 1.0")
        }
    }
}

@Composable
fun AppearanceScreen(component: AppearanceComponent, contentPadding: PaddingValues) {
    val settings by component.state.collectAsStateWithLifecycle()
    AppearanceContent(selected = settings.appearance, onSelect = component::select, onBack = component.onBack, contentPadding = contentPadding)
}

@Composable
fun AppearanceContent(
    selected: Appearance,
    onSelect: (Appearance) -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    SettingsScaffold("Appearance", onBack, contentPadding) {
        GlassGroup {
            Appearance.entries.forEachIndexed { index, option ->
                if (index > 0) GroupDivider()
                ListRow(
                    title = option.label(),
                    subtitle = if (option == Appearance.System) "Follows your device's light or dark setting" else null,
                    leading = { SettingIcon(option.icon()) },
                    trailing = if (option == selected) {
                        { Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = ShareKitTheme.colors.primary) }
                    } else null,
                    onClick = { onSelect(option) },
                )
            }
        }
        Text(
            "Changes apply right away, on this device and the desktop app.",
            style = ShareKitTheme.typography.caption,
            color = ShareKitTheme.colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun SettingsScaffold(title: String, onBack: (() -> Unit)?, contentPadding: PaddingValues, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        ShareKitScaffold(title, Modifier.widthIn(max = 600.dp), contentPadding = contentPadding, large = false, onBack = onBack) { padding ->
            Column(
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier
                    .fillMaxSize()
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
private fun ValueRow(icon: ImageVector, title: String, value: String, onClick: (() -> Unit)? = null) {
    val stacked = LocalDensity.current.fontScale >= 1.3f
    ListRow(
        title = title,
        subtitle = if (stacked) value else null,
        leading = { SettingIcon(icon) },
        trailing = {
            if (!stacked) {
                Text(value, style = ShareKitTheme.typography.bodySmall, color = ShareKitTheme.colors.onSurfaceVariant, maxLines = 1)
            }
            Chevron()
        },
        onClick = onClick ?: {},
    )
}

@Composable
private fun SwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = ShareKitTheme.colors
    ListRow(
        title = title,
        subtitle = subtitle,
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        leading = { SettingIcon(icon) },
        trailing = {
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
    SettingsContent(AppSettings(deviceName = "Gautam's Pixel 9"), onBack = {}, onOpenAppearance = {}, onKnockToConnect = {}, onEncryption = {})
}

@Preview
@Composable
private fun AppearancePreview() = ScreenPreview {
    AppearanceContent(selected = Appearance.System, onSelect = {}, onBack = {})
}

@ScreenVariants
@Composable
private fun SettingsVariants() = VariantPreview {
    SettingsContent(AppSettings(deviceName = "Gautam's Pixel 9"), onBack = {}, onOpenAppearance = {}, onKnockToConnect = {}, onEncryption = {})
}

@ScreenVariants
@Composable
private fun AppearanceVariants() = VariantPreview {
    AppearanceContent(selected = Appearance.System, onSelect = {}, onBack = {})
}
