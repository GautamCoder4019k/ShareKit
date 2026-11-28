package io.github.gautamcoder4019k.sharekit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gautamcoder4019k.sharekit.ui.core.debounceClickable
import io.github.gautamcoder4019k.sharekit.ui.core.ifNotNull
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ThemedPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.GlassStrength
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.glass

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, leading: @Composable (() -> Unit)? = null) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(start = 16.dp, bottom = 8.dp),
    ) {
        leading?.invoke()
        Text(text, style = ShareKitTheme.typography.label, color = ShareKitTheme.colors.onSurfaceVariant)
    }
}

@Composable
fun GlassGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier.fillMaxWidth().glass(ShareKitTheme.shapes.large), content = content)
}

@Composable
fun GroupDivider() {
    HorizontalDivider(color = ShareKitTheme.colors.onSurface.copy(alpha = 0.09f))
}

@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = { Chevron() },
    titleColor: Color = ShareKitTheme.colors.onSurface,
    onClick: (() -> Unit)? = null,
) {
    ListItem(
        headlineContent = {
            Text(title, style = ShareKitTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = subtitle?.let {
            { Text(it, style = ShareKitTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        },
        leadingContent = leading,
        trailingContent = trailing?.let {
            { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { it() } }
        },
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = titleColor,
            supportingColor = ShareKitTheme.colors.onSurfaceVariant,
        ),
        modifier = modifier.ifNotNull(onClick) { debounceClickable(onClick = it) },
    )
}

@Composable
fun Chevron() {
    Icon(
        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = null,
        tint = ShareKitTheme.colors.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
    )
}

@Composable
fun DeviceIcon(icon: ImageVector, modifier: Modifier = Modifier, accent: Boolean = false) {
    val colors = ShareKitTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .then(
                if (accent) {
                    Modifier.clip(CircleShape).background(colors.primaryContainer)
                } else {
                    Modifier.glass(CircleShape, GlassStrength.Strong, elevation = 0.dp)
                },
            ),
    ) {
        Icon(icon, contentDescription = null, tint = if (accent) colors.onPrimaryContainer else colors.onSurface, modifier = Modifier.size(20.dp))
    }
}

@Preview
@Composable
private fun GlassListPreview() = ThemedPreview {
    Column(modifier = Modifier.width(340.dp)) {
        SectionLabel("Nearby")
        GlassGroup {
            ListRow("Priya's iPhone", subtitle = "Trusted", leading = { DeviceIcon(Icons.Outlined.Smartphone) }, onClick = {})
            GroupDivider()
            ListRow("Dr. Anantharaman Venkatasubramanian's iPad Pro", subtitle = "New · you'll compare a code first", leading = { DeviceIcon(Icons.Outlined.Smartphone) }, onClick = {})
            GroupDivider()
            ListRow("Connect with a QR code", subtitle = "For a device that isn't listed", leading = { DeviceIcon(Icons.Outlined.QrCode2, accent = true) }, titleColor = ShareKitTheme.colors.primary, trailing = null, onClick = {})
        }
    }
}
