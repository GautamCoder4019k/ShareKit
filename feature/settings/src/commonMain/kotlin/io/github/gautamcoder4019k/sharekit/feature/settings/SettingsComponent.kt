package io.github.gautamcoder4019k.sharekit.feature.settings

import com.arkivanov.decompose.ComponentContext
import io.github.gautamcoder4019k.sharekit.data.models.AppSettings
import io.github.gautamcoder4019k.sharekit.data.models.Appearance
import io.github.gautamcoder4019k.sharekit.data.models.TrustedDevice
import io.github.gautamcoder4019k.sharekit.data.settings.SettingsRepository
import io.github.gautamcoder4019k.sharekit.data.trust.TrustRepository
import kotlinx.coroutines.flow.StateFlow

class SettingsComponent(
    componentContext: ComponentContext,
    private val settings: SettingsRepository,
    trust: TrustRepository,
    val onBack: () -> Unit,
    val onOpenTrustedDevices: () -> Unit,
) : ComponentContext by componentContext {

    val state: StateFlow<AppSettings> = settings.settings

    val trustedDevices: StateFlow<List<TrustedDevice>> = trust.devices

    fun setKnockToConnect(enabled: Boolean) = settings.update { it.copy(knockToConnect = enabled) }

    fun setEncryption(enabled: Boolean) = settings.update { it.copy(encryptTransfers = enabled) }

    fun setAppearance(appearance: Appearance) = settings.update { it.copy(appearance = appearance) }
}
