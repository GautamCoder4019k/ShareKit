package io.github.gautamcoder4019k.sharekit.transfer.engine

import io.github.gautamcoder4019k.sharekit.transfer.crypto.IdentityKeyPair
import io.github.gautamcoder4019k.sharekit.transfer.crypto.Role
import io.github.gautamcoder4019k.sharekit.transfer.crypto.StreamHasher
import io.github.gautamcoder4019k.sharekit.transfer.protocol.CHUNK_SIZE
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeclineReason
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeviceInfo
import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import io.github.gautamcoder4019k.sharekit.transfer.protocol.Message
import io.github.gautamcoder4019k.sharekit.transfer.protocol.ProtocolException
import io.github.gautamcoder4019k.sharekit.transfer.transport.Advertisement
import io.github.gautamcoder4019k.sharekit.transfer.transport.Connection
import io.github.gautamcoder4019k.sharekit.transfer.transport.DiscoveredPeer
import io.github.gautamcoder4019k.sharekit.transfer.transport.Hosting
import io.github.gautamcoder4019k.sharekit.transfer.transport.Transport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.Buffer
import kotlinx.io.RawSource
import kotlinx.io.readByteArray
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

private class RemoteCancelledException : Exception("Cancelled by the other device")

private class IdentityChangedException(name: String) : Exception("$name has a new identity since you last connected. If they reinstalled ShareKit, remove them in Settings → Trusted devices and send again.")

