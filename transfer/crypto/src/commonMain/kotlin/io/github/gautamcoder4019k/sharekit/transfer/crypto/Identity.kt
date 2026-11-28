@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.gautamcoder4019k.sharekit.transfer.crypto

import com.ionspin.kotlin.crypto.signature.InvalidSignatureException
import com.ionspin.kotlin.crypto.signature.Signature

class IdentityKeyPair(val publicKey: ByteArray, private val secretKey: ByteArray) {

    fun sign(data: ByteArray): ByteArray =
        Signature.detached(data.asUByteArray(), secretKey.asUByteArray()).asByteArray()

    fun exportSecretKey(): ByteArray = secretKey.copyOf()

    companion object {
        fun generate(): IdentityKeyPair {
            val pair = Signature.keypair()
            return IdentityKeyPair(pair.publicKey.asByteArray(), pair.secretKey.asByteArray())
        }

        fun restore(publicKey: ByteArray, secretKey: ByteArray) = IdentityKeyPair(publicKey, secretKey)
    }
}

fun verifySignature(publicKey: ByteArray, data: ByteArray, signature: ByteArray): Boolean =
    try {
        Signature.verifyDetached(signature.asUByteArray(), data.asUByteArray(), publicKey.asUByteArray())
        true
    } catch (_: InvalidSignatureException) {
        false
    }
