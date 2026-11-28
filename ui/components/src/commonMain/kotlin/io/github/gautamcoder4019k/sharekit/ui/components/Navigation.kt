package io.github.gautamcoder4019k.sharekit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gautamcoder4019k.sharekit.ui.designsystem.icon.ShareKitLogo
import io.github.gautamcoder4019k.sharekit.ui.designsystem.preview.ThemedPreview
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.GlassBackdrop
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.GlassStrength
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.glass

data class NavItem<T>(val key: T, val label: String, val icon: ImageVector)

@Composable
fun <T> FloatingTabBar(
    items: List<NavItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ShareKitTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .glass(ShareKitTheme.shapes.pill, GlassStrength.Strong, elevation = 8.dp, backdrop = GlassBackdrop.Page)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        items.forEach { item ->
            val isSelected = item.key == selected
            ShortNavigationBarItem(
                selected = isSelected,
                onClick = { onSelect(item.key) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = {
                    Text(
                        item.label,
                        style = ShareKitTheme.typography.caption.copy(fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium),
                    )
                },
                colors = ShortNavigationBarItemDefaults.colors(
                    selectedIconColor = colors.primary,
                    selectedTextColor = colors.primary,
                    selectedIndicatorColor = Color.Transparent,
                    unselectedIconColor = colors.onSurfaceVariant,
                    unselectedTextColor = colors.onSurfaceVariant,
                ),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun <T> GlassSidebar(
    items: List<NavItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    footer: String,
    modifier: Modifier = Modifier,
) {
    val colors = ShareKitTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .fillMaxHeight()
            .padding(12.dp)
            .glass(ShareKitTheme.shapes.large)
            .padding(horizontal = 12.dp, vertical = 24.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 12.dp, bottom = 20.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(28.dp).clip(ShareKitTheme.shapes.small).background(colors.primary),
            ) {
                Icon(ShareKitLogo, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(18.dp))
            }
            Text("ShareKit", style = ShareKitTheme.typography.title, color = colors.onSurface)
        }
        items.forEach { item ->
            val isSelected = item.key == selected
            NavigationDrawerItem(
                selected = isSelected,
                onClick = { onSelect(item.key) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(item.label, style = ShareKitTheme.typography.label) },
                shape = ShareKitTheme.shapes.small,
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = colors.surface.copy(alpha = if (colors.isDark) 0.16f else 0.8f),
                    unselectedContainerColor = Color.Transparent,
                    selectedIconColor = colors.onSurface,
                    selectedTextColor = colors.onSurface,
                    unselectedIconColor = colors.onSurfaceVariant,
                    unselectedTextColor = colors.onSurfaceVariant,
                ),
            )
        }
        Spacer(Modifier.weight(1f))
        Text(footer, style = ShareKitTheme.typography.caption, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp))
    }
}

private val previewItems = listOf(
    NavItem("send", "Send", Icons.AutoMirrored.Outlined.Send),
    NavItem("receive", "Receive", Icons.Outlined.Download),
    NavItem("history", "History", Icons.Outlined.History),
)

@Preview
@Composable
private fun FloatingTabBarPreview() = ThemedPreview {
    Box(Modifier.width(390.dp)) { FloatingTabBar(previewItems, "send", onSelect = {}) }
}

@Preview
@Composable
private fun GlassSidebarPreview() = ThemedPreview {
    Box(Modifier.height(560.dp).width(240.dp)) {
        GlassSidebar(previewItems + NavItem("settings", "Settings", Icons.Outlined.Settings), "history", onSelect = {}, footer = "Gautam's MacBook Pro")
    }
}
