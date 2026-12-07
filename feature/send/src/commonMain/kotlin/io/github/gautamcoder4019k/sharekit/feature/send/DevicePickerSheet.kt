package io.github.gautamcoder4019k.sharekit.feature.send

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.TabletAndroid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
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
import io.github.gautamcoder4019k.sharekit.core.formatBytes
import io.github.gautamcoder4019k.sharekit.core.pluralize
import io.github.gautamcoder4019k.sharekit.data.models.DeviceType
import io.github.gautamcoder4019k.sharekit.data.models.NearbyDevice
import io.github.gautamcoder4019k.sharekit.data.models.Trust
import io.github.gautamcoder4019k.sharekit.transfer.engine.PeerTrust
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferDirection
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferProgress
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferStatus
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeclineReason
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeviceInfo
import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import io.github.gautamcoder4019k.sharekit.ui.components.ButtonStyle
import io.github.gautamcoder4019k.sharekit.ui.components.DeviceIcon
import io.github.gautamcoder4019k.sharekit.ui.components.GlassGroup
import io.github.gautamcoder4019k.sharekit.ui.components.GlassIconButton
import io.github.gautamcoder4019k.sharekit.ui.components.GroupDivider
import io.github.gautamcoder4019k.sharekit.ui.components.KnockHint
import io.github.gautamcoder4019k.sharekit.ui.components.ListRow
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitButton
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenVariants
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ThemedPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.VariantPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.LocalHazeState
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.glass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicePickerSheet(component: DevicePickerComponent) {
    val devices by component.devices.collectAsStateWithLifecycle()
    val state by component.state.collectAsStateWithLifecycle()
    val colors = ShareKitTheme.colors

    ModalBottomSheet(
        onDismissRequest = component::close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerHigh.copy(alpha = 0.97f),
        scrimColor = colors.scrim.copy(alpha = 0.4f),
        shape = ShareKitTheme.shapes.extraLarge.copy(bottomStart = ShareKitTheme.shapes.extraLarge.topStart, bottomEnd = ShareKitTheme.shapes.extraLarge.topEnd),
    ) {
        CompositionLocalProvider(LocalHazeState provides null) {
            when (val current = state) {
                SendSheetState.Picking -> DevicePickerContent(
                    itemCount = component.itemCount,
                    devices = devices,
                    showKnockHint = component.showKnockHint,
                    onPick = component::pick,
                    onClose = component::close,
                    modifier = Modifier.navigationBarsPadding(),
                )

                else -> SendStatusContent(
                    state = current,
                    onCancel = component::cancel,
                    onClose = component::close,
                    modifier = Modifier.navigationBarsPadding(),
                )
            }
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
    showKnockHint: Boolean = false,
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
        if (showKnockHint) KnockHint()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(12.dp), color = colors.primary)
            Text(
                if (devices.isEmpty()) "Looking for devices…" else "Looking for devices · ${devices.size} found",
                style = ShareKitTheme.typography.label,
                color = colors.onSurfaceVariant,
            )
        }
        if (devices.isEmpty()) {
            Text(
                "Open ShareKit on the other device and go to Receive. Android phones connect directly; iPhones and computers need to be on the same Wi-Fi for now.",
                style = ShareKitTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        } else {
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
    }
}

@Composable
fun SendStatusContent(
    state: SendSheetState,
    onCancel: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ShareKitTheme.colors
    val deviceName = when (state) {
        is SendSheetState.Sending -> state.progress?.peer?.name ?: state.deviceName
        is SendSheetState.Error -> state.deviceName
        SendSheetState.Picking -> ""
    }
    val progress = (state as? SendSheetState.Sending)?.progress
    val status = progress?.status
    val finished = state is SendSheetState.Error || status?.isFinished == true
    val message = when {
        state is SendSheetState.Error -> state.message

        status == null || status == TransferStatus.Connecting -> "Connecting to $deviceName…"

        status == TransferStatus.AwaitingResponse -> "Waiting for $deviceName to accept"

        status == TransferStatus.Transferring -> "Sending · ${(progress.fraction * 100).toInt()}% · ${formatBytes(progress.bytesDone)} of ${formatBytes(progress.bytesTotal)}"

        status == TransferStatus.Completed -> "Sent to $deviceName"

        status is TransferStatus.Declined && status.reason == DeclineReason.NotAllowed ->
            "$deviceName only accepts files from trusted devices. Ask them to switch Receive to Everyone, then try again."

        status is TransferStatus.Declined -> "$deviceName declined"

        status == TransferStatus.Cancelled -> "Cancelled"

        status is TransferStatus.Failed -> status.message

        else -> ""
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (status == TransferStatus.Completed) "Sent" else "Sending to $deviceName",
                style = ShareKitTheme.typography.headline,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            GlassIconButton(Icons.Outlined.Close, "Close", onClose)
        }
        val code = progress?.shortCode
        val trust = progress?.peerTrust
        if (code != null && trust != null && status in listOf(TransferStatus.AwaitingResponse, TransferStatus.Transferring, TransferStatus.Completed)) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().glass(ShareKitTheme.shapes.medium, elevation = 0.dp).padding(16.dp),
            ) {
                if (trust == PeerTrust.Trusted) {
                    Text("Trusted device", style = ShareKitTheme.typography.titleSmall, color = colors.onSurface)
                    Text("You've compared codes with $deviceName before.", style = ShareKitTheme.typography.caption, color = colors.onSurfaceVariant)
                } else {
                    Text("Verification code", style = ShareKitTheme.typography.caption, color = colors.onSurfaceVariant)
                    Text("${code.take(3)} ${code.drop(3)}", style = ShareKitTheme.typography.code, color = colors.onSurface)
                    Text("Check it matches the code on $deviceName. Once they accept, both devices remember each other.", style = ShareKitTheme.typography.caption, color = colors.onSurfaceVariant)
                }
            }
        }
        Text(message, style = ShareKitTheme.typography.body, color = if (status is TransferStatus.Failed || state is SendSheetState.Error) colors.error else colors.onSurface)
        if (!finished) {
            if (status == TransferStatus.Transferring) {
                LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
        ShareKitButton(
            text = if (finished) "Done" else "Cancel",
            onClick = if (finished) onClose else onCancel,
            style = if (finished) ButtonStyle.Primary else ButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

fun DeviceType.icon() = when (this) {
    DeviceType.Phone -> Icons.Outlined.Smartphone
    DeviceType.Tablet -> Icons.Outlined.TabletAndroid
    DeviceType.Laptop -> Icons.Outlined.Laptop
    DeviceType.Desktop -> Icons.Outlined.DesktopWindows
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

@Preview
@Composable
private fun SendStatusPreview() = ThemedPreview {
    SendStatusContent(
        state = SendSheetState.Sending(
            deviceName = "Priya's iPhone",
            progress = TransferProgress(
                transferId = "t",
                direction = TransferDirection.Outgoing,
                status = TransferStatus.Transferring,
                peer = DeviceInfo("p", "Priya's iPhone", "phone"),
                shortCode = "482913",
                peerTrust = PeerTrust.New,
                files = listOf(FileEntry(0, "IMG_2042.HEIC", 3_900_000)),
                bytesDone = 1_700_000,
            ),
        ),
        onCancel = {},
        onClose = {},
    )
}