class TransferEngine(
    private val identity: IdentityKeyPair,
    device: DeviceInfo,
    private val transport: Transport,
    private val scope: CoroutineScope,
    private val trustStore: TrustStore = NoTrustStore,
    private val acceptsFrom: (PeerTrust) -> Boolean = { true },
    private val responseTimeout: Duration = 2.minutes,
) {
    private val hostingLock = Mutex()
    private var hosting: Hosting? = null
    private var hostingStore: IncomingFileStore? = null

    var device: DeviceInfo = device
        private set

    val incoming: SharedFlow<IncomingRequest>
        field = MutableSharedFlow<IncomingRequest>(extraBufferCapacity = 8)

    fun nearby(): Flow<List<DiscoveredPeer>> = transport.discover().map { peers -> peers.filter { it.advertisement.deviceId != device.deviceId } }

    suspend fun startReceiving(store: IncomingFileStore) = hostingLock.withLock {
        if (hosting == null) host(store)
    }

    suspend fun stopReceiving() = hostingLock.withLock {
        hosting?.stop()
        hosting = null
        hostingStore = null
    }

    /** Changes the name other devices see, re-announcing it if this device is receiving. */
    suspend fun rename(name: String) = hostingLock.withLock {
        if (name == device.name) return@withLock
        device = device.copy(name = name)
        val store = hostingStore ?: return@withLock
        hosting?.stop()
        hosting = null
        host(store)
    }

    private suspend fun host(store: IncomingFileStore) {
        hosting = transport.host(Advertisement(device.deviceId, device.name, device.type)) { connection ->
            receive(connection, store)
        }
        hostingStore = store
    }

    fun send(peer: DiscoveredPeer, files: List<OutgoingFile>): Transfer {
        val transferId = newTransferId()
        val entries = files.mapIndexed { index, file -> FileEntry(index, file.name, file.size, file.mimeType) }
        val state = MutableStateFlow(TransferProgress(transferId, TransferDirection.Outgoing, TransferStatus.Connecting, files = entries))
        val job = scope.launch {
            var connection: Connection? = null
            var channel: SecureChannel? = null
            try {
                connection = transport.connect(peer)
                val secure = handshake(connection, Role.Initiator, identity, device)
                channel = secure
                val trust = trustStore.trustOf(secure.peer.deviceId, secure.peerIdentityKey)
                state.update { it.copy(peer = secure.peer, shortCode = secure.shortCode, peerTrust = trust) }
                if (trust == PeerTrust.KeyChanged) throw IdentityChangedException(secure.peer.name)
                state.update { it.copy(status = TransferStatus.AwaitingResponse) }
                secure.send(Message.Offer(transferId, entries))
                when (val reply = secure.receive()) {
                    is Message.Accept -> trustStore.remember(secure.peer, secure.peerIdentityKey)

                    is Message.Decline -> {
                        state.update { it.copy(status = TransferStatus.Declined(reply.reason)) }
                        return@launch
                    }

                    else -> throw ProtocolException("Unexpected reply to offer")
                }
                state.update { it.copy(status = TransferStatus.Transferring) }
                entries.zip(files).forEach { (entry, file) ->
                    sendFile(secure, entry, file) { sent -> state.update { it.copy(bytesDone = it.bytesDone + sent) } }
                }
                secure.send(Message.Done)
                state.update { it.copy(status = TransferStatus.Completed) }
            } catch (e: CancellationException) {
                state.update { it.copy(status = TransferStatus.Cancelled) }
                withContext(NonCancellable) { runCatching { channel?.send(Message.Cancel()) } }
                throw e
            } catch (e: RemoteCancelledException) {
                state.update { it.copy(status = TransferStatus.Cancelled) }
            } catch (e: Exception) {
                state.update { it.copy(status = TransferStatus.Failed(e.message ?: "Transfer failed")) }
            } finally {
                withContext(NonCancellable) { runCatching { connection?.close() } }
            }
        }
        return Transfer(state, job)
    }

    private suspend fun sendFile(channel: SecureChannel, entry: FileEntry, file: OutgoingFile, onSent: (Long) -> Unit) {
        val hasher = StreamHasher()
        var offset = 0L
        val source = withContext(Dispatchers.IO) { file.open() }
        try {
            val buffer = Buffer()
            while (true) {
                val chunk = withContext(Dispatchers.IO) { readChunk(source, buffer) } ?: break
                hasher.update(chunk)
                channel.send(Message.Chunk(entry.id, offset, chunk))
                offset += chunk.size
                onSent(chunk.size.toLong())
            }
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { source.close() }
        }
        if (offset != entry.size) throw ProtocolException("${entry.name} changed while it was being sent")
        channel.send(Message.FileEnd(entry.id, hasher.digest()))
        when (val ack = channel.receive()) {
            is Message.FileAck -> if (ack.fileId != entry.id || !ack.ok) throw ProtocolException("${entry.name} arrived damaged")
            is Message.Cancel -> throw RemoteCancelledException()
            else -> throw ProtocolException("Unexpected reply to ${entry.name}")
        }
    }

    private suspend fun receive(connection: Connection, store: IncomingFileStore) {
        val state = MutableStateFlow(TransferProgress("", TransferDirection.Incoming, TransferStatus.Connecting))
        val job = scope.launch {
            val openFiles = mutableMapOf<Int, IncomingFile>()
            var channel: SecureChannel? = null
            try {
                val secure = handshake(connection, Role.Responder, identity, device)
                channel = secure
                val offer = secure.receive() as? Message.Offer ?: throw ProtocolException("Expected an offer")
                val trust = trustStore.trustOf(secure.peer.deviceId, secure.peerIdentityKey)
                if (!acceptsFrom(trust)) {
                    secure.send(Message.Decline(offer.transferId, DeclineReason.NotAllowed))
                    return@launch
                }
                state.value = TransferProgress(
                    transferId = offer.transferId,
                    direction = TransferDirection.Incoming,
                    status = TransferStatus.AwaitingResponse,
                    peer = secure.peer,
                    shortCode = secure.shortCode,
                    peerTrust = trust,
                    files = offer.files,
                )
                val decision = CompletableDeferred<Boolean>()
                incoming.emit(IncomingRequest(offer.transferId, secure.peer, secure.shortCode, trust, offer.files, Transfer(state, coroutineContext[kotlinx.coroutines.Job]!!), decision))
                val accepted = withTimeoutOrNull(responseTimeout) { decision.await() } ?: false
                if (!accepted) {
                    secure.send(Message.Decline(offer.transferId, DeclineReason.UserDeclined))
                    state.update { it.copy(status = TransferStatus.Declined(DeclineReason.UserDeclined)) }
                    return@launch
                }
                trustStore.remember(secure.peer, secure.peerIdentityKey)
                secure.send(Message.Accept(offer.transferId))
                state.update { it.copy(status = TransferStatus.Transferring) }
                receiveFiles(secure, offer, store, openFiles, state)
                state.update { it.copy(status = TransferStatus.Completed) }
            } catch (e: CancellationException) {
                state.update { it.copy(status = TransferStatus.Cancelled) }
                withContext(NonCancellable) { runCatching { channel?.send(Message.Cancel()) } }
                throw e
            } catch (e: RemoteCancelledException) {
                state.update { it.copy(status = TransferStatus.Cancelled) }
            } catch (e: Exception) {
                state.update { it.copy(status = TransferStatus.Failed(e.message ?: "Transfer failed")) }
            } finally {
                withContext(NonCancellable + Dispatchers.IO) {
                    openFiles.values.forEach { file ->
                        runCatching { file.sink.close() }
                        runCatching { file.discard() }
                    }
                    runCatching { connection.close() }
                }
            }
        }
        job.join()
    }

    private suspend fun receiveFiles(
        channel: SecureChannel,
        offer: Message.Offer,
        store: IncomingFileStore,
        openFiles: MutableMap<Int, IncomingFile>,
        state: MutableStateFlow<TransferProgress>,
    ) {
        val hashers = mutableMapOf<Int, StreamHasher>()
        val received = mutableMapOf<Int, Long>()
        suspend fun fileFor(entry: FileEntry): IncomingFile = openFiles[entry.id] ?: withContext(Dispatchers.IO) { store.create(offer.transferId, entry) }.also { openFiles[entry.id] = it }

        while (true) {
            when (val message = channel.receive()) {
                is Message.Chunk -> {
                    val entry = offer.files.firstOrNull { it.id == message.fileId } ?: throw ProtocolException("Unknown file")
                    val expected = received[entry.id] ?: 0L
                    if (message.offset != expected || expected + message.data.size > entry.size) {
                        throw ProtocolException("Unexpected data for ${entry.name}")
                    }
                    val file = fileFor(entry)
                    withContext(Dispatchers.IO) {
                        val buffer = Buffer().apply { write(message.data) }
                        file.sink.write(buffer, buffer.size)
                    }
                    hashers.getOrPut(entry.id) { StreamHasher() }.update(message.data)
                    received[entry.id] = expected + message.data.size
                    state.update { it.copy(bytesDone = it.bytesDone + message.data.size) }
                }

                is Message.FileEnd -> {
                    val entry = offer.files.firstOrNull { it.id == message.fileId } ?: throw ProtocolException("Unknown file")
                    val file = fileFor(entry)
                    val digest = (hashers.remove(entry.id) ?: StreamHasher()).digest()
                    val ok = (received[entry.id] ?: 0L) == entry.size && digest.contentEquals(message.hash)
                    val location = withContext(Dispatchers.IO) {
                        file.sink.flush()
                        file.sink.close()
                        if (ok) file.commit() else null.also { file.discard() }
                    }
                    openFiles.remove(entry.id)
                    channel.send(Message.FileAck(entry.id, ok))
                    if (location == null) throw ProtocolException("${entry.name} arrived damaged")
                    state.update { it.copy(savedTo = it.savedTo + (entry.id to location)) }
                }

                is Message.Done -> return

                is Message.Cancel -> throw RemoteCancelledException()

                else -> throw ProtocolException("Unexpected message during transfer")
            }
        }
    }

    private fun readChunk(source: RawSource, buffer: Buffer): ByteArray? {
        while (buffer.size < CHUNK_SIZE) {
            if (source.readAtMostTo(buffer, CHUNK_SIZE - buffer.size) == -1L) break
        }
        return if (buffer.size == 0L) null else buffer.readByteArray()
    }

    private fun newTransferId(): String = Random.nextBytes(8).joinToString("") { byte -> (byte.toInt() and 0xFF).toString(16).padStart(2, '0') }
}
