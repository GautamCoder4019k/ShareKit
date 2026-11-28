package io.github.gautamcoder4019k.sharekit

import androidx.compose.ui.window.ComposeUIViewController
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import io.github.gautamcoder4019k.sharekit.root.RootContent
import io.github.gautamcoder4019k.sharekit.root.createRoot

fun MainViewController() = run {
    val lifecycle = LifecycleRegistry()
    val root = createRoot(DefaultComponentContext(lifecycle))
    lifecycle.resume()
    ComposeUIViewController { RootContent(root) }
}
