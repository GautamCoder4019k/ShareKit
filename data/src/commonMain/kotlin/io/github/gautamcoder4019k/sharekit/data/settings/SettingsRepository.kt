package io.github.gautamcoder4019k.sharekit.data.settings

import io.github.gautamcoder4019k.sharekit.data.models.AppSettings
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import io.github.gautamcoder4019k.sharekit.data.storage.JsonFile
import io.github.gautamcoder4019k.sharekit.data.transfer.TransferPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.minutes

interface SettingsRepository {
    val settings: StateFlow<AppSettings>
    fun update(transform: (AppSettings) -> AppSettings)
}

private val EVERYONE_DURATION = 10.minutes
private val GENERIC_NAMES = setOf("iPhone", "iPad", "My device")

@Single(binds = [SettingsRepository::class])
class StoredSettingsRepository(platform: TransferPlatform) : SettingsRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val file = JsonFile(platform.dataDirectory, "settings.json", AppSettings.serializer())

    override val settings: StateFlow<AppSettings>
        field = MutableStateFlow(
            (file.read() ?: AppSettings(deviceName = platform.defaultDeviceName)).let {
                val name = if (it.deviceName in GENERIC_NAMES) platform.defaultDeviceName else it.deviceName
                it.copy(deviceName = name, visibility = if (it.visibility == Visibility.Everyone) Visibility.Contacts else it.visibility)
            },
        )

    init {
        file.saveChanges(settings, scope)
        scope.launch {
            settings.map { it.visibility }.distinctUntilChanged().collectLatest { visibility ->
                if (visibility == Visibility.Everyone) {
                    delay(EVERYONE_DURATION)
                    settings.update { it.copy(visibility = Visibility.Contacts) }
                }
            }
        }
    }

    override fun update(transform: (AppSettings) -> AppSettings) = settings.update(transform)
}
