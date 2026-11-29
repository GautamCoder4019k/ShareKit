package io.github.gautamcoder4019k.sharekit.feature.send

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.slot.SlotNavigation
import com.arkivanov.decompose.router.slot.activate
import com.arkivanov.decompose.router.slot.childSlot
import com.arkivanov.decompose.router.slot.dismiss
import com.arkivanov.decompose.value.Value
import com.hoc081098.flowext.select
import io.github.gautamcoder4019k.sharekit.core.decompose.componentScope
import io.github.gautamcoder4019k.sharekit.core.flow.safeCatch
import io.github.gautamcoder4019k.sharekit.data.files.reopenLocation
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.data.settings.SettingsRepository
import io.github.gautamcoder4019k.sharekit.data.transfer.TransferRepository
import io.github.gautamcoder4019k.sharekit.data.transfer.shareName
import io.github.gautamcoder4019k.sharekit.transfer.engine.OutgoingFile
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.mimeType
import io.github.vinceglb.filekit.path
import io.github.vinceglb.filekit.size
import io.github.vinceglb.filekit.source
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.io.RawSource
import kotlinx.serialization.Serializable

enum class FileKind { Photo, Video, Document }

data class SelectedFile(val key: String, val name: String, val size: Long, val kind: FileKind)

data class SendState(val files: List<SelectedFile> = emptyList()) {
    val totalBytes: Long get() = files.sumOf { it.size }
}

data class SendIdentity(val deviceName: String, val visibility: Visibility)

class SendComponent(
    componentContext: ComponentContext,
    private val transfers: TransferRepository,
    settings: SettingsRepository,
    val onChangeVisibility: () -> Unit,
) : ComponentContext by componentContext {

    private val scope = componentScope()
    private val picked = mutableMapOf<String, PickedFile>()

    val state: StateFlow<SendState>
        field = MutableStateFlow(SendState())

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
            transfers = transfers,
            files = state.value.files.mapNotNull { picked[it.key] },
            onDismiss = sheetNavigation::dismiss,
            onSent = {
                clear()
                sheetNavigation.dismiss()
            },
        )
    }

    fun add(files: List<PlatformFile>) {
        scope.launch(Dispatchers.IO) {
            val added = files.mapNotNull { file -> runCatching { PickedFile(file) }.getOrNull() }
            added.forEach { picked[it.key] = it }
            state.update { current ->
                current.copy(files = (current.files + added.map { it.selected }).distinctBy { it.key })
            }
        }
    }

    fun remove(key: String) {
        picked.remove(key)
        state.update { current -> current.copy(files = current.files.filterNot { it.key == key }) }
    }

    fun clear() {
        picked.clear()
        state.value = SendState()
    }

    fun chooseDevice() {
        if (state.value.files.isNotEmpty()) sheetNavigation.activate(SheetConfig.Devices)
    }

    @Serializable
    private sealed interface SheetConfig {
        @Serializable data object Devices : SheetConfig
    }
}

private class PickedFile(private val file: PlatformFile) : OutgoingFile {
    override val name: String = file.shareName()
    override val size: Long = file.size()
    override val mimeType: String? = file.mimeType()?.toString()
    val key: String = file.path

    val selected: SelectedFile = SelectedFile(
        key = key,
        name = name,
        size = size,
        kind = when {
            mimeType?.startsWith("image/") == true -> FileKind.Photo
            mimeType?.startsWith("video/") == true -> FileKind.Video
            else -> FileKind.Document
        },
    )

    override fun open(): RawSource = file.source()

    override suspend fun reopenLocation(): String? = file.reopenLocation()
}
