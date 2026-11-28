package io.github.gautamcoder4019k.sharekit.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gautamcoder4019k.sharekit.ui.core.rememberDebounceAction
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ThemedPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.GlassStrength
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.glass

enum class ButtonStyle { Primary, Secondary, Text, Danger }

@Composable
fun ShareKitButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val colors = ShareKitTheme.colors
    val shape = ShareKitTheme.shapes.pill
    val content: @Composable RowScope.() -> Unit = {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = ShareKitTheme.typography.label.copy(fontWeight = FontWeight.SemiBold))
    }
    val debounced = rememberDebounceAction(action = onClick)
    val sized = modifier.defaultMinSize(minHeight = ShareKitTheme.sizes.control, minWidth = ShareKitTheme.sizes.touch)
    when (style) {
        ButtonStyle.Primary, ButtonStyle.Danger -> Button(
            onClick = debounced,
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (style == ButtonStyle.Danger) colors.error else colors.primary,
                contentColor = if (style == ButtonStyle.Danger) colors.onError else colors.onPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 20.dp),
            modifier = sized,
            content = content,
        )

        ButtonStyle.Secondary -> TextButton(
            onClick = debounced,
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.primary),
            contentPadding = PaddingValues(horizontal = 20.dp),
            modifier = sized.glass(shape, GlassStrength.Strong, 1.dp),
            content = content,
        )

        ButtonStyle.Text -> TextButton(
            onClick = debounced,
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.primary),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = sized,
            content = content,
        )
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = rememberDebounceAction(action = onClick),
        colors = IconButtonDefaults.iconButtonColors(contentColor = ShareKitTheme.colors.onSurface),
        modifier = modifier.size(ShareKitTheme.sizes.touch).glass(ShareKitTheme.shapes.pill, elevation = 1.dp),
    ) {
        Icon(icon, contentDescription)
    }
}

@Preview
@Composable
private fun ButtonsPreview() = ThemedPreview {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ShareKitButton("Choose device", onClick = {})
        ShareKitButton("Show QR code", onClick = {}, style = ButtonStyle.Secondary)
        ShareKitButton("Not now", onClick = {}, style = ButtonStyle.Text)
        ShareKitButton("Remove", onClick = {}, style = ButtonStyle.Danger)
        ShareKitButton("Choose device", onClick = {}, enabled = false)
        GlassIconButton(Icons.Outlined.Settings, "Settings", onClick = {})
    }
}
