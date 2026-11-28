package io.github.gautamcoder4019k.sharekit.data.models

enum class Appearance { System, Light, Dark }

enum class Visibility { Contacts, Everyone, Hidden }

data class AppSettings(
    val deviceName: String = "My device",
    val appearance: Appearance = Appearance.System,
    val visibility: Visibility = Visibility.Contacts,
    val knockToConnect: Boolean = true,
    val encryptTransfers: Boolean = true,
    val onboarded: Boolean = false,
)
