package io.github.gautamcoder4019k.sharekit.data.settings

import io.github.gautamcoder4019k.sharekit.data.models.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Single

interface SettingsRepository {
    val settings: StateFlow<AppSettings>
    fun update(transform: (AppSettings) -> AppSettings)
}

@Single(binds = [SettingsRepository::class])
class InMemorySettingsRepository : SettingsRepository {
    override val settings: StateFlow<AppSettings>
        field = MutableStateFlow(AppSettings())

    override fun update(transform: (AppSettings) -> AppSettings) = settings.update(transform)
}
