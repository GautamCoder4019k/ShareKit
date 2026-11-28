package io.github.gautamcoder4019k.sharekit.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import io.github.gautamcoder4019k.sharekit.ui.components.GlassIconButton
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareKitScaffold(
    title: String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    large: Boolean = true,
    onBack: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val colors = ShareKitTheme.colors
    val layoutDirection = LocalLayoutDirection.current
    val scrollBehavior = if (large) {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    } else {
        TopAppBarDefaults.pinnedScrollBehavior()
    }
    val barColors = TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = colors.background.copy(alpha = 0.9f),
        titleContentColor = colors.onBackground,
        navigationIconContentColor = colors.primary,
        actionIconContentColor = colors.onSurface,
    )
    val navigationIcon: @Composable () -> Unit = {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
        }
    }
    val actions: @Composable RowScope.() -> Unit = {
        if (onSettings != null) GlassIconButton(Icons.Outlined.Settings, "Settings", onSettings, Modifier.padding(end = 8.dp))
    }
    Scaffold(
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .padding(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection),
            ),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            if (large) {
                MediumTopAppBar(
                    title = { Text(title) },
                    navigationIcon = navigationIcon,
                    actions = actions,
                    colors = barColors,
                    scrollBehavior = scrollBehavior,
                )
            } else {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = navigationIcon,
                    actions = actions,
                    colors = barColors,
                    scrollBehavior = scrollBehavior,
                )
            }
        },
    ) { inner ->
        content(PaddingValues(top = inner.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding()))
    }
}
