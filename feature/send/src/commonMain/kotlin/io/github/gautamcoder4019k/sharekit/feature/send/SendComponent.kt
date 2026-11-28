package io.github.gautamcoder4019k.sharekit.feature.send

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.slot.SlotNavigation
import com.arkivanov.decompose.router.slot.activate
import com.arkivanov.decompose.router.slot.childSlot
import com.arkivanov.decompose.router.slot.dismiss
import com.arkivanov.decompose.value.Value
import io.github.gautamcoder4019k.sharekit.data.media.MediaRepository
import io.github.gautamcoder4019k.sharekit.data.models.MediaItem
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.data.nearby.NearbyRepository
import io.github.gautamcoder4019k.sharekit.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import com.hoc081098.flowext.select
import io.github.gautamcoder4019k.sharekit.core.flow.safeCatch
import io.github.gautamcoder4019k.sharekit.core.decompose.componentScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable

enum class MediaTab { Photos, Videos, Files }

data class SendState(
    val tab: MediaTab = MediaTab.Photos,
    val photos: List<MediaItem> = emptyList(),
    val videos: List<MediaItem> = emptyList(),
    val files: List<MediaItem> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
) {
    private val all get() = photos + videos + files
    val selection: List<MediaItem> get() = all.filter { it.id in selectedIds }
    val selectedBytes: Long get() = selection.sumOf { it.sizeBytes }
}

data class SendIdentity(val deviceName: String, val visibility: Visibility)

class SendComponent(
    componentContext: ComponentContext,
    media: MediaRepository,
    private val nearby: NearbyRepository,
    private val settings: SettingsRepository,
    val onChangeVisibility: () -> Unit,
) : ComponentContext by componentContext {

    private val scope = componentScope()

    val state: StateFlow<SendState>
        field = MutableStateFlow(SendState(photos = media.photos(), videos = media.videos(), files = media.recentFiles()))

    val identity: StateFlow<SendIdentity> = settings.settings
        .select { SendIdentity(it.deviceName, it.visibility) }
        .safeCatch()
        .stateIn(scope, SharingStarted.Eagerly, settings.settings.value.let { SendIdentity(it.deviceName, it.visibility) })

    private val sheetNavigation = SlotNavigation<SheetConfig>()

    val sheet: Value<ChildSlot<*, DevicePickerComponent>> = childSlot(
        source = sheetNavigation,
        serializer = SheetConfig.serializer(),
        handleBackButton = true,
    ) { _, context ->
        DevicePickerComponent(
            componentContext = context,
            nearby = nearby,
            itemCount = state.value.selectedIds.size,
            onDismiss = sheetNavigation::dismiss,
        )
    }

    fun selectTab(tab: MediaTab) = state.update { it.copy(tab = tab) }

    fun toggle(id: String) = state.update { state ->
        state.copy(selectedIds = if (id in state.selectedIds) state.selectedIds - id else state.selectedIds + id)
    }

    fun chooseDevice() {
        if (state.value.selectedIds.isNotEmpty()) sheetNavigation.activate(SheetConfig.Devices)
    }

    @Serializable
    private sealed interface SheetConfig {
        @Serializable data object Devices : SheetConfig
    }
}
