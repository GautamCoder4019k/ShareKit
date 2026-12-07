package io.github.gautamcoder4019k.sharekit.feature.receive

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import io.github.gautamcoder4019k.sharekit.core.formatBytes
import io.github.gautamcoder4019k.sharekit.core.pluralize
import io.github.gautamcoder4019k.sharekit.data.models.AppSettings
import io.github.gautamcoder4019k.sharekit.data.models.NetworkInvite
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.transfer.engine.PeerTrust
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferDirection
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferProgress
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferStatus
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeviceInfo
import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import io.github.gautamcoder4019k.sharekit.ui.components.ButtonStyle
import io.github.gautamcoder4019k.sharekit.ui.components.KnockHint
import io.github.gautamcoder4019k.sharekit.ui.components.SegmentedControl
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitButton
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitScaffold
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenVariants
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ThemedPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.VariantPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.glass
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.hazeContent
import kotlin.random.Random

@Composable
fun ReceiveScreen(component: ReceiveComponent, onSettings: (() -> Unit)?, contentPadding: PaddingValues) {
    val settings by component.state.collectAsStateWithLifecycle()
    val listening by component.listening.collectAsStateWithLifecycle()
    val request by component.request.collectAsStateWithLifecycle()
    val active by component.active.collectAsStateWithLifecycle()
    val invite by component.invite.collectAsStateWithLifecycle()
    val knockFelt by component.knockFelt.collectAsStateWithLifecycle()
    val receivedText by component.receivedText.collectAsStateWithLifecycle()
    ReceiveContent(
        settings = settings,
        invite = invite,
        knockAvailable = component.knockAvailable,
        knockFelt = knockFelt,
        receivedText = receivedText,
        listening = listening,
        active = active,
        savedFolder = component.savedFolder,
        onSetVisibility = component::setVisibility,
        onDismissResult = component::dismissResult,
        onSettings = onSettings,
        contentPadding = contentPadding,
    )
    request?.let { IncomingRequestDialog(it, onAccept = component::accept, onDecline = component::decline) }
}

