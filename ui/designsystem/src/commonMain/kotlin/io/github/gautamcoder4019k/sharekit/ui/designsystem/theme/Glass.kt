package io.github.gautamcoder4019k.sharekit.ui.designsystem.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

enum class GlassStrength(val alpha: Float, val tintAlpha: Float) {
    Regular(alpha = 0.62f, tintAlpha = 0.38f),
    Strong(alpha = 0.82f, tintAlpha = 0.6f),
}

val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

@Composable
fun Modifier.glass(
    shape: RoundedCornerShape,
    strength: GlassStrength = GlassStrength.Regular,
    elevation: Dp = 2.dp,
): Modifier {
    val colors = ShareKitTheme.colors
    val hazeState = LocalHazeState.current
    val shadowed = shadow(
        elevation,
        shape,
        clip = false,
        ambientColor = colors.scrim.copy(alpha = 0.12f),
        spotColor = colors.scrim.copy(alpha = 0.12f),
    )
    if (hazeState == null) {
        return shadowed
            .clip(shape)
            .background(colors.surface.copy(alpha = strength.alpha))
            .border(1.dp, colors.surface.copy(alpha = 0.7f), shape)
    }
    val glassTint = colors.surface.copy(alpha = strength.tintAlpha)
    val style = remember(shape, glassTint) {
        GlassStyle.regular.then {
            shape(shape)
            tint(glassTint)
        }
    }
    return shadowed
        .hazeGlass(input = HazeInput.Backdrop(hazeState), style = style)
        .clip(shape)
}

@Composable
fun Modifier.screenBackdrop(): Modifier {
    val colors = ShareKitTheme.colors
    return this
        .background(colors.background)
        .drawWithCache {
            val drawable = size.width > 0f && size.height > 0f && size.width.isFinite() && size.height.isFinite()
            if (!drawable) return@drawWithCache onDrawBehind {}
            val topLeftGlow = Brush.linearGradient(
                0f to colors.primaryContainer,
                0.55f to Color.Transparent,
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            val rightGlow = Brush.linearGradient(
                0f to colors.infoContainer.copy(alpha = 0.8f),
                0.5f to Color.Transparent,
                start = Offset(size.width, size.height * 0.3f),
                end = Offset(0f, size.height * 0.6f),
            )
            onDrawBehind {
                drawRect(topLeftGlow)
                drawRect(rightGlow)
            }
        }
}
