@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.gautamcoder4019k.sharekit.transfer.crypto

import com.ionspin.kotlin.crypto.keyexchange.KeyExchange

enum class Role { Initiator, Responder }

class SessionKeys(val receiveKey: ByteArray, val sendKey: ByteArray)

class EphemeralKeyPair private constructor(val publicKey: ByteArray, private val secretKey: ByteArray) {

    fun sessionKeys(role: Role, peerPublicKey: ByteArray): SessionKeys {
        val keys = when (role) {
            Role.Initiator -> KeyExchange.clientSessionKeys(publicKey.asUByteArray(), secretKey.asUByteArray(), peerPublicKey.asUByteArray())
            Role.Responder -> KeyExchange.serverSessionKeys(publicKey.asUByteArray(), secretKey.asUByteArray(), peerPublicKey.asUByteArray())
        }
        return SessionKeys(keys.receiveKey.asByteArray(), keys.sendKey.asByteArray())
    }

    companion object {
        fun generate(): EphemeralKeyPair {
            val pair = KeyExchange.keypair()
            return EphemeralKeyPair(pair.publicKey.asByteArray(), pair.secretKey.asByteArray())
        }
    }
}
