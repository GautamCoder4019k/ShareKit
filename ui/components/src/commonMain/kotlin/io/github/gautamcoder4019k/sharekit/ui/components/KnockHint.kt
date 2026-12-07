package io.github.gautamcoder4019k.sharekit.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gautamcoder4019k.sharekit.ui.components.DeviceIcon
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ThemedPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.glass

@Composable
fun KnockHint(title: String = "Tap phones together · preview", subtitle: String = "Detects the tap; connecting by tap is coming. Pick a device below.") {
    val colors = ShareKitTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().glass(ShareKitTheme.shapes.medium, elevation = 0.dp).padding(12.dp),
    ) {
        DeviceIcon(Icons.Outlined.Vibration)
        Column {
            Text(title, style = ShareKitTheme.typography.titleSmall, color = colors.onSurface)
            Text(subtitle, style = ShareKitTheme.typography.caption, color = colors.onSurfaceVariant)
        }
    }
}

@Preview
@Composable
private fun KnockHintPreview() = ThemedPreview { KnockHint() }
