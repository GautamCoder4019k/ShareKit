package io.github.gautamcoder4019k.sharekit.feature.receive

import com.arkivanov.decompose.ComponentContext
import io.github.gautamcoder4019k.sharekit.data.models.AppSettings
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.data.settings.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

class ReceiveComponent(
    componentContext: ComponentContext,
    private val settings: SettingsRepository,
) : ComponentContext by componentContext {

    val state: StateFlow<AppSettings> = settings.settings

    fun setVisibility(visibility: Visibility) = settings.update { it.copy(visibility = visibility) }
}
