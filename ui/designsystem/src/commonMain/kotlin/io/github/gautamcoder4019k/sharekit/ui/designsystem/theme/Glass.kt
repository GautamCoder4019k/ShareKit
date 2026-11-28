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
import dev.chrisbanes.haze.HazeSourceSelection
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.hazeSource

enum class GlassStrength(val alpha: Float, val tintAlpha: Float, val darkTintAlpha: Float) {
    Regular(alpha = 0.62f, tintAlpha = 0.38f, darkTintAlpha = 0.45f),
    Strong(alpha = 0.82f, tintAlpha = 0.6f, darkTintAlpha = 0.72f),
}

val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

enum class GlassBackdrop { Background, Content, Page }

private val FlatOptics = GlassOptics.regular.copy(refractionStrength = 0f)

object HazeLayer {
    const val Backdrop = 0f
    const val Page = 1f
    const val Content = 2f
}

@Composable
fun Modifier.hazeContent(): Modifier {
    val hazeState = LocalHazeState.current ?: return this
    return hazeSource(hazeState, zIndex = HazeLayer.Content)
}

@Composable
fun Modifier.glass(
    shape: RoundedCornerShape,
    strength: GlassStrength = GlassStrength.Regular,
    elevation: Dp = 2.dp,
    backdrop: GlassBackdrop = GlassBackdrop.Background,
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
    val glassTint = if (colors.isDark) {
        colors.surfaceContainerHigh.copy(alpha = strength.darkTintAlpha)
    } else {
        colors.surface.copy(alpha = strength.tintAlpha)
    }
    val style = remember(shape, glassTint) {
        GlassStyle.regular.then {
            shape(shape)
            tint(glassTint)
            optics(FlatOptics)
        }
    }
    val input = remember(hazeState, backdrop) {
        val selection = when (backdrop) {
            GlassBackdrop.Background -> HazeSourceSelection.All.where { it.zIndex == HazeLayer.Backdrop }
            GlassBackdrop.Content -> HazeSourceSelection.All.where { it.zIndex != HazeLayer.Page }
            GlassBackdrop.Page -> HazeSourceSelection.All.where { it.zIndex != HazeLayer.Content }
        }
        HazeInput.Backdrop(HazeInput.Sources(hazeState, selection))
    }
    val rim = if (colors.isDark) colors.onSurface.copy(alpha = 0.12f) else colors.surface.copy(alpha = 0.7f)
    return this
        .hazeGlass(input = input, style = style)
        .clip(shape)
        .background(glassTint)
        .border(1.dp, rim, shape)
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
