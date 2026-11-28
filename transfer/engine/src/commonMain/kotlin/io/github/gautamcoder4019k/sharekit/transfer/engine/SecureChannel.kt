package io.github.gautamcoder4019k.sharekit.transfer.engine

import io.github.gautamcoder4019k.sharekit.transfer.crypto.EphemeralKeyPair
import io.github.gautamcoder4019k.sharekit.transfer.crypto.IdentityKeyPair
import io.github.gautamcoder4019k.sharekit.transfer.crypto.Role
import io.github.gautamcoder4019k.sharekit.transfer.crypto.StreamDecryptor
import io.github.gautamcoder4019k.sharekit.transfer.crypto.StreamEncryptor
import io.github.gautamcoder4019k.sharekit.transfer.crypto.hashOf
import io.github.gautamcoder4019k.sharekit.transfer.crypto.shortAuthCode
import io.github.gautamcoder4019k.sharekit.transfer.crypto.verifySignature
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeviceInfo
import io.github.gautamcoder4019k.sharekit.transfer.protocol.Message
import io.github.gautamcoder4019k.sharekit.transfer.protocol.MessageCodec
import io.github.gautamcoder4019k.sharekit.transfer.protocol.PROTOCOL_VERSION
import io.github.gautamcoder4019k.sharekit.transfer.protocol.ProtocolException
import io.github.gautamcoder4019k.sharekit.transfer.transport.Connection

class SecureChannel internal constructor(
    private val connection: Connection,
    private val encryptor: StreamEncryptor,
    private val decryptor: StreamDecryptor,
    val peer: DeviceInfo,
    val peerIdentityKey: ByteArray,
    val shortCode: String,
) {
    suspend fun send(message: Message) = connection.send(encryptor.encrypt(MessageCodec.encode(message)))

    suspend fun receive(): Message = MessageCodec.decode(decryptor.decrypt(connection.receive()))

    suspend fun close() = connection.close()
}

internal suspend fun handshake(
    connection: Connection,
    role: Role,
    identity: IdentityKeyPair,
    device: DeviceInfo,
): SecureChannel {
    val ephemeral = EphemeralKeyPair.generate()
    val ownHello = MessageCodec.encode(Message.Hello(PROTOCOL_VERSION, device, identity.publicKey, ephemeral.publicKey))

    val peerHelloBytes: ByteArray
    if (role == Role.Initiator) {
        connection.send(ownHello)
        peerHelloBytes = connection.receive()
    } else {
        peerHelloBytes = connection.receive()
        connection.send(ownHello)
    }
    val peerHello = MessageCodec.decode(peerHelloBytes) as? Message.Hello ?: throw ProtocolException("Expected hello")
    if (peerHello.version != PROTOCOL_VERSION) throw ProtocolException("Unsupported protocol version ${peerHello.version}")

    val transcript = when (role) {
        Role.Initiator -> hashOf(ownHello, peerHelloBytes)
        Role.Responder -> hashOf(peerHelloBytes, ownHello)
    }
    val keys = ephemeral.sessionKeys(role, peerHello.ephemeralKey)
    val encryptor = StreamEncryptor(keys.sendKey)
    connection.send(MessageCodec.encode(Message.StreamHeader(encryptor.header)))
    val peerHeader = MessageCodec.decode(connection.receive()) as? Message.StreamHeader ?: throw ProtocolException("Expected stream header")
    val decryptor = StreamDecryptor(keys.receiveKey, peerHeader.header)

    val channel = SecureChannel(connection, encryptor, decryptor, peerHello.device, peerHello.identityKey, shortAuthCode(transcript))
    channel.send(Message.Auth(identity.sign(transcript + role.ordinal.toByte())))
    val peerAuth = channel.receive() as? Message.Auth ?: throw ProtocolException("Expected auth")
    val peerRole = if (role == Role.Initiator) Role.Responder else Role.Initiator
    if (!verifySignature(peerHello.identityKey, transcript + peerRole.ordinal.toByte(), peerAuth.signature)) {
        throw ProtocolException("Peer failed to prove its identity")
    }
    return channel
}
