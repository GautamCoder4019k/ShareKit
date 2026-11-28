@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package io.github.gautamcoder4019k.sharekit.transfer.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.cbor.ByteString

const val PROTOCOL_VERSION = 1
const val CHUNK_SIZE = 256 * 1024

@Serializable
data class DeviceInfo(
    val deviceId: String,
    val name: String,
    val type: String,
)

@Serializable
data class FileEntry(
    val id: Int,
    val name: String,
    val size: Long,
    val mimeType: String? = null,
)

@Serializable
enum class DeclineReason { UserDeclined, Busy, NotAllowed, Unsupported }

@Serializable
sealed interface Message {

    @Serializable
    @SerialName("hello")
    class Hello(
        val version: Int,
        val device: DeviceInfo,
        @ByteString val identityKey: ByteArray,
        @ByteString val ephemeralKey: ByteArray,
    ) : Message

    @Serializable
    @SerialName("stream")
    class StreamHeader(@ByteString val header: ByteArray) : Message

    @Serializable
    @SerialName("auth")
    class Auth(@ByteString val signature: ByteArray) : Message

    @Serializable
    @SerialName("offer")
    data class Offer(val transferId: String, val files: List<FileEntry>) : Message

    @Serializable
    @SerialName("accept")
    data class Accept(val transferId: String) : Message

    @Serializable
    @SerialName("decline")
    data class Decline(val transferId: String, val reason: DeclineReason) : Message

    @Serializable
    @SerialName("chunk")
    class Chunk(val fileId: Int, val offset: Long, @ByteString val data: ByteArray) : Message

    @Serializable
    @SerialName("file_end")
    class FileEnd(val fileId: Int, @ByteString val hash: ByteArray) : Message

    @Serializable
    @SerialName("file_ack")
    data class FileAck(val fileId: Int, val ok: Boolean) : Message

    @Serializable
    @SerialName("cancel")
    data class Cancel(val reason: String? = null) : Message

    @Serializable
    @SerialName("done")
    data object Done : Message
}
