package io.github.gautamcoder4019k.sharekit.transfer.transport

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.channels.ClosedSendChannelException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class InMemoryNetwork(private val scope: CoroutineScope) {
    private data class Host(val advertisement: Advertisement, val onConnection: suspend (Connection) -> Unit)
    private data class InMemoryEndpoint(val deviceId: String) : Endpoint

    private val hosts = MutableStateFlow<Map<String, Host>>(emptyMap())

    fun transport(): Transport = object : Transport {
        override val name = "memory"

        override fun discover(): Flow<List<DiscoveredPeer>> =
            hosts.map { all -> all.values.map { DiscoveredPeer(it.advertisement, InMemoryEndpoint(it.advertisement.deviceId)) } }

        override suspend fun host(advertisement: Advertisement, onConnection: suspend (Connection) -> Unit): Hosting {
            hosts.update { it + (advertisement.deviceId to Host(advertisement, onConnection)) }
            return object : Hosting {
                override suspend fun stop() = hosts.update { it - advertisement.deviceId }
            }
        }

        override suspend fun connect(peer: DiscoveredPeer): Connection {
            val id = (peer.endpoint as InMemoryEndpoint).deviceId
            val host = hosts.value[id] ?: throw ConnectionClosedException("Peer $id is not hosting")
            val toHost = Channel<ByteArray>(Channel.UNLIMITED)
            val toClient = Channel<ByteArray>(Channel.UNLIMITED)
            scope.launch { host.onConnection(ChannelConnection(incoming = toHost, outgoing = toClient)) }
            return ChannelConnection(incoming = toClient, outgoing = toHost)
        }
    }

    private class ChannelConnection(
        private val incoming: Channel<ByteArray>,
        private val outgoing: Channel<ByteArray>,
    ) : Connection {
        override suspend fun send(frame: ByteArray) {
            try {
                outgoing.send(frame)
            } catch (e: ClosedSendChannelException) {
                throw ConnectionClosedException(cause = e)
            }
        }

        override suspend fun receive(): ByteArray =
            try {
                incoming.receive()
            } catch (e: ClosedReceiveChannelException) {
                throw ConnectionClosedException(cause = e)
            }

        override suspend fun close() {
            outgoing.close()
            incoming.cancel()
        }
    }
}
