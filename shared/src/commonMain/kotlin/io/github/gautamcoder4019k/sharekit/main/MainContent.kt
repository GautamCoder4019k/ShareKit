package io.github.gautamcoder4019k.sharekit.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arkivanov.decompose.ExperimentalDecomposeApi
import com.arkivanov.decompose.extensions.compose.experimental.stack.ChildStack
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.chrisbanes.haze.hazeSource
import io.github.gautamcoder4019k.sharekit.feature.history.HistoryScreen
import io.github.gautamcoder4019k.sharekit.feature.receive.ReceiveScreen
import io.github.gautamcoder4019k.sharekit.feature.send.SendScreen
import io.github.gautamcoder4019k.sharekit.feature.settings.SettingsScreen
import io.github.gautamcoder4019k.sharekit.feature.settings.TrustedDevicesScreen
import io.github.gautamcoder4019k.sharekit.ui.components.FloatingTabBar
import io.github.gautamcoder4019k.sharekit.ui.components.GlassSidebar
import io.github.gautamcoder4019k.sharekit.ui.components.NavItem
import io.github.gautamcoder4019k.sharekit.ui.core.ifNotNull
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.HazeLayer
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.LocalHazeState

private val tabItems = listOf(
    NavItem(Tab.Send, "Send", Icons.AutoMirrored.Outlined.Send),
    NavItem(Tab.Receive, "Receive", Icons.Outlined.Download),
    NavItem(Tab.History, "History", Icons.Outlined.History),
)

private sealed interface SidebarKey {
    data class Section(val tab: Tab) : SidebarKey
    data object Settings : SidebarKey
}

private val WideLayoutMinWidth = 700.dp

@Composable
fun MainContent(component: MainComponent) {
    val stack by component.pages.subscribeAsState()
    val selectedTab = (stack.active.configuration as? Page.Section)?.tab
    val deviceName by component.deviceName.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= WideLayoutMinWidth
        val sidebarWidth = (maxWidth * 0.24f).coerceIn(200.dp, 280.dp)
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (!wide && selectedTab != null) {
                    Box(Modifier.fillMaxWidth().navigationBarsPadding(), contentAlignment = Alignment.Center) {
                        FloatingTabBar(items = tabItems, selected = selectedTab, onSelect = component::selectTab)
                    }
                }
            },
        ) { padding ->
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    GlassSidebar(
                        items = tabItems.map { NavItem<SidebarKey>(SidebarKey.Section(it.key), it.label, it.icon) } +
                            NavItem(SidebarKey.Settings, "Settings", Icons.Outlined.Settings),
                        selected = selectedTab?.let(SidebarKey::Section) ?: SidebarKey.Settings,
                        onSelect = { key ->
                            when (key) {
                                is SidebarKey.Section -> component.selectTab(key.tab)
                                SidebarKey.Settings -> component.openSettings()
                            }
                        },
                        footer = deviceName,
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                            .width(sidebarWidth),
                    )
                    Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        PageContent(
                            component = component,
                            wide = true,
                            contentPadding = PaddingValues(bottom = padding.calculateBottomPadding()),
                            snackbar = snackbar,
                            modifier = Modifier.widthIn(max = 760.dp),
                        )
                    }
                }
            } else {
                PageContent(component, wide = false, contentPadding = padding, snackbar = snackbar)
            }
        }
    }
}

@OptIn(ExperimentalDecomposeApi::class)
@Composable
private fun PageContent(
    component: MainComponent,
    wide: Boolean,
    contentPadding: PaddingValues,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val onSettings = if (wide) null else component::openSettings
    val hazeState = LocalHazeState.current
    ChildStack(
        stack = component.pages,
        modifier = modifier.fillMaxSize().ifNotNull(hazeState) { hazeSource(it, zIndex = HazeLayer.PAGE) },
        animation = stackAnimation(fade()),
    ) { child ->
        when (val instance = child.instance) {
            is MainComponent.Child.Send -> SendScreen(instance.component, onSettings, contentPadding)
            is MainComponent.Child.Receive -> ReceiveScreen(instance.component, onSettings, contentPadding)
            is MainComponent.Child.History -> HistoryScreen(instance.component, onSettings, contentPadding, snackbar)
            is MainComponent.Child.Settings -> SettingsScreen(instance.component, showBack = !wide, contentPadding = contentPadding)
            is MainComponent.Child.TrustedDevices -> TrustedDevicesScreen(instance.component, contentPadding)
        }
    }
}
