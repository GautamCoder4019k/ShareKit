package io.github.gautamcoder4019k.sharekit.transfer.transport

import kotlinx.coroutines.flow.Flow

const val MAX_FRAME_SIZE = 2 * 1024 * 1024

class ConnectionClosedException(message: String = "Connection closed", cause: Throwable? = null) : Exception(message, cause)

interface Connection {
    suspend fun send(frame: ByteArray)

    suspend fun receive(): ByteArray

    suspend fun close()
}

data class Advertisement(
    val deviceId: String,
    val name: String,
    val type: String,
)

interface Endpoint

data class DiscoveredPeer(
    val advertisement: Advertisement,
    val endpoint: Endpoint,
)

interface Hosting {
    suspend fun stop()
}

interface Transport {
    val name: String

    fun discover(): Flow<List<DiscoveredPeer>>

    suspend fun host(advertisement: Advertisement, onConnection: suspend (Connection) -> Unit): Hosting

    suspend fun connect(peer: DiscoveredPeer): Connection
}
