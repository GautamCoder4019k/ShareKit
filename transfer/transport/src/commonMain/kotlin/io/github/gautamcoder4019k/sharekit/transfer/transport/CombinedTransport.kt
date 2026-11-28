package io.github.gautamcoder4019k.sharekit.transfer.transport

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/**
 * Runs several transports side by side. Peers reachable over more than one transport are listed once
 * and reached through the earliest transport in [transports] that can connect.
 */
class CombinedTransport(
    private val transports: List<Transport>,
    private val onFailure: (Transport, Throwable) -> Unit = { _, _ -> },
) : Transport {
    private data class Route(val transport: Transport, val endpoint: Endpoint)

    private data class CombinedEndpoint(val routes: List<Route>) : Endpoint

    override val name = transports.joinToString("+") { it.name }

    override fun discover(): Flow<List<DiscoveredPeer>> {
        if (transports.isEmpty()) return flowOf(emptyList())
        val perTransport = transports.map { transport ->
            transport.discover()
                .map { peers -> peers.map { it to transport } }
                .onStart { emit(emptyList()) }
                .catch { error ->
                    onFailure(transport, error)
                    emit(emptyList())
                }
        }
        return combine(perTransport) { lists ->
            lists.flatMap { it }
                .groupBy { (peer, _) -> peer.advertisement.deviceId }
                .values
                .map { found ->
                    val ordered = found.sortedBy { (_, transport) -> transports.indexOf(transport) }
                    DiscoveredPeer(ordered.first().first.advertisement, CombinedEndpoint(ordered.map { (peer, transport) -> Route(transport, peer.endpoint) }))
                }
        }
    }

    override suspend fun host(advertisement: Advertisement, onConnection: suspend (Connection) -> Unit): Hosting {
        val failures = mutableListOf<Exception>()
        val hostings = transports.mapNotNull { transport ->
            try {
                transport.host(advertisement, onConnection)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onFailure(transport, e)
                failures += e
                null
            }
        }
        if (hostings.isEmpty() && failures.isNotEmpty()) throw failures.first()
        return object : Hosting {
            override suspend fun stop() = hostings.forEach { runCatching { it.stop() } }
        }
    }

    override suspend fun connect(peer: DiscoveredPeer): Connection {
        val routes = (peer.endpoint as? CombinedEndpoint)?.routes ?: throw IllegalArgumentException("Peer was not found by this transport")
        var lastFailure: Exception? = null
        for (route in routes) {
            try {
                return route.transport.connect(DiscoveredPeer(peer.advertisement, route.endpoint))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onFailure(route.transport, e)
                lastFailure = e
            }
        }
        throw lastFailure ?: ConnectionClosedException("No way to reach ${peer.advertisement.name}")
    }
}