@Composable
fun IncomingRequestDialog(request: ReceiveRequest, onAccept: () -> Unit, onDecline: () -> Unit) {
    val colors = ShareKitTheme.colors
    val total = request.files.sumOf { it.size }
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Receive from ${request.peerName}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("${pluralize(request.files.size, "file")} · ${formatBytes(total)}", style = ShareKitTheme.typography.body, color = colors.onSurface)
                Text(
                    request.files.take(3).joinToString("\n") { it.name } + if (request.files.size > 3) "\n…" else "",
                    style = ShareKitTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Column(Modifier.fillMaxWidth().glass(ShareKitTheme.shapes.medium, elevation = 0.dp).padding(12.dp)) {
                    if (request.trust == PeerTrust.Trusted) {
                        Text("Trusted device", style = ShareKitTheme.typography.titleSmall, color = colors.onSurface)
                        Text("You've compared codes with ${request.peerName} before.", style = ShareKitTheme.typography.caption, color = colors.onSurfaceVariant)
                    } else {
                        if (request.trust == PeerTrust.KeyChanged) {
                            Text(
                                "${request.peerName} has a new identity since you last connected. Compare the code carefully.",
                                style = ShareKitTheme.typography.caption,
                                color = colors.error,
                            )
                        }
                        Text("Verification code", style = ShareKitTheme.typography.caption, color = colors.onSurfaceVariant)
                        Text("${request.shortCode.take(3)} ${request.shortCode.drop(3)}", style = ShareKitTheme.typography.code, color = colors.onSurface)
                        Text(
                            "Check it matches the code on ${request.peerName}. Accepting remembers this device.",
                            style = ShareKitTheme.typography.caption,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = { ShareKitButton("Accept", onAccept) },
        dismissButton = { ShareKitButton("Decline", onDecline, style = ButtonStyle.Text) },
    )
}

@Composable
private fun TransferCard(progress: TransferProgress, savedFolder: String, onDismiss: () -> Unit, text: String? = null) {
    val colors = ShareKitTheme.colors
    val from = progress.peer?.name ?: "another device"
    val status = progress.status
    val message = when (status) {
        TransferStatus.Transferring -> "${(progress.fraction * 100).toInt()}% · ${formatBytes(progress.bytesDone)} of ${formatBytes(progress.bytesTotal)}"
        TransferStatus.Completed -> if (text != null) "Not saved as a file" else "Saved to $savedFolder"
        is TransferStatus.Declined -> "You declined"
        TransferStatus.Cancelled -> "Cancelled"
        is TransferStatus.Failed -> status.message
        else -> "Connecting…"
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().glass(ShareKitTheme.shapes.large).padding(16.dp),
    ) {
        Text(
            if (status == TransferStatus.Completed) "Received from $from" else "Receiving from $from",
            style = ShareKitTheme.typography.titleSmall,
            color = colors.onSurface,
        )
        Text("${pluralize(progress.files.size, "file")} · ${formatBytes(progress.bytesTotal)}", style = ShareKitTheme.typography.caption, color = colors.onSurfaceVariant)
        if (!status.isFinished) LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth())
        Text(message, style = ShareKitTheme.typography.bodySmall, color = if (status is TransferStatus.Failed) colors.error else colors.onSurfaceVariant)
        if (text != null && status == TransferStatus.Completed) {
            val clipboard = LocalClipboardManager.current
            SelectionContainer {
                Text(
                    text,
                    style = ShareKitTheme.typography.body,
                    color = colors.onSurface,
                    maxLines = 12,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().glass(ShareKitTheme.shapes.medium, elevation = 0.dp).padding(12.dp),
                )
            }
            ShareKitButton("Copy", { clipboard.setText(AnnotatedString(text)) })
        }
        if (status.isFinished) ShareKitButton("Dismiss", onDismiss, style = ButtonStyle.Text)
    }
}

@Composable
fun ReceiveContent(
    settings: AppSettings,
    onSetVisibility: (Visibility) -> Unit,
    onSettings: (() -> Unit)?,
    contentPadding: PaddingValues = PaddingValues(),
    listening: Listening = Listening.Ready,
    active: TransferProgress? = null,
    savedFolder: String = "Downloads/ShareKit",
    onDismissResult: () -> Unit = {},
    invite: NetworkInvite? = null,
    knockAvailable: Boolean = false,
    knockFelt: Boolean = false,
    receivedText: String? = null,
) {
    val colors = ShareKitTheme.colors

    ShareKitScaffold("Receive", contentPadding = contentPadding, onSettings = onSettings, scrollsUnderTopBar = true) { padding ->
        Column(Modifier.fillMaxSize().hazeContent().verticalScroll(rememberScrollState()).padding(padding)) {
            Column(
                verticalArrangement = Arrangement.spacedBy(28.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                Column {
                    Text(settings.deviceName, style = ShareKitTheme.typography.headline, color = colors.onBackground)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        if (listening !is Listening.Failed) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(12.dp), color = colors.primary)
                        }
                        Text(
                            when (listening) {
                                Listening.Starting -> "Getting ready…"
                                Listening.Ready -> "Waiting for files. Keep this screen open."
                                is Listening.Failed -> listening.message
                            },
                            style = ShareKitTheme.typography.bodySmall,
                            color = if (listening is Listening.Failed) colors.error else colors.onSurfaceVariant,
                        )
                    }
                }
                active?.let { TransferCard(it, savedFolder, onDismissResult, receivedText) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Who can send to you", style = ShareKitTheme.typography.label, color = colors.onSurfaceVariant)
                    SegmentedControl(
                        options = listOf(Visibility.Contacts, Visibility.Everyone),
                        selected = if (settings.visibility == Visibility.Everyone) Visibility.Everyone else Visibility.Contacts,
                        onSelect = onSetVisibility,
                        label = { if (it == Visibility.Everyone) "Everyone for 10 min" else "Contacts" },
                    )
                    Text(
                        if (settings.visibility == Visibility.Everyone) {
                            "Anyone nearby can send to you for 10 minutes. You still accept every transfer."
                        } else {
                            "Only trusted devices can send to you. Switch to Everyone to connect a new device."
                        },
                        style = ShareKitTheme.typography.caption,
                        color = colors.onSurfaceVariant,
                    )
                }
                if (settings.knockToConnect && knockAvailable) {
                    KnockHint(
                        title = if (knockFelt) "Knock felt" else "Tap phones together · preview",
                        subtitle = if (knockFelt) "Connecting by tap is coming; send from the other phone for now." else "Tap the top edges together to try it. Connecting by tap is coming.",
                    )
                }
                invite?.let { JoinCard(it, settings.deviceName) }
            }
        }
    }
}

