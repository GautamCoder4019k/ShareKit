package io.github.gautamcoder4019k.sharekit.data.models

import kotlinx.serialization.Serializable

@Serializable
enum class DeviceType { Phone, Tablet, Laptop, Desktop }

enum class Trust { Trusted, Own, New }

data class NearbyDevice(
    val id: String,
    val name: String,
    val type: DeviceType,
    val trust: Trust,
)
