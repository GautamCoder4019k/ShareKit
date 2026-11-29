package io.github.gautamcoder4019k.sharekit.feature.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gautamcoder4019k.sharekit.data.models.DeviceType
import io.github.gautamcoder4019k.sharekit.data.models.TrustedDevice
import io.github.gautamcoder4019k.sharekit.ui.components.ButtonStyle
import io.github.gautamcoder4019k.sharekit.ui.components.GlassGroup
import io.github.gautamcoder4019k.sharekit.ui.components.GroupDivider
import io.github.gautamcoder4019k.sharekit.ui.components.ListRow
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitButton
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme

@Composable
fun TrustedDevicesScreen(component: TrustedDevicesComponent, contentPadding: PaddingValues) {
    val devices by component.devices.collectAsStateWithLifecycle()
    TrustedDevicesContent(devices, onBack = component.onBack, onForget = component::forget, contentPadding = contentPadding)
}

@Composable
fun TrustedDevicesContent(
    devices: List<TrustedDevice>,
    onBack: () -> Unit,
    onForget: (TrustedDevice) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val colors = ShareKitTheme.colors
    SettingsScaffold("Trusted devices", onBack, contentPadding) {
        Text(
            "Devices you accept after comparing a code. They skip the code next time, and they can send to you while Receive is set to Contacts.",
            style = ShareKitTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        if (devices.isNotEmpty()) {
            GlassGroup {
                devices.forEachIndexed { index, device ->
                    if (index > 0) GroupDivider()
                    ListRow(
                        title = device.name,
                        subtitle = "Trusted since ${device.addedOn}",
                        trailing = { ShareKitButton("Remove", { onForget(device) }, style = ButtonStyle.Text) },
                    )
                }
            }
        } else {
            Text(
                "No trusted devices yet.",
                style = ShareKitTheme.typography.body,
                color = colors.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Preview
@Composable
private fun TrustedDevicesPreview() = ScreenPreview {
    TrustedDevicesContent(
        devices = listOf(
            TrustedDevice("p", "Priya's iPhone", DeviceType.Phone, "", 1_764_000_000_000),
            TrustedDevice("m", "My MacBook Pro", DeviceType.Laptop, "", 1_763_000_000_000),
        ),
        onBack = {},
        onForget = {},
    )
}
