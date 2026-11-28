package io.github.gautamcoder4019k.sharekit.transfer.transport

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CombinedTransportTest {
    private val receiver = Advertisement("r", "Receiver", "phone")

    private class BrokenTransport(override val name: String = "broken") : Transport {
        override fun discover(): Flow<List<DiscoveredPeer>> = flow { throw IllegalStateException("radio off") }

        override suspend fun host(advertisement: Advertisement, onConnection: suspend (Connection) -> Unit): Hosting = throw IllegalStateException("radio off")

        override suspend fun connect(peer: DiscoveredPeer): Connection = throw ConnectionClosedException("radio off")
    }

    private class StaleTransport(private val advertisement: Advertisement) : Transport {
        private object StaleEndpoint : Endpoint

        override val name = "stale"

        override fun discover(): Flow<List<DiscoveredPeer>> = flowOf(listOf(DiscoveredPeer(advertisement, StaleEndpoint)))

        override suspend fun host(advertisement: Advertisement, onConnection: suspend (Connection) -> Unit): Hosting = object : Hosting {
            override suspend fun stop() = Unit
        }

        override suspend fun connect(peer: DiscoveredPeer): Connection = throw ConnectionClosedException("gone")
    }

    @Test
    fun peerFoundTwiceIsListedOnce() = runTest {
        val first = InMemoryNetwork(backgroundScope)
        val second = InMemoryNetwork(backgroundScope)
        first.transport().host(receiver) {}
        second.transport().host(receiver) {}

        val combined = CombinedTransport(listOf(first.transport(), second.transport()))
        val peers = combined.discover().first { it.isNotEmpty() }

        assertEquals(listOf(receiver), peers.map { it.advertisement })
    }

    @Test
    fun brokenTransportDoesNotHideOthers() = runTest {
        val network = InMemoryNetwork(backgroundScope)
        network.transport().host(receiver) {}

        val combined = CombinedTransport(listOf(BrokenTransport(), network.transport()))

        assertEquals(listOf(receiver), combined.discover().first { it.isNotEmpty() }.map { it.advertisement })
    }

    @Test
    fun hostingSurvivesOneTransportFailing() = runTest {
        val network = InMemoryNetwork(backgroundScope)
        val combined = CombinedTransport(listOf(BrokenTransport(), network.transport()))

        combined.host(receiver) {}

        assertEquals(listOf(receiver), network.transport().discover().first().map { it.advertisement })
    }

    @Test
    fun hostingFailsWhenEveryTransportFails() = runTest {
        val combined = CombinedTransport(listOf(BrokenTransport("a"), BrokenTransport("b")))

        assertFailsWith<IllegalStateException> { combined.host(receiver) {} }
    }

    @Test
    fun connectFallsBackWhenPreferredRouteFails() = runTest {
        val network = InMemoryNetwork(backgroundScope)
        val received = CompletableDeferred<ByteArray>()
        network.transport().host(receiver) { connection -> received.complete(connection.receive()) }

        val combined = CombinedTransport(listOf(StaleTransport(receiver), network.transport()))
        val peer = combined.discover().first { peers -> peers.isNotEmpty() }.single()
        combined.connect(peer).send(byteArrayOf(1, 2, 3))

        assertContentEquals(byteArrayOf(1, 2, 3), received.await())
    }
}
