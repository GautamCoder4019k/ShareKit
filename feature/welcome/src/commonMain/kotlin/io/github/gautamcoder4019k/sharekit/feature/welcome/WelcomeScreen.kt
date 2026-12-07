package io.github.gautamcoder4019k.sharekit.feature.welcome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Tablet
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gautamcoder4019k.sharekit.ui.components.ShareKitButton
import io.github.gautamcoder4019k.sharekit.ui.designsystem.icon.ShareKitLogo
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ScreenVariants
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.VariantPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import kotlin.math.cos
import kotlin.math.sin

private val WideLayoutMinWidth = 700.dp

@Composable
fun WelcomeScreen(component: WelcomeComponent) = WelcomeContent(component.onGetStarted)

@Composable
fun WelcomeContent(onGetStarted: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (maxWidth >= WideLayoutMinWidth) {
            Column(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 32.dp)) {
                Brand()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    Orbit(Modifier.weight(1f, fill = false).widthIn(max = 440.dp))
                    Copy(centered = false, onGetStarted = onGetStarted, modifier = Modifier.weight(1f, fill = false).widthIn(max = 400.dp))
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                Brand()
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Orbit(Modifier.fillMaxWidth().widthIn(max = 360.dp))
                }
                Copy(centered = true, onGetStarted = onGetStarted)
            }
        }
    }
}

@Composable
private fun Brand() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(ShareKitLogo, contentDescription = null, tint = ShareKitTheme.colors.primary, modifier = Modifier.size(20.dp))
        Text("ShareKit", style = ShareKitTheme.typography.label, color = ShareKitTheme.colors.onSurface)
    }
}

@Composable
private fun Copy(centered: Boolean, onGetStarted: () -> Unit, modifier: Modifier = Modifier) {
    val align = if (centered) TextAlign.Center else TextAlign.Start
    Column(
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start) {
            Text(
                "Send files to any device nearby",
                style = ShareKitTheme.typography.display.copy(fontSize = if (centered) 30.sp else 40.sp, lineHeight = if (centered) 36.sp else 46.sp),
                color = ShareKitTheme.colors.onBackground,
                textAlign = align,
            )
            Text(
                "Phones, tablets and computers. No router or internet needed with an Android phone nearby.",
                style = ShareKitTheme.typography.body,
                color = ShareKitTheme.colors.onSurfaceVariant,
                textAlign = align,
                modifier = Modifier.widthIn(max = 340.dp),
            )
        }
        ShareKitButton("Get started", onGetStarted, modifier = Modifier.fillMaxWidth())
    }
}

private data class OrbitItem(val icon: ImageVector, val angle: Float, val radiusFraction: Float, val chip: ChipTone? = null)

private enum class ChipTone { Photo, Video, Document, Audio }

private val orbitItems = listOf(
    OrbitItem(Icons.Outlined.Smartphone, -135f, 0.4f),
    OrbitItem(Icons.Outlined.Laptop, -45f, 0.4f),
    OrbitItem(Icons.Outlined.DesktopWindows, 45f, 0.4f),
    OrbitItem(Icons.Outlined.Tablet, 135f, 0.4f),
    OrbitItem(Icons.Outlined.Image, -90f, 0.25f, ChipTone.Photo),
    OrbitItem(Icons.Outlined.Movie, 0f, 0.25f, ChipTone.Video),
    OrbitItem(Icons.Outlined.Description, 90f, 0.25f, ChipTone.Document),
    OrbitItem(Icons.Outlined.MusicNote, 180f, 0.25f, ChipTone.Audio),
)

@Composable
private fun Orbit(modifier: Modifier) {
    val colors = ShareKitTheme.colors
    BoxWithConstraints(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        val side = maxWidth
        val cardSize = (side * 0.14f).coerceIn(40.dp, 64.dp)
        val chipSize = (side * 0.09f).coerceIn(28.dp, 44.dp)
        val coreSize = (side * 0.19f).coerceIn(56.dp, 88.dp)
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = colors.primary.copy(alpha = 0.35f),
                radius = size.minDimension * 0.4f,
                style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f))),
            )
        }
        orbitItems.forEach { item ->
            val radians = item.angle * kotlin.math.PI.toFloat() / 180f
            val x = side * item.radiusFraction * cos(radians)
            val y = side * item.radiusFraction * sin(radians)
            Box(Modifier.offset(x, y)) {
                if (item.chip != null) FileChip(item.icon, item.chip, chipSize) else DeviceCard(item.icon, cardSize)
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(coreSize)
                .shadow(8.dp, RoundedCornerShape(30))
                .clip(RoundedCornerShape(30))
                .background(colors.primary),
        ) {
            Icon(ShareKitLogo, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.fillMaxSize(0.5f))
        }
    }
}

@Composable
private fun DeviceCard(icon: ImageVector, size: Dp) {
    val colors = ShareKitTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .shadow(3.dp, RoundedCornerShape(30))
            .clip(RoundedCornerShape(30))
            .background(colors.surface),
    ) {
        Icon(icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.fillMaxSize(0.46f))
    }
}

@Composable
private fun FileChip(icon: ImageVector, tone: ChipTone, size: Dp) {
    val colors = ShareKitTheme.colors
    val (container, content) = when (tone) {
        ChipTone.Photo -> colors.infoContainer to colors.onInfoContainer
        ChipTone.Video -> colors.errorContainer to colors.onErrorContainer
        ChipTone.Document -> colors.primaryContainer to colors.onPrimaryContainer
        ChipTone.Audio -> colors.successContainer to colors.onSuccessContainer
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .shadow(2.dp, RoundedCornerShape(32))
            .clip(RoundedCornerShape(32))
            .background(container),
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.fillMaxSize(0.5f))
    }
}

@Preview
@Composable
private fun WelcomePhonePreview() = ScreenPreview { WelcomeContent(onGetStarted = {}) }

@Preview
@Composable
private fun WelcomeDesktopPreview() = ScreenPreview(width = 1100.dp, height = 720.dp) { WelcomeContent(onGetStarted = {}) }

@ScreenVariants
@Composable
private fun WelcomeVariants() = VariantPreview(contentMaxWidth = 4000.dp) { WelcomeContent(onGetStarted = {}) }
