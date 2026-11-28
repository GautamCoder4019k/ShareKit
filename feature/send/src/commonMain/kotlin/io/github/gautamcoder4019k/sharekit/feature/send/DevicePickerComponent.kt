package io.github.gautamcoder4019k.sharekit.feature.send

import com.arkivanov.decompose.ComponentContext
import io.github.gautamcoder4019k.sharekit.core.decompose.componentScope
import io.github.gautamcoder4019k.sharekit.core.flow.safeCatch
import io.github.gautamcoder4019k.sharekit.data.models.NearbyDevice
import io.github.gautamcoder4019k.sharekit.data.nearby.NearbyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class DevicePickerComponent(
    componentContext: ComponentContext,
    nearby: NearbyRepository,
    val itemCount: Int,
    val onDismiss: () -> Unit,
) : ComponentContext by componentContext {

    private val scope = componentScope()

    val devices: StateFlow<List<NearbyDevice>> = nearby.discover()
        .safeCatch()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun pick(device: NearbyDevice) = onDismiss()
}
