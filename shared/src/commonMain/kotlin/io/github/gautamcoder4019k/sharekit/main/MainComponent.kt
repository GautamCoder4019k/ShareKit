package io.github.gautamcoder4019k.sharekit.main

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.bringToFront
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushToFront
import com.arkivanov.decompose.value.Value
import com.arkivanov.decompose.value.subscribe
import com.arkivanov.essenty.backhandler.BackCallback
import io.github.gautamcoder4019k.sharekit.data.history.HistoryRepository
import io.github.gautamcoder4019k.sharekit.data.media.MediaRepository
import io.github.gautamcoder4019k.sharekit.data.models.Appearance
import io.github.gautamcoder4019k.sharekit.data.nearby.NearbyRepository
import io.github.gautamcoder4019k.sharekit.data.settings.SettingsRepository
import io.github.gautamcoder4019k.sharekit.feature.history.HistoryComponent
import io.github.gautamcoder4019k.sharekit.feature.receive.ReceiveComponent
import io.github.gautamcoder4019k.sharekit.feature.send.SendComponent
import io.github.gautamcoder4019k.sharekit.feature.settings.AppearanceComponent
import io.github.gautamcoder4019k.sharekit.feature.settings.SettingsComponent
import io.github.gautamcoder4019k.sharekit.core.decompose.componentScope
import io.github.gautamcoder4019k.sharekit.core.flow.safeCatch
import com.hoc081098.flowext.select
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable

@Serializable
enum class Tab { Send, Receive, History }

@Serializable
sealed interface Page {
    @Serializable data class Section(val tab: Tab) : Page
    @Serializable data object Settings : Page
    @Serializable data object Appearance : Page
}

class MainComponent(
    componentContext: ComponentContext,
    private val settings: SettingsRepository,
    private val media: MediaRepository,
    private val nearby: NearbyRepository,
    private val history: HistoryRepository,
) : ComponentContext by componentContext {

    private val navigation = StackNavigation<Page>()

    val pages: Value<ChildStack<Page, Child>> = childStack(
        source = navigation,
        serializer = Page.serializer(),
        initialConfiguration = Page.Section(Tab.Send),
        handleBackButton = false,
        childFactory = ::child,
    )

    private val backCallback = BackCallback(isEnabled = false) { navigation.pop() }

    init {
        backHandler.register(backCallback)
        pages.subscribe { backCallback.isEnabled = it.active.configuration !is Page.Section }
    }

    private val scope = componentScope()

    val deviceName: StateFlow<String> = settings.settings
        .select { it.deviceName }
        .safeCatch()
        .stateIn(scope, SharingStarted.Eagerly, settings.settings.value.deviceName)

    fun selectTab(tab: Tab) = navigation.bringToFront(Page.Section(tab))

    fun openSettings() = navigation.bringToFront(Page.Settings)

    private fun child(page: Page, context: ComponentContext): Child = when (page) {
        is Page.Section -> when (page.tab) {
            Tab.Send -> Child.Send(SendComponent(context, media, nearby, settings, onChangeVisibility = { selectTab(Tab.Receive) }))
            Tab.Receive -> Child.Receive(ReceiveComponent(context, settings))
            Tab.History -> Child.History(HistoryComponent(context, history))
        }
        Page.Settings -> Child.Settings(
            SettingsComponent(
                componentContext = context,
                settings = settings,
                openAppearance = { navigation.pushToFront(Page.Appearance) },
                onBack = navigation::pop,
            ),
        )
        Page.Appearance -> Child.Appearance(AppearanceComponent(context, settings, onBack = navigation::pop))
    }

    sealed interface Child {
        class Send(val component: SendComponent) : Child
        class Receive(val component: ReceiveComponent) : Child
        class History(val component: HistoryComponent) : Child
        class Settings(val component: SettingsComponent) : Child
        class Appearance(val component: AppearanceComponent) : Child
    }
}
