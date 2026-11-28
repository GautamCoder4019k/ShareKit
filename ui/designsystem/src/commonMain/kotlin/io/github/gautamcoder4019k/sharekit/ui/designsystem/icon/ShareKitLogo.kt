package io.github.gautamcoder4019k.sharekit.ui.designsystem.icon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ThemedPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme

private fun PathBuilder.roundRect(x: Float, y: Float, w: Float, h: Float, r: Float) {
    moveTo(x + r, y)
    lineTo(x + w - r, y)
    quadTo(x + w, y, x + w, y + r)
    lineTo(x + w, y + h - r)
    quadTo(x + w, y + h, x + w - r, y + h)
    lineTo(x + r, y + h)
    quadTo(x, y + h, x, y + h - r)
    lineTo(x, y + r)
    quadTo(x, y, x + r, y)
    close()
}

val ShareKitLogo: ImageVector by lazy {
    val stroke = SolidColor(Color.Black)
    fun ImageVector.Builder.line(block: PathBuilder.() -> Unit) = path(
        stroke = stroke,
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block,
    )

    ImageVector.Builder(name = "ShareKitLogo", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            group(rotate = -12f, pivotX = 5.4f, pivotY = 14.1f) {
                line { roundRect(2.3f, 8.6f, 6.2f, 11f, 1.6f) }
            }
            line { roundRect(10.6f, 7.2f, 11f, 8f, 1.4f) }
            line {
                moveTo(9.4f, 18.6f)
                horizontalLineToRelative(13.4f)
            }
            line {
                moveTo(9.6f, 3.2f)
                verticalLineToRelative(1.9f)
                moveTo(7f, 4.1f)
                lineToRelative(0.9f, 1.3f)
                moveTo(12.2f, 4.1f)
                lineToRelative(-0.9f, 1.3f)
            }
        }
        .build()
}

@Preview
@Composable
private fun ShareKitLogoPreview() = ThemedPreview {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(ShareKitTheme.colors.primary), contentAlignment = Alignment.Center) {
            Icon(ShareKitLogo, contentDescription = null, tint = ShareKitTheme.colors.onPrimary, modifier = Modifier.size(40.dp))
        }
        Icon(ShareKitLogo, contentDescription = null, tint = ShareKitTheme.colors.primary, modifier = Modifier.size(24.dp))
    }
}
