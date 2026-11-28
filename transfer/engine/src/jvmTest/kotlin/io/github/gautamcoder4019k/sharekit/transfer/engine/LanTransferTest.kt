package io.github.gautamcoder4019k.sharekit.transfer.engine

import io.github.gautamcoder4019k.sharekit.transfer.crypto.IdentityKeyPair
import io.github.gautamcoder4019k.sharekit.transfer.crypto.Sodium
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeviceInfo
import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import io.github.gautamcoder4019k.sharekit.transfer.transport.Advertisement
import io.github.gautamcoder4019k.sharekit.transfer.transport.LanTransport
import io.github.gautamcoder4019k.sharekit.transfer.transport.Registration
import io.github.gautamcoder4019k.sharekit.transfer.transport.ServiceDiscovery
import io.github.gautamcoder4019k.sharekit.transfer.transport.ServiceRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.io.Buffer
import kotlinx.io.RawSink
import kotlinx.io.RawSource
import kotlinx.io.readByteArray
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class LanTransferTest {

    private class SharedRegistry : ServiceDiscovery {
        val records = MutableStateFlow<List<ServiceRecord>>(emptyList())
        override fun browse() = records
        override suspend fun register(advertisement: Advertisement, port: Int): Registration {
            val record = ServiceRecord(advertisement, "127.0.0.1", port)
            records.update { it + record }
            return Registration { records.update { it - record } }
        }
    }

    @Test
    fun transferRunsOverRealTcpSockets() = runBlocking {
        Sodium.init()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val registry = SharedRegistry()
        val receiver = TransferEngine(IdentityKeyPair.generate(), DeviceInfo("r", "Receiver", "laptop"), LanTransport(registry), scope)
        val sender = TransferEngine(IdentityKeyPair.generate(), DeviceInfo("s", "Sender", "phone"), LanTransport(registry), scope)
        val saved = mutableMapOf<String, ByteArray>()
        receiver.startReceiving { _, entry: FileEntry ->
            object : IncomingFile {
                private val buffer = Buffer()
                override val sink: RawSink = buffer
                override fun commit() = entry.name.also { saved[it] = buffer.readByteArray() }
                override fun discard() = Unit
            }
        }
        scope.launch { receiver.incoming.collect { it.accept() } }

        val data = Random.nextBytes(3 * 1024 * 1024 + 7)
        val file = object : OutgoingFile {
            override val name = "video.mp4"
            override val size = data.size.toLong()
            override val mimeType = "video/mp4"
            override fun open(): RawSource = Buffer().apply { write(data) }
        }
        val peer = sender.nearby().first { it.isNotEmpty() }.single()
        val done = withTimeout(30_000) { sender.send(peer, listOf(file)).progress.first { it.status.isFinished } }

        assertEquals(TransferStatus.Completed, done.status)
        assertContentEquals(data, saved["video.mp4"])
        receiver.stopReceiving()
        scope.cancel()
    }
}
