@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.gautamcoder4019k.sharekit.transfer.crypto

import com.ionspin.kotlin.crypto.secretstream.SecretStream
import com.ionspin.kotlin.crypto.secretstream.SecretStreamCorruptedOrTamperedDataException
import com.ionspin.kotlin.crypto.secretstream.crypto_secretstream_xchacha20poly1305_TAG_MESSAGE

class TamperedDataException : Exception("Encrypted data was corrupted or tampered with")

class StreamEncryptor(key: ByteArray) {
    private val stream = SecretStream.xChaCha20Poly1305InitPush(key.asUByteArray())
    val header: ByteArray = stream.header.asByteArray()

    fun encrypt(plain: ByteArray): ByteArray =
        SecretStream.xChaCha20Poly1305Push(
            stream.state,
            plain.asUByteArray(),
            ubyteArrayOf(),
            crypto_secretstream_xchacha20poly1305_TAG_MESSAGE.toUByte(),
        ).asByteArray()
}

class StreamDecryptor(key: ByteArray, header: ByteArray) {
    private val stream = SecretStream.xChaCha20Poly1305InitPull(key.asUByteArray(), header.asUByteArray())

    fun decrypt(cipher: ByteArray): ByteArray =
        try {
            SecretStream.xChaCha20Poly1305Pull(stream.state, cipher.asUByteArray(), ubyteArrayOf()).decryptedData.asByteArray()
        } catch (_: SecretStreamCorruptedOrTamperedDataException) {
            throw TamperedDataException()
        }
}
