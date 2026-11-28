package io.github.gautamcoder4019k.sharekit.feature.send

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.TabletAndroid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gautamcoder4019k.sharekit.core.pluralize
import io.github.gautamcoder4019k.sharekit.data.models.DeviceType
import io.github.gautamcoder4019k.sharekit.data.models.NearbyDevice
import io.github.gautamcoder4019k.sharekit.data.models.Trust
import io.github.gautamcoder4019k.sharekit.ui.components.DeviceIcon
import io.github.gautamcoder4019k.sharekit.ui.components.GlassGroup
import io.github.gautamcoder4019k.sharekit.ui.components.GlassIconButton
import io.github.gautamcoder4019k.sharekit.ui.components.GroupDivider
import io.github.gautamcoder4019k.sharekit.ui.components.KnockHint
import io.github.gautamcoder4019k.sharekit.ui.components.ListRow
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenVariants
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ThemedPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.VariantPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.LocalHazeState
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicePickerSheet(component: DevicePickerComponent) {
    val devices by component.devices.collectAsStateWithLifecycle()
    val colors = ShareKitTheme.colors

    ModalBottomSheet(
        onDismissRequest = component.onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerHigh.copy(alpha = 0.97f),
        scrimColor = colors.scrim.copy(alpha = 0.4f),
        shape = ShareKitTheme.shapes.extraLarge.copy(bottomStart = ShareKitTheme.shapes.extraLarge.topStart, bottomEnd = ShareKitTheme.shapes.extraLarge.topEnd),
    ) {
        CompositionLocalProvider(LocalHazeState provides null) {
            DevicePickerContent(
                itemCount = component.itemCount,
                devices = devices,
                onPick = component::pick,
                onClose = component.onDismiss,
                modifier = Modifier.navigationBarsPadding(),
            )
        }
    }
}

@Composable
fun DevicePickerContent(
    itemCount: Int,
    devices: List<NearbyDevice>,
    onPick: (NearbyDevice) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ShareKitTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Send ${pluralize(itemCount, "item")} to…", style = ShareKitTheme.typography.headline, color = colors.onSurface, modifier = Modifier.weight(1f))
            GlassIconButton(Icons.Outlined.Close, "Close", onClose)
        }
        KnockHint()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(12.dp), color = colors.primary)
            Text(
                if (devices.isEmpty()) "Looking for devices…" else "Looking for devices · ${devices.size} found",
                style = ShareKitTheme.typography.label,
                color = colors.onSurfaceVariant,
            )
        }
        if (devices.isNotEmpty()) {
            GlassGroup {
                devices.forEachIndexed { index, device ->
                    if (index > 0) GroupDivider()
                    ListRow(
                        title = device.name,
                        subtitle = when (device.trust) {
                            Trust.Trusted -> "Trusted"
                            Trust.Own -> "Your device"
                            Trust.New -> "New · you'll compare a code first"
                        },
                        leading = { DeviceIcon(device.type.icon()) },
                        onClick = { onPick(device) },
                    )
                }
            }
        }
        GlassGroup {
            ListRow(
                title = "Connect with a QR code",
                subtitle = "For laptops, browsers, or someone not listed",
                leading = { DeviceIcon(Icons.Outlined.QrCode2, accent = true) },
                titleColor = colors.primary,
                trailing = null,
                onClick = {},
            )
        }
    }
}

fun DeviceType.icon() = when (this) {
    DeviceType.Phone -> Icons.Outlined.Smartphone
    DeviceType.Tablet -> Icons.Outlined.TabletAndroid
    DeviceType.Laptop -> Icons.Outlined.Laptop
    DeviceType.Desktop -> Icons.Outlined.DesktopWindows
    DeviceType.Browser -> Icons.Outlined.Language
}

@Preview
@Composable
private fun DevicePickerSearchingPreview() = ThemedPreview { DevicePickerContent(3, emptyList(), onPick = {}, onClose = {}) }

@Preview
@Composable
private fun DevicePickerFoundPreview() = ThemedPreview {
    DevicePickerContent(
        itemCount = 3,
        devices = listOf(
            NearbyDevice("priya", "Priya's iPhone", DeviceType.Phone, Trust.Trusted),
            NearbyDevice("mac", "My MacBook Pro", DeviceType.Laptop, Trust.Own),
            NearbyDevice("arjun", "Arjun's Galaxy S24", DeviceType.Phone, Trust.New),
        ),
        onPick = {},
        onClose = {},
    )
}


@ScreenVariants
@Composable
private fun DevicePickerVariants() = VariantPreview(contentMaxWidth = 640.dp) {
    DevicePickerContent(
        itemCount = 3,
        devices = listOf(
            NearbyDevice("priya", "Priya's iPhone", DeviceType.Phone, Trust.Trusted),
            NearbyDevice("mac", "My MacBook Pro", DeviceType.Laptop, Trust.Own),
            NearbyDevice("arjun", "Arjun's Galaxy S24", DeviceType.Phone, Trust.New),
        ),
        onPick = {},
        onClose = {},
    )
}
