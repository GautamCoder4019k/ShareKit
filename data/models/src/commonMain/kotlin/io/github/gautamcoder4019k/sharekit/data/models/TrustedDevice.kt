package io.github.gautamcoder4019k.sharekit.data.models

import kotlinx.serialization.Serializable

@Serializable
data class TrustedDevice(
    val deviceId: String,
    val name: String,
    val type: DeviceType,
    val identityKey: String,
    val addedAt: Long,
) {
    val addedOn: String
        get() = addedAt.toLocalDateTime().date.let { "${it.day} ${it.month.shortName()} ${it.year}" }
}
