package io.github.gautamcoder4019k.sharekit.feature.receive

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gautamcoder4019k.sharekit.data.models.AppSettings
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.ui.components.KnockHint
import io.github.gautamcoder4019k.sharekit.ui.components.SegmentedControl
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitScaffold
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenVariants
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.VariantPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.glass
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.hazeContent
import kotlin.random.Random

@Composable
fun ReceiveScreen(component: ReceiveComponent, onSettings: (() -> Unit)?, contentPadding: PaddingValues) {
    val settings by component.state.collectAsStateWithLifecycle()
    ReceiveContent(settings, onSetVisibility = component::setVisibility, onSettings = onSettings, contentPadding = contentPadding)
}

@Composable
fun ReceiveContent(
    settings: AppSettings,
    onSetVisibility: (Visibility) -> Unit,
    onSettings: (() -> Unit)?,
    contentPadding: PaddingValues = PaddingValues(),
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
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(12.dp), color = colors.primary)
                        Text("Waiting for files. Keep this screen open.", style = ShareKitTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Who can send to you", style = ShareKitTheme.typography.label, color = colors.onSurfaceVariant)
                    SegmentedControl(
                        options = listOf(Visibility.Contacts, Visibility.Everyone),
                        selected = if (settings.visibility == Visibility.Everyone) Visibility.Everyone else Visibility.Contacts,
                        onSelect = onSetVisibility,
                        label = { if (it == Visibility.Everyone) "Everyone for 10 min" else "Contacts" },
                    )
                    Text(
                        if (settings.visibility == Visibility.Everyone) "Anyone nearby can find you for 10 minutes. You still accept every transfer."
                        else "Only people in your contacts can find you.",
                        style = ShareKitTheme.typography.caption,
                        color = colors.onSurfaceVariant,
                    )
                }
                if (settings.knockToConnect) KnockHint("Tap phones together to receive", "Both phones need ShareKit open")
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().glass(ShareKitTheme.shapes.large).padding(20.dp),
                ) {
                    QrPlaceholder(seed = settings.deviceName.hashCode(), label = "QR code to send files to ${settings.deviceName}")
                    Text("Or scan to send", style = ShareKitTheme.typography.titleSmall, color = colors.onSurface)
                    Text(
                        "Works from any phone camera or laptop browser. No app needed on their side.",
                        style = ShareKitTheme.typography.caption,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 260.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun QrPlaceholder(seed: Int, label: String) {
    val modules = 25
    val cells = remember(seed) {
        val random = Random(seed)
        List(modules * modules) { random.nextFloat() < 0.48f }
    }
    Canvas(
        Modifier
            .fillMaxWidth(0.62f)
            .widthIn(max = 260.dp)
            .aspectRatio(1f)
            .clip(ShareKitTheme.shapes.medium)
            .background(Color.White)
            .padding(14.dp)
            .semantics { contentDescription = label },
    ) {
        val cell = size.width / modules
        fun finder(col: Int, row: Int) {
            drawRect(Color.Black, Offset(col * cell, row * cell), Size(7 * cell, 7 * cell))
            drawRect(Color.White, Offset((col + 1) * cell, (row + 1) * cell), Size(5 * cell, 5 * cell))
            drawRect(Color.Black, Offset((col + 2) * cell, (row + 2) * cell), Size(3 * cell, 3 * cell))
        }
        for (row in 0 until modules) {
            for (col in 0 until modules) {
                val inFinder = (col < 8 && row < 8) || (col >= modules - 8 && row < 8) || (col < 8 && row >= modules - 8)
                if (!inFinder && cells[row * modules + col]) {
                    drawRect(Color.Black, Offset(col * cell, row * cell), Size(cell, cell))
                }
            }
        }
        finder(0, 0)
        finder(modules - 7, 0)
        finder(0, modules - 7)
    }
}

@Preview
@Composable
private fun ReceiveContactsPreview() = ScreenPreview {
    ReceiveContent(AppSettings(deviceName = "Gautam's Pixel 9"), onSetVisibility = {}, onSettings = {})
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
