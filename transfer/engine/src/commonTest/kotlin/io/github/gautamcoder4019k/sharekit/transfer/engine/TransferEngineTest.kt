package io.github.gautamcoder4019k.sharekit.transfer.engine

import io.github.gautamcoder4019k.sharekit.transfer.crypto.IdentityKeyPair
import io.github.gautamcoder4019k.sharekit.transfer.crypto.Sodium
import io.github.gautamcoder4019k.sharekit.transfer.protocol.CHUNK_SIZE
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeclineReason
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeviceInfo
import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import io.github.gautamcoder4019k.sharekit.transfer.transport.InMemoryNetwork
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.RawSink
import kotlinx.io.RawSource
import kotlinx.io.readByteArray
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TransferEngineTest {

    private class MemoryFile(override val name: String, private val bytes: ByteArray) : OutgoingFile {
        override val size = bytes.size.toLong()
        override val mimeType: String? = null
        override fun open(): RawSource = Buffer().apply { write(bytes) }
    }

    private class MemoryStore : IncomingFileStore {
        val saved = mutableMapOf<String, ByteArray>()
        val discarded = mutableListOf<String>()

        override fun create(transferId: String, entry: FileEntry): IncomingFile = object : IncomingFile {
            private val buffer = Buffer()
            override val sink: RawSink = buffer
            override fun commit(): String = entry.name.also { saved[it] = buffer.readByteArray() }
            override fun discard() {
                discarded += entry.name
            }
        }
    }

    private fun engine(scope: CoroutineScope, network: InMemoryNetwork, id: String) = TransferEngine(
        identity = IdentityKeyPair.generate(),
        device = DeviceInfo(id, "Device $id", "phone"),
        transport = network.transport(),
        scope = scope,
    )

    @Test
    fun acceptedTransferDeliversEveryFileIntact() = runTest {
        Sodium.init()
        val network = InMemoryNetwork(backgroundScope)
        val receiver = engine(backgroundScope, network, "receiver")
        val sender = engine(backgroundScope, network, "sender")
        val store = MemoryStore()
        receiver.startReceiving(store)
        backgroundScope.launch { receiver.incoming.collect { it.accept() } }

        val big = Random.nextBytes(CHUNK_SIZE * 2 + 123)
        val small = "hello".encodeToByteArray()
        val peer = sender.nearby().first { it.isNotEmpty() }.single()
        val transfer = sender.send(peer, listOf(MemoryFile("big.bin", big), MemoryFile("small.txt", small), MemoryFile("empty", ByteArray(0))))

        val done = transfer.progress.first { it.status.isFinished }
        assertEquals(TransferStatus.Completed, done.status)
        assertEquals(done.bytesTotal, done.bytesDone)
        assertContentEquals(big, store.saved["big.bin"])
        assertContentEquals(small, store.saved["small.txt"])
        assertContentEquals(ByteArray(0), store.saved["empty"])
        assertEquals("Device receiver", done.peer?.name)
        assertEquals(6, done.shortCode?.length)
    }

    @Test
    fun bothSidesSeeTheSameVerificationCode() = runTest {
        Sodium.init()
        val network = InMemoryNetwork(backgroundScope)
        val receiver = engine(backgroundScope, network, "receiver")
        val sender = engine(backgroundScope, network, "sender")
        receiver.startReceiving(MemoryStore())
        val request = backgroundScope.launch {
            receiver.incoming.first().let { req ->
                req.accept()
                codes += req.shortCode
            }
        }

        val transfer = sender.send(sender.nearby().first { it.isNotEmpty() }.single(), listOf(MemoryFile("a", byteArrayOf(1))))
        val done = transfer.progress.first { it.status.isFinished }
        request.join()
        assertEquals(codes.single(), done.shortCode)
    }

    private val codes = mutableListOf<String>()

    @Test
    fun declinedOfferStoresNothing() = runTest {
        Sodium.init()
        val network = InMemoryNetwork(backgroundScope)
        val receiver = engine(backgroundScope, network, "receiver")
        val sender = engine(backgroundScope, network, "sender")
        val store = MemoryStore()
        receiver.startReceiving(store)
        backgroundScope.launch { receiver.incoming.collect { it.decline() } }

        val transfer = sender.send(sender.nearby().first { it.isNotEmpty() }.single(), listOf(MemoryFile("a.txt", byteArrayOf(1, 2, 3))))

        assertEquals(TransferStatus.Declined(DeclineReason.UserDeclined), transfer.progress.first { it.status.isFinished }.status)
        assertTrue(store.saved.isEmpty())
    }

    @Test
    fun senderCancellingMidwayDiscardsPartialFiles() = runTest {
        Sodium.init()
        val network = InMemoryNetwork(backgroundScope)
        val receiver = engine(backgroundScope, network, "receiver")
        val sender = engine(backgroundScope, network, "sender")
        val store = MemoryStore()
        receiver.startReceiving(store)
        var incomingTransfer: Transfer? = null
        backgroundScope.launch {
            receiver.incoming.collect {
                incomingTransfer = it.transfer
                it.accept()
            }
        }

        val transfer = sender.send(sender.nearby().first { it.isNotEmpty() }.single(), listOf(MemoryFile("huge.bin", Random.nextBytes(CHUNK_SIZE * 8))))
        transfer.progress.filter { it.bytesDone > 0 }.first()
        transfer.cancel()

        assertEquals(TransferStatus.Cancelled, transfer.progress.first { it.status.isFinished }.status)
        val receiverDone = incomingTransfer!!.progress.first { it.status.isFinished }
        assertTrue(receiverDone.status == TransferStatus.Cancelled || receiverDone.status is TransferStatus.Failed)
        assertTrue(store.saved.isEmpty())
        assertEquals(listOf("huge.bin"), store.discarded)
    }

    @Test
    fun renamingWhileReceivingUpdatesWhatOthersSee() = runTest {
        Sodium.init()
        val network = InMemoryNetwork(backgroundScope)
        val receiver = engine(backgroundScope, network, "receiver")
        val sender = engine(backgroundScope, network, "sender")
        receiver.startReceiving(MemoryStore())
        assertEquals("Device receiver", sender.nearby().first { it.isNotEmpty() }.single().advertisement.name)

        receiver.rename("Poco")

        assertEquals("Poco", sender.nearby().first { peers -> peers.singleOrNull()?.advertisement?.name == "Poco" }.single().advertisement.name)
    }
}
