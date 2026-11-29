package io.github.gautamcoder4019k.sharekit

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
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
import org.jetbrains.skia.Image
import javax.swing.SwingUtilities

fun main() {
    val lifecycle = LifecycleRegistry()
    lateinit var root: RootComponent
    SwingUtilities.invokeAndWait { root = createRoot(DefaultComponentContext(lifecycle)) }

    application {
        val windowState = rememberWindowState(width = 1100.dp, height = 760.dp)
        LifecycleController(lifecycle, windowState)
        val icon = remember { BitmapPainter(loadAppIcon()) }
        Window(onCloseRequest = ::exitApplication, state = windowState, title = "ShareKit", icon = icon) {
            RootContent(root)
        }
    }
}

private fun loadAppIcon() = Image
    .makeFromEncoded(requireNotNull(object {}.javaClass.getResourceAsStream("/sharekit-icon.png")).use { it.readBytes() })
    .toComposeImageBitmap()
