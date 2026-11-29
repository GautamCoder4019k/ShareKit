package io.github.gautamcoder4019k.sharekit.transfer.engine

import io.github.gautamcoder4019k.sharekit.transfer.crypto.IdentityKeyPair
import io.github.gautamcoder4019k.sharekit.transfer.crypto.Sodium
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeclineReason
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeviceInfo
import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import io.github.gautamcoder4019k.sharekit.transfer.transport.InMemoryNetwork
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.RawSink
import kotlinx.io.RawSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TrustTest {

    private class MapTrustStore : TrustStore {
        val keys = mutableMapOf<String, ByteArray>()

        override fun trustOf(deviceId: String, identityKey: ByteArray): PeerTrust {
            if (keys.values.any { it.contentEquals(identityKey) }) return PeerTrust.Trusted
            return if (deviceId in keys) PeerTrust.KeyChanged else PeerTrust.New
        }

        override fun remember(peer: DeviceInfo, identityKey: ByteArray) {
            keys[peer.deviceId] = identityKey
        }
    }

    private class OneByteFile : OutgoingFile {
        override val name = "a"
        override val size = 1L
        override val mimeType: String? = null
        override fun open(): RawSource = Buffer().apply { writeByte(1) }
    }

    private object DiscardingStore : IncomingFileStore {
        override fun create(transferId: String, entry: FileEntry): IncomingFile = object : IncomingFile {
            override val sink: RawSink = Buffer()
            override fun commit() = entry.name
            override fun discard() = Unit
        }
    }

    private class Side(
        scope: CoroutineScope,
        network: InMemoryNetwork,
        id: String,
        val trust: MapTrustStore = MapTrustStore(),
        identity: IdentityKeyPair = IdentityKeyPair.generate(),
        acceptsFrom: (PeerTrust) -> Boolean = { true },
    ) {
        val engine = TransferEngine(identity, DeviceInfo(id, "Device $id", "phone"), network.transport(), scope, trust, acceptsFrom)
    }

    private suspend fun Side.sendOne(): TransferProgress {
        val peer = engine.nearby().first { it.isNotEmpty() }.single()
        return engine.send(peer, listOf(OneByteFile())).progress.first { it.status.isFinished }
    }

    @Test
    fun acceptingMakesBothSidesRememberEachOther() = runTest {
        Sodium.init()
        val network = InMemoryNetwork(backgroundScope)
        val receiver = Side(backgroundScope, network, "receiver")
        val sender = Side(backgroundScope, network, "sender")
        receiver.engine.startReceiving(DiscardingStore)
        val seen = mutableListOf<PeerTrust>()
        backgroundScope.launch {
            receiver.engine.incoming.collect {
                seen += it.trust
                it.accept()
            }
        }

        assertEquals(PeerTrust.New, sender.sendOne().peerTrust)
        val second = sender.sendOne()
        assertEquals(TransferStatus.Completed, second.status)
        assertEquals(PeerTrust.Trusted, second.peerTrust)

        assertEquals(listOf(PeerTrust.New, PeerTrust.Trusted), seen)
        assertTrue("sender" in receiver.trust.keys)
        assertTrue("receiver" in sender.trust.keys)
    }

    @Test
    fun declinedTransferRemembersNobody() = runTest {
        Sodium.init()
        val network = InMemoryNetwork(backgroundScope)
        val receiver = Side(backgroundScope, network, "receiver")
        val sender = Side(backgroundScope, network, "sender")
        receiver.engine.startReceiving(DiscardingStore)
        backgroundScope.launch { receiver.engine.incoming.collect { it.decline() } }

        sender.sendOne()
        assertTrue(sender.trust.keys.isEmpty())
        assertTrue(receiver.trust.keys.isEmpty())
    }

    @Test
    fun contactsOnlyReceiverDeclinesUnknownSenderWithoutAsking() = runTest {
        Sodium.init()
        val network = InMemoryNetwork(backgroundScope)
        val receiver = Side(backgroundScope, network, "receiver", acceptsFrom = { it == PeerTrust.Trusted })
        val sender = Side(backgroundScope, network, "sender")
        receiver.engine.startReceiving(DiscardingStore)
        var asked = false
        backgroundScope.launch { receiver.engine.incoming.collect { asked = true } }

        assertEquals(TransferStatus.Declined(DeclineReason.NotAllowed), sender.sendOne().status)
        assertTrue(!asked)
    }

    @Test
    fun knownDeviceWithNewKeyIsReportedAsChangedAndDeclinedForContacts() = runTest {
        Sodium.init()
        val network = InMemoryNetwork(backgroundScope)
        val receiver = Side(backgroundScope, network, "receiver", acceptsFrom = { it == PeerTrust.Trusted })
        receiver.trust.keys["sender"] = IdentityKeyPair.generate().publicKey
        val sender = Side(backgroundScope, network, "sender")
        receiver.engine.startReceiving(DiscardingStore)

        assertEquals(PeerTrust.KeyChanged, receiver.trust.trustOf("sender", IdentityKeyPair.generate().publicKey))
        assertEquals(TransferStatus.Declined(DeclineReason.NotAllowed), sender.sendOne().status)
    }

    @Test
    fun trustedSenderGetsThroughContactsOnly() = runTest {
        Sodium.init()
        val network = InMemoryNetwork(backgroundScope)
        val senderIdentity = IdentityKeyPair.generate()
        val receiver = Side(backgroundScope, network, "receiver", acceptsFrom = { it == PeerTrust.Trusted })
        receiver.trust.keys["sender"] = senderIdentity.publicKey
        val sender = Side(backgroundScope, network, "sender", identity = senderIdentity)
        receiver.engine.startReceiving(DiscardingStore)
        backgroundScope.launch { receiver.engine.incoming.collect { it.accept() } }

        assertEquals(TransferStatus.Completed, sender.sendOne().status)
    }

    @Test
    fun receiverSeesChangedKeyWhenOpenToEveryone() = runTest {
        Sodium.init()
        val network = InMemoryNetwork(backgroundScope)
        val receiver = Side(backgroundScope, network, "receiver")
        receiver.trust.keys["sender"] = IdentityKeyPair.generate().publicKey
        val sender = Side(backgroundScope, network, "sender")
        receiver.engine.startReceiving(DiscardingStore)
        val seen = mutableListOf<PeerTrust>()
        backgroundScope.launch {
            receiver.engine.incoming.collect {
                seen += it.trust
                it.decline()
            }
        }

        sender.sendOne()
        assertEquals(listOf(PeerTrust.KeyChanged), seen)
    }

    @Test
    fun senderStopsBeforeOfferingWhenReceiverKeyChanged() = runTest {
        Sodium.init()
        val network = InMemoryNetwork(backgroundScope)
        val receiver = Side(backgroundScope, network, "receiver")
        val sender = Side(backgroundScope, network, "sender")
        sender.trust.keys["receiver"] = IdentityKeyPair.generate().publicKey
        receiver.engine.startReceiving(DiscardingStore)
        var asked = false
        backgroundScope.launch { receiver.engine.incoming.collect { asked = true } }

        val done = sender.sendOne()
        assertTrue(done.status is TransferStatus.Failed)
        assertEquals(PeerTrust.KeyChanged, done.peerTrust)
        assertTrue(!asked)
    }
}
