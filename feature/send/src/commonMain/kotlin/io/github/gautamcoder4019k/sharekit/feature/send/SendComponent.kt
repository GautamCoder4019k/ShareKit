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
import io.github.gautamcoder4019k.sharekit.data.knock.KnockDetector
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.data.settings.SettingsRepository
import io.github.gautamcoder4019k.sharekit.data.transfer.TransferRepository
import io.github.gautamcoder4019k.sharekit.data.transfer.shareName
import io.github.gautamcoder4019k.sharekit.transfer.engine.MAX_TEXT_NOTE_BYTES
import io.github.gautamcoder4019k.sharekit.transfer.engine.OutgoingFile
import io.github.gautamcoder4019k.sharekit.transfer.engine.TextNote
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

enum class FileKind { Photo, Video, Document, Text }

data class SelectedFile(val key: String, val name: String, val size: Long, val kind: FileKind)

data class SendState(val files: List<SelectedFile> = emptyList()) {
    val totalBytes: Long get() = files.sumOf { it.size }
}

data class SendIdentity(val deviceName: String, val visibility: Visibility)

class SendComponent(
    componentContext: ComponentContext,
    private val transfers: TransferRepository,
    private val settings: SettingsRepository,
    private val knock: KnockDetector,
    val onChangeVisibility: () -> Unit,
) : ComponentContext by componentContext {

    private val scope = componentScope()
    private val picked = mutableMapOf<String, Picked>()
    private var notes = 0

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
            showKnockHint = knock.available && settings.settings.value.knockToConnect,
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

    fun addText(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.encodeToByteArray().size > MAX_TEXT_NOTE_BYTES) return
        val note = PickedText(trimmed, "text-${notes++}")
        picked[note.key] = note
        state.update { current -> current.copy(files = current.files + note.selected) }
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

private sealed interface Picked : OutgoingFile {
    val key: String
    val selected: SelectedFile
}

private class PickedText(text: String, override val key: String) :
    Picked,
    OutgoingFile by TextNote(text) {
    override val selected = SelectedFile(key, text.lineSequence().first().take(60), size, FileKind.Text)
}

private class PickedFile(private val file: PlatformFile) : Picked {
    override val name: String = file.shareName()
    override val size: Long = file.size()
    override val mimeType: String? = file.mimeType()?.toString()
    override val key: String = file.path

    override val selected: SelectedFile = SelectedFile(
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
