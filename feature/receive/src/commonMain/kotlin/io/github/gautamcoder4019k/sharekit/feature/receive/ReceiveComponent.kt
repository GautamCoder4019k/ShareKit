package io.github.gautamcoder4019k.sharekit.feature.receive

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.coroutines.repeatOnLifecycle
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.essenty.lifecycle.doOnPause
import com.arkivanov.essenty.lifecycle.doOnResume
import io.github.gautamcoder4019k.sharekit.core.decompose.componentScope
import io.github.gautamcoder4019k.sharekit.core.flow.safeCatch
import io.github.gautamcoder4019k.sharekit.data.knock.KnockDetector
import io.github.gautamcoder4019k.sharekit.data.models.AppSettings
import io.github.gautamcoder4019k.sharekit.data.models.NetworkInvite
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.data.settings.SettingsRepository
import io.github.gautamcoder4019k.sharekit.data.transfer.TransferRepository
import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingRequest
import io.github.gautamcoder4019k.sharekit.transfer.engine.PeerTrust
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferProgress
import io.github.gautamcoder4019k.sharekit.transfer.engine.TransferStatus
import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/** Keeps the Wi‑Fi Direct group, and its name and password, through short pauses such as a system popup. */
private val STOP_DELAY = 20.seconds

private val KNOCK_FEEDBACK = 2.seconds

data class ReceiveRequest(val peerName: String, val shortCode: String, val trust: PeerTrust, val files: List<FileEntry>)

sealed interface Listening {
    data object Starting : Listening
    data object Ready : Listening
    data class Failed(val message: String) : Listening
}

class ReceiveComponent(
    componentContext: ComponentContext,
    private val settings: SettingsRepository,
    private val transfers: TransferRepository,
    private val knock: KnockDetector,
) : ComponentContext by componentContext {

    private val scope = componentScope()
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pending: IncomingRequest? = null

    val state: StateFlow<AppSettings> = settings.settings

    val savedFolder: String get() = transfers.receivedFolderLabel

    val listening: StateFlow<Listening>
        field = MutableStateFlow<Listening>(Listening.Starting)

    val request: StateFlow<ReceiveRequest?>
        field = MutableStateFlow<ReceiveRequest?>(null)

    val active: StateFlow<TransferProgress?>
        field = MutableStateFlow<TransferProgress?>(null)

    val invite: StateFlow<NetworkInvite?> = transfers.networkInvite.safeCatch().stateIn(scope, SharingStarted.Eagerly, null)

    private var stopping: Job? = null

    val knockAvailable: Boolean get() = knock.available

    val receivedText: StateFlow<String?>
        field = MutableStateFlow<String?>(null)

    /** True for a moment after this phone feels a knock, while the knock preview is on. */
    val knockFelt: StateFlow<Boolean>
        field = MutableStateFlow(false)

    init {
        transfers.incoming()
            .onEach { incoming ->
                pending = incoming
                request.value = ReceiveRequest(incoming.peer.name, incoming.shortCode, incoming.trust, incoming.files)
                scope.launch {
                    incoming.transfer.progress.collect { progress ->
                        if (progress.status != TransferStatus.AwaitingResponse) active.value = progress
                        if (progress.status == TransferStatus.Completed) receivedText.value = transfers.receivedText(progress.transferId)
                        if (progress.status != TransferStatus.AwaitingResponse && pending === incoming) {
                            pending = null
                            request.value = null
                        }
                    }
                }
            }
            .safeCatch()
            .launchIn(scope)

        lifecycle.doOnResume {
            stopping?.cancel()
            listening.value = Listening.Starting
            scope.launch {
                runCatching { transfers.startReceiving() }
                    .onSuccess { listening.value = Listening.Ready }
                    .onFailure { listening.value = Listening.Failed(it.message ?: "Couldn't start receiving") }
            }
        }
        scope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                settings.settings.map { it.knockToConnect }.distinctUntilChanged().collectLatest { enabled ->
                    if (enabled) {
                        knock.knocks().collectLatest {
                            knockFelt.value = true
                            delay(KNOCK_FEEDBACK)
                            knockFelt.value = false
                        }
                    }
                }
            }
        }
        lifecycle.doOnPause {
            stopping = background.launch {
                delay(STOP_DELAY)
                runCatching { transfers.stopReceiving() }
            }
        }
        lifecycle.doOnDestroy {
            stopping?.cancel()
            background.launch { runCatching { transfers.stopReceiving() } }
        }
    }

    fun setVisibility(visibility: Visibility) = settings.update { it.copy(visibility = visibility) }

    fun accept() {
        pending?.accept()
    }

    fun decline() {
        pending?.decline()
        pending = null
        request.value = null
    }

    fun dismissResult() {
        if (active.value?.status?.isFinished == true) {
            active.value = null
            receivedText.value = null
        }
    }
}
