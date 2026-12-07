package io.github.gautamcoder4019k.sharekit.feature.settings

import com.arkivanov.decompose.ComponentContext
import io.github.gautamcoder4019k.sharekit.data.models.AppSettings
import io.github.gautamcoder4019k.sharekit.data.models.Appearance
import io.github.gautamcoder4019k.sharekit.data.models.TrustedDevice
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.data.settings.SettingsRepository
import io.github.gautamcoder4019k.sharekit.data.transfer.TransferRepository
import io.github.gautamcoder4019k.sharekit.data.trust.TrustRepository
import kotlinx.coroutines.flow.StateFlow

const val MAX_NAME_LENGTH = 40

class SettingsComponent(
    componentContext: ComponentContext,
    private val settings: SettingsRepository,
    trust: TrustRepository,
    transfers: TransferRepository,
    val onBack: () -> Unit,
    val onOpenTrustedDevices: () -> Unit,
) : ComponentContext by componentContext {

    val state: StateFlow<AppSettings> = settings.settings

    val trustedDevices: StateFlow<List<TrustedDevice>> = trust.devices

    val savedFolder: String = transfers.receivedFolderLabel

    fun rename(name: String) {
        val trimmed = name.trim().take(MAX_NAME_LENGTH)
        if (trimmed.isNotEmpty()) settings.update { it.copy(deviceName = trimmed) }
    }

    fun toggleVisibility() = settings.update {
        it.copy(visibility = if (it.visibility == Visibility.Everyone) Visibility.Contacts else Visibility.Everyone)
    }

    fun setKnockToConnect(enabled: Boolean) = settings.update { it.copy(knockToConnect = enabled) }

    fun setAppearance(appearance: Appearance) = settings.update { it.copy(appearance = appearance) }
}
