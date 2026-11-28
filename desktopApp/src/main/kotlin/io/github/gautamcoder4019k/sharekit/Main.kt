package io.github.gautamcoder4019k.sharekit

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.extensions.compose.lifecycle.LifecycleController
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import io.github.gautamcoder4019k.sharekit.root.RootComponent
import io.github.gautamcoder4019k.sharekit.root.RootContent
import io.github.gautamcoder4019k.sharekit.root.createRoot
import javax.swing.SwingUtilities

fun main() {
    val lifecycle = LifecycleRegistry()
    lateinit var root: RootComponent
    SwingUtilities.invokeAndWait { root = createRoot(DefaultComponentContext(lifecycle)) }

    application {
        val windowState = rememberWindowState(width = 1100.dp, height = 760.dp)
        LifecycleController(lifecycle, windowState)
        Window(onCloseRequest = ::exitApplication, state = windowState, title = "ShareKit") {
            RootContent(root)
        }
    }
}
