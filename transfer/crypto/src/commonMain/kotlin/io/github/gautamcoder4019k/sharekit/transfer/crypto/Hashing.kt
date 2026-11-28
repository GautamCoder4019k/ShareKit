@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.gautamcoder4019k.sharekit.transfer.crypto

import com.ionspin.kotlin.crypto.generichash.GenericHash

private const val HASH_BYTES = 32

class StreamHasher {
    private val state = GenericHash.genericHashInit(HASH_BYTES, null)

    fun update(data: ByteArray) = GenericHash.genericHashUpdate(state, data.asUByteArray())

    fun digest(): ByteArray = GenericHash.genericHashFinal(state).asByteArray()
}

fun hashOf(vararg parts: ByteArray): ByteArray {
    val hasher = StreamHasher()
    parts.forEach { part ->
        hasher.update(byteArrayOf((part.size ushr 24).toByte(), (part.size ushr 16).toByte(), (part.size ushr 8).toByte(), part.size.toByte()))
        hasher.update(part)
    }
    return hasher.digest()
}

fun shortAuthCode(transcript: ByteArray): String {
    val value = ((transcript[0].toLong() and 0xFF) shl 24) or
        ((transcript[1].toLong() and 0xFF) shl 16) or
        ((transcript[2].toLong() and 0xFF) shl 8) or
        (transcript[3].toLong() and 0xFF)
    return (value % 1_000_000).toString().padStart(6, '0')
}
