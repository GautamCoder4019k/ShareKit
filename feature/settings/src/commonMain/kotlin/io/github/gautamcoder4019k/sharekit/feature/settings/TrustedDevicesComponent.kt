package io.github.gautamcoder4019k.sharekit.feature.settings

import com.arkivanov.decompose.ComponentContext
import io.github.gautamcoder4019k.sharekit.data.models.TrustedDevice
import io.github.gautamcoder4019k.sharekit.data.trust.TrustRepository
import kotlinx.coroutines.flow.StateFlow

class TrustedDevicesComponent(
    componentContext: ComponentContext,
    private val trust: TrustRepository,
    val onBack: () -> Unit,
) : ComponentContext by componentContext {

    val devices: StateFlow<List<TrustedDevice>> = trust.devices

    fun forget(device: TrustedDevice) = trust.forget(device.deviceId)
}
