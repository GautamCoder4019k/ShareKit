package io.github.gautamcoder4019k.sharekit.transfer.transport

import io.ktor.network.selector.SelectorManager
import io.ktor.network.sockets.Socket
import io.ktor.network.sockets.aSocket
import io.ktor.network.sockets.openReadChannel
import io.ktor.network.sockets.openWriteChannel
import io.ktor.network.sockets.port
import io.ktor.utils.io.readByteArray
import io.ktor.utils.io.readInt
import io.ktor.utils.io.writeFully
import io.ktor.utils.io.writeInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class LanEndpoint(val host: String, val port: Int) : Endpoint

class LanTransport(private val discovery: ServiceDiscovery) : Transport {
    override val name = "lan"

    private val selector by lazy { SelectorManager(Dispatchers.IO) }
    private val connectionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun discover(): Flow<List<DiscoveredPeer>> =
        discovery.browse().map { records -> records.map { DiscoveredPeer(it.advertisement, LanEndpoint(it.host, it.port)) } }

    override suspend fun host(advertisement: Advertisement, onConnection: suspend (Connection) -> Unit): Hosting {
        val server = aSocket(selector).tcp().bind(port = 0)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            while (isActive) {
                val socket = server.accept()
                connectionScope.launch { onConnection(SocketConnection(socket)) }
            }
        }
        val registration = try {
            discovery.register(advertisement, server.port)
        } catch (e: Exception) {
            scope.cancel()
            server.close()
            throw e
        }
        return object : Hosting {
            override suspend fun stop() {
                registration.unregister()
                scope.cancel()
                server.close()
            }
        }
    }

    override suspend fun connect(peer: DiscoveredPeer): Connection {
        val endpoint = peer.endpoint as? LanEndpoint ?: throw IllegalArgumentException("Not a LAN peer")
        val socket = aSocket(selector).tcp().connect(endpoint.host, endpoint.port) { noDelay = true }
        return SocketConnection(socket)
    }
}

private class SocketConnection(private val socket: Socket) : Connection {
    private val input = socket.openReadChannel()
    private val output = socket.openWriteChannel(autoFlush = false)
    private val writeLock = Mutex()

    override suspend fun send(frame: ByteArray) = guard {
        writeLock.withLock {
            output.writeInt(frame.size)
            output.writeFully(frame)
            output.flush()
        }
    }

    override suspend fun receive(): ByteArray = guard {
        val size = input.readInt()
        if (size !in 0..MAX_FRAME_SIZE) throw ConnectionClosedException("Frame of $size bytes rejected")
        input.readByteArray(size)
    }

    override suspend fun close() {
        runCatching { output.flushAndClose() }
        socket.close()
    }

    private inline fun <T> guard(block: () -> T): T =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ConnectionClosedException) {
            throw e
        } catch (e: Exception) {
            throw ConnectionClosedException(e.message ?: "Connection lost", e)
        }
}
