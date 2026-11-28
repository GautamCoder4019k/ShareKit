package io.github.gautamcoder4019k.sharekit.feature.settings

import com.arkivanov.decompose.ComponentContext
import io.github.gautamcoder4019k.sharekit.data.models.AppSettings
import io.github.gautamcoder4019k.sharekit.data.models.Appearance
import io.github.gautamcoder4019k.sharekit.data.settings.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

class SettingsComponent(
    componentContext: ComponentContext,
    private val settings: SettingsRepository,
    val openAppearance: () -> Unit,
    val onBack: () -> Unit,
) : ComponentContext by componentContext {

    val state: StateFlow<AppSettings> = settings.settings

    fun setKnockToConnect(enabled: Boolean) = settings.update { it.copy(knockToConnect = enabled) }

    fun setEncryption(enabled: Boolean) = settings.update { it.copy(encryptTransfers = enabled) }
}

class AppearanceComponent(
    componentContext: ComponentContext,
    private val settings: SettingsRepository,
    val onBack: () -> Unit,
) : ComponentContext by componentContext {

    val state: StateFlow<AppSettings> = settings.settings

    fun select(appearance: Appearance) = settings.update { it.copy(appearance = appearance) }
}
