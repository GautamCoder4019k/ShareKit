package io.github.gautamcoder4019k.sharekit.feature.send

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import io.github.gautamcoder4019k.sharekit.core.decompose.componentScope
import io.github.gautamcoder4019k.sharekit.core.flow.safeCatch
import io.github.gautamcoder4019k.sharekit.data.models.NearbyDevice
import io.github.gautamcoder4019k.sharekit.data.models.Trust
import io.github.gautamcoder4019k.sharekit.data.transfer.TransferRepository
import io.github.gautamcoder4019k.sharekit.transfer.engine.OutgoingFile
import io.github.gautamcoder4019k.sharekit.transfer.engine.Transfer
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferProgress
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SendSheetState {
    data object Picking : SendSheetState
    data class Sending(val deviceName: String, val progress: TransferProgress?) : SendSheetState
    data class Error(val deviceName: String, val message: String) : SendSheetState
}

class DevicePickerComponent(
    componentContext: ComponentContext,
    private val transfers: TransferRepository,
    val showKnockHint: Boolean,
    private val files: List<OutgoingFile>,
    val onDismiss: () -> Unit,
    private val onSent: () -> Unit,
) : ComponentContext by componentContext {

    private val scope = componentScope()
    private var transfer: Transfer? = null

    val itemCount: Int = files.size

    val devices: StateFlow<List<NearbyDevice>> = transfers.nearby()
        .map { peers -> peers.map { NearbyDevice(it.id, it.name, it.type, if (it.trusted) Trust.Trusted else Trust.New) } }
        .safeCatch()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val state: StateFlow<SendSheetState>
        field = MutableStateFlow<SendSheetState>(SendSheetState.Picking)

    init {
        lifecycle.doOnDestroy {
            transfer?.takeUnless { it.progress.value.status.isFinished }?.cancel()
        }
    }

    fun pick(device: NearbyDevice) {
        if (transfer != null) return
        state.value = SendSheetState.Sending(device.name, null)
        scope.launch {
            runCatching { transfers.send(device.id, files) }
                .onSuccess { started ->
                    transfer = started
                    started.progress.collect { state.value = SendSheetState.Sending(device.name, it) }
                }
                .onFailure { state.value = SendSheetState.Error(device.name, it.message ?: "Couldn't start the transfer") }
        }
    }

    fun cancel() {
        transfer?.cancel()
    }

    fun close() {
        val current = state.value
        if (current is SendSheetState.Sending && current.progress?.status == TransferStatus.Completed) onSent() else onDismiss()
    }
}
