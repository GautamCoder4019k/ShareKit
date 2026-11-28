package io.github.gautamcoder4019k.sharekit.root

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arkivanov.decompose.ExperimentalDecomposeApi
import com.arkivanov.decompose.extensions.compose.experimental.stack.ChildStack
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.PredictiveBackParams
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.plus
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.slide
import com.arkivanov.decompose.extensions.compose.experimental.stack.animation.stackAnimation
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.gautamcoder4019k.sharekit.data.models.Appearance
import io.github.gautamcoder4019k.sharekit.feature.welcome.WelcomeScreen
import io.github.gautamcoder4019k.sharekit.main.MainContent
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.HazeLayer
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.LocalHazeState
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.screenBackdrop

@OptIn(ExperimentalDecomposeApi::class)
@Composable
fun RootContent(component: RootComponent, modifier: Modifier = Modifier) {
    val appearance by component.appearance.collectAsStateWithLifecycle()
    val hazeState = rememberHazeState()
    val dark = when (appearance) {
        Appearance.System -> isSystemInDarkTheme()
        Appearance.Light -> false
        Appearance.Dark -> true
    }
    ShareKitTheme(dark) {
        CompositionLocalProvider(LocalHazeState provides hazeState) {
            Box(modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().screenBackdrop().hazeSource(hazeState, zIndex = HazeLayer.BACKDROP))
                ChildStack(
                    stack = component.stack,
                    animation = stackAnimation(
                        animator = fade() + slide(),
                        predictiveBackParams = {
                            PredictiveBackParams(backHandler = component.backHandler, onBack = component::onBack)
                        },
                    ),
                ) { child ->
                    when (val instance = child.instance) {
                        is RootComponent.Child.Welcome -> WelcomeScreen(instance.component)
                        is RootComponent.Child.Main -> MainContent(instance.component)
                    }
                }
            }
        }
    }
}
