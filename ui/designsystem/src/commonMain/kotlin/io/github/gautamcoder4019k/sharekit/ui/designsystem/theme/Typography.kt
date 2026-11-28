package io.github.gautamcoder4019k.sharekit.ui.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

@Immutable
data class ShareKitTypography(
    val display: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val titleSmall: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val code: TextStyle,
)

private fun style(size: Int, line: Int, weight: Int, trackingPx: Float = 0f, family: FontFamily = FontFamily.Default) = TextStyle(
    fontFamily = family,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = FontWeight(weight),
    letterSpacing = (trackingPx / size).em,
)

val DefaultTypography = ShareKitTypography(
    display = style(34, 41, 700, -0.4f),
    headline = style(22, 28, 700, -0.2f),
    title = style(17, 22, 600),
    titleSmall = style(16, 22, 600),
    body = style(17, 22, 400),
    bodySmall = style(15, 20, 400),
    label = style(15, 20, 500),
    caption = style(13, 18, 400),
    code = style(30, 36, 600, family = FontFamily.Monospace),
)
