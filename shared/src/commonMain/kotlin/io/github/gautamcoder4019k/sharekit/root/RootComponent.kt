package io.github.gautamcoder4019k.sharekit.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.replaceAll
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.hoc081098.flowext.select
import io.github.gautamcoder4019k.sharekit.core.decompose.componentScope
import io.github.gautamcoder4019k.sharekit.core.flow.safeCatch
import io.github.gautamcoder4019k.sharekit.data.files.FileOpener
import io.github.gautamcoder4019k.sharekit.data.files.FileThumbnails
import io.github.gautamcoder4019k.sharekit.data.history.HistoryRepository
import io.github.gautamcoder4019k.sharekit.data.knock.KnockDetector
import io.github.gautamcoder4019k.sharekit.data.models.Appearance
import io.github.gautamcoder4019k.sharekit.data.settings.SettingsRepository
import io.github.gautamcoder4019k.sharekit.data.transfer.TransferRepository
import io.github.gautamcoder4019k.sharekit.data.trust.TrustRepository
import io.github.gautamcoder4019k.sharekit.feature.welcome.WelcomeComponent
import io.github.gautamcoder4019k.sharekit.main.MainComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

interface RootComponent : BackHandlerOwner {
    val stack: Value<ChildStack<*, Child>>
    val appearance: StateFlow<Appearance>

    fun onBack()

    sealed interface Child {
        class Welcome(val component: WelcomeComponent) : Child
        class Main(val component: MainComponent) : Child
    }
}

@Factory(binds = [RootComponent::class])
class DefaultRootComponent(
    @InjectedParam componentContext: ComponentContext,
    private val settings: SettingsRepository,
    private val transfers: TransferRepository,
    private val history: HistoryRepository,
    private val trust: TrustRepository,
    private val opener: FileOpener,
    private val thumbnails: FileThumbnails,
    private val knock: KnockDetector,
) : RootComponent,
    ComponentContext by componentContext {

    private val scope: CoroutineScope = componentScope()
    private val navigation = StackNavigation<Config>()

    override val stack: Value<ChildStack<*, RootComponent.Child>> = childStack(
        source = navigation,
        serializer = Config.serializer(),
        initialConfiguration = if (settings.settings.value.onboarded) Config.Main else Config.Welcome,
        handleBackButton = true,
        childFactory = ::child,
    )

    override val appearance: StateFlow<Appearance> = settings.settings
        .select { it.appearance }
        .safeCatch()
        .stateIn(scope, SharingStarted.Eagerly, settings.settings.value.appearance)

    override fun onBack() = navigation.pop()

    private fun child(config: Config, context: ComponentContext): RootComponent.Child = when (config) {
        Config.Welcome -> RootComponent.Child.Welcome(
            WelcomeComponent(onGetStarted = {
                settings.update { it.copy(onboarded = true) }
                navigation.replaceAll(Config.Main)
            }),
        )

        Config.Main -> RootComponent.Child.Main(
            MainComponent(
                componentContext = context,
                settings = settings,
                transfers = transfers,
                history = history,
                trust = trust,
                opener = opener,
                thumbnails = thumbnails,
                knock = knock,
            ),
        )
    }

    @Serializable
    private sealed interface Config {
        @Serializable data object Welcome : Config

        @Serializable data object Main : Config
    }
}
