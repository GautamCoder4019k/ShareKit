package io.github.gautamcoder4019k.sharekit.ui.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalColors = staticCompositionLocalOf { LightColors }
private val LocalTypography = staticCompositionLocalOf { DefaultTypography }
private val LocalSpacing = staticCompositionLocalOf { ShareKitSpacing() }
private val LocalShapes = staticCompositionLocalOf { ShareKitShapes() }
private val LocalSizes = staticCompositionLocalOf { ShareKitSizes() }

object ShareKitTheme {
    val colors: ShareKitColors
        @Composable @ReadOnlyComposable
        get() = LocalColors.current
    val typography: ShareKitTypography
        @Composable @ReadOnlyComposable
        get() = LocalTypography.current
    val spacing: ShareKitSpacing
        @Composable @ReadOnlyComposable
        get() = LocalSpacing.current
    val shapes: ShareKitShapes
        @Composable @ReadOnlyComposable
        get() = LocalShapes.current
    val sizes: ShareKitSizes
        @Composable @ReadOnlyComposable
        get() = LocalSizes.current
}

@Composable
fun ShareKitTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (dark) DarkColors else LightColors

    CompositionLocalProvider(
        LocalColors provides colors,
        LocalTypography provides DefaultTypography,
        LocalSpacing provides ShareKitSpacing(),
        LocalShapes provides ShareKitShapes(),
        LocalSizes provides ShareKitSizes(),
    ) {
        MaterialTheme(colorScheme = colors.toMaterialScheme(), typography = DefaultTypography.toMaterialTypography(), content = content)
    }
}

private fun ShareKitColors.toMaterialScheme() = if (isDark) {
    darkColorScheme(
        primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        background = background, onBackground = onBackground, surface = surface, onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant, outline = outline, outlineVariant = outlineVariant,
        error = error, onError = onError, errorContainer = errorContainer, onErrorContainer = onErrorContainer,
        inverseSurface = inverseSurface, inverseOnSurface = onInverseSurface, inversePrimary = inversePrimary, scrim = scrim,
    )
} else {
    lightColorScheme(
        primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        background = background, onBackground = onBackground, surface = surface, onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant, outline = outline, outlineVariant = outlineVariant,
        error = error, onError = onError, errorContainer = errorContainer, onErrorContainer = onErrorContainer,
        inverseSurface = inverseSurface, inverseOnSurface = onInverseSurface, inversePrimary = inversePrimary, scrim = scrim,
    )
}

private fun ShareKitTypography.toMaterialTypography() = Typography(
    displaySmall = display,
    headlineLarge = display,
    headlineMedium = display,
    headlineSmall = headline,
    titleLarge = headline,
    titleMedium = title,
    titleSmall = titleSmall,
    bodyLarge = body,
    bodyMedium = bodySmall,
    bodySmall = caption,
    labelLarge = label,
    labelMedium = caption,
    labelSmall = caption,
)
