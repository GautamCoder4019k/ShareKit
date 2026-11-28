package io.github.gautamcoder4019k.sharekit.transfer.protocol

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.cbor.Cbor

class ProtocolException(message: String, cause: Throwable? = null) : Exception(message, cause)

@OptIn(ExperimentalSerializationApi::class)
object MessageCodec {
    private val cbor = Cbor { ignoreUnknownKeys = true }

    fun encode(message: Message): ByteArray = cbor.encodeToByteArray(Message.serializer(), message)

    fun decode(bytes: ByteArray): Message =
        try {
            cbor.decodeFromByteArray(Message.serializer(), bytes)
        } catch (e: SerializationException) {
            throw ProtocolException("Malformed message", e)
        } catch (e: IllegalArgumentException) {
            throw ProtocolException("Malformed message", e)
        }
}
