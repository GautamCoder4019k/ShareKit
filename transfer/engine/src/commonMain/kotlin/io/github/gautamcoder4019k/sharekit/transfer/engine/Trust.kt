package io.github.gautamcoder4019k.sharekit.transfer.engine

import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeviceInfo

enum class PeerTrust {
    /** Never seen before. */
    New,

    /** Proved an identity key that was remembered earlier. */
    Trusted,

    /** Uses a remembered device ID but a different identity key. */
    KeyChanged,
}

interface TrustStore {
    fun trustOf(deviceId: String, identityKey: ByteArray): PeerTrust

    fun remember(peer: DeviceInfo, identityKey: ByteArray)
}

object NoTrustStore : TrustStore {
    override fun trustOf(deviceId: String, identityKey: ByteArray) = PeerTrust.New

    override fun remember(peer: DeviceInfo, identityKey: ByteArray) = Unit
}
