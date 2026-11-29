package io.github.gautamcoder4019k.sharekit.data.models

import kotlinx.serialization.Serializable

@Serializable
enum class Appearance { System, Light, Dark }

@Serializable
enum class Visibility { Contacts, Everyone, Hidden }

@Serializable
data class AppSettings(
    val deviceName: String = "My device",
    val appearance: Appearance = Appearance.System,
    val visibility: Visibility = Visibility.Contacts,
    val knockToConnect: Boolean = true,
    val encryptTransfers: Boolean = true,
    val onboarded: Boolean = false,
)
