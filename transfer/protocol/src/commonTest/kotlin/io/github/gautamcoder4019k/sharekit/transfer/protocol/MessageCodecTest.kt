package io.github.gautamcoder4019k.sharekit.transfer.protocol

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class MessageCodecTest {

    @Test
    fun offerRoundTrips() {
        val offer = Message.Offer("t1", listOf(FileEntry(0, "a.jpg", 1024, "image/jpeg"), FileEntry(1, "b.pdf", 7)))
        assertEquals(offer, MessageCodec.decode(MessageCodec.encode(offer)))
    }

    @Test
    fun chunkKeepsBytes() {
        val data = ByteArray(1000) { it.toByte() }
        val decoded = MessageCodec.decode(MessageCodec.encode(Message.Chunk(3, 4096, data)))
        assertIs<Message.Chunk>(decoded)
        assertEquals(3, decoded.fileId)
        assertEquals(4096, decoded.offset)
        assertContentEquals(data, decoded.data)
    }

    @Test
    fun doneRoundTrips() {
        assertEquals(Message.Done, MessageCodec.decode(MessageCodec.encode(Message.Done)))
    }

    @Test
    fun garbageIsRejected() {
        assertFailsWith<ProtocolException> { MessageCodec.decode(byteArrayOf(1, 2, 3, 4, 5)) }
    }
}
