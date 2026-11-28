package io.github.gautamcoder4019k.sharekit.root

import com.arkivanov.decompose.ComponentContext
import io.github.gautamcoder4019k.sharekit.di.ShareKit
import org.koin.core.parameter.parametersOf

fun createRoot(componentContext: ComponentContext): RootComponent =
    ShareKit.init().get { parametersOf(componentContext) }