@Composable
private fun JoinCard(invite: NetworkInvite, deviceName: String) {
    val colors = ShareKitTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().glass(ShareKitTheme.shapes.large).padding(20.dp),
    ) {
        Text("No shared Wi‑Fi?", style = ShareKitTheme.typography.titleSmall, color = colors.onSurface)
        Image(
            painter = rememberQrCodePainter(invite.qrText),
            contentDescription = "QR code to join $deviceName's network",
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .widthIn(max = 260.dp)
                .aspectRatio(1f)
                .clip(ShareKitTheme.shapes.medium)
                .background(Color.White)
                .padding(14.dp),
        )
        Text(
            "Scan with an iPhone camera to join $deviceName's network, then open ShareKit and send.",
            style = ShareKitTheme.typography.caption,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 280.dp),
        )
        Text(
            "On a computer, join Wi‑Fi “${invite.networkName}” with password ${invite.passphrase}",
            style = ShareKitTheme.typography.caption,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 280.dp),
        )
    }
}

@Preview
@Composable
private fun ReceiveContactsPreview() = ScreenPreview {
    ReceiveContent(AppSettings(deviceName = "Gautam's Pixel 9"), onSetVisibility = {}, onSettings = {}, invite = NetworkInvite("DIRECT-iP-ShareKit", "zNjYXjXGL5Bhfksm"))
}

@Preview
@Composable
private fun ReceiveEveryonePreview() = ScreenPreview {
    ReceiveContent(AppSettings(deviceName = "Gautam's Pixel 9", visibility = Visibility.Everyone), onSetVisibility = {}, onSettings = {})
}

@ScreenVariants
@Composable
private fun ReceiveVariants() = VariantPreview {
    ReceiveContent(AppSettings(deviceName = "Gautam's Pixel 9", visibility = Visibility.Everyone), onSetVisibility = {}, onSettings = {})
}

@Preview
@Composable
private fun ReceiveInProgressPreview() = ScreenPreview {
    ReceiveContent(
        settings = AppSettings(deviceName = "Gautam's Pixel 9"),
        onSetVisibility = {},
        onSettings = {},
        active = TransferProgress(
            transferId = "t",
            direction = TransferDirection.Incoming,
            status = TransferStatus.Transferring,
            peer = DeviceInfo("m", "Gautam's MacBook", "laptop"),
            files = listOf(FileEntry(0, "Trip.mp4", 248_000_000), FileEntry(1, "notes.pdf", 2_000_000)),
            bytesDone = 100_000_000,
        ),
    )
}

@Preview
@Composable
private fun IncomingRequestPreview() = ThemedPreview {
    IncomingRequestDialog(
        ReceiveRequest("Gautam's MacBook", "482913", PeerTrust.New, listOf(FileEntry(0, "Trip.mp4", 248_000_000), FileEntry(1, "notes.pdf", 2_000_000))),
        onAccept = {},
        onDecline = {},
    )
}
