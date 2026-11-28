package io.github.gautamcoder4019k.sharekit.transfer.crypto

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CryptoTest {

    @Test
    fun signatureVerifiesOnlyForOriginalData() = runTest {
        Sodium.init()
        val identity = IdentityKeyPair.generate()
        val data = "hello".encodeToByteArray()
        val signature = identity.sign(data)

        assertTrue(verifySignature(identity.publicKey, data, signature))
        assertFalse(verifySignature(identity.publicKey, "hellO".encodeToByteArray(), signature))
        assertFalse(verifySignature(IdentityKeyPair.generate().publicKey, data, signature))
    }

    @Test
    fun keyAgreementGivesMatchingDirectionalKeys() = runTest {
        Sodium.init()
        val initiator = EphemeralKeyPair.generate()
        val responder = EphemeralKeyPair.generate()
        val a = initiator.sessionKeys(Role.Initiator, responder.publicKey)
        val b = responder.sessionKeys(Role.Responder, initiator.publicKey)

        assertContentEquals(a.sendKey, b.receiveKey)
        assertContentEquals(a.receiveKey, b.sendKey)
        assertFalse(a.sendKey.contentEquals(a.receiveKey))
    }

    @Test
    fun streamRoundTripsAndRejectsTampering() = runTest {
        Sodium.init()
        val keys = EphemeralKeyPair.generate().sessionKeys(Role.Initiator, EphemeralKeyPair.generate().publicKey)
        val encryptor = StreamEncryptor(keys.sendKey)
        val decryptor = StreamDecryptor(keys.sendKey, encryptor.header)

        val first = encryptor.encrypt("one".encodeToByteArray())
        val second = encryptor.encrypt("two".encodeToByteArray())
        assertEquals("one", decryptor.decrypt(first).decodeToString())
        assertEquals("two", decryptor.decrypt(second).decodeToString())

        val tampered = encryptor.encrypt("three".encodeToByteArray()).also { it[it.size - 1] = (it.last() + 1).toByte() }
        assertFailsWith<TamperedDataException> { decryptor.decrypt(tampered) }
    }

    @Test
    fun streamingHashMatchesAndShortCodeIsSixDigits() = runTest {
        Sodium.init()
        val hasher = StreamHasher()
        hasher.update("ab".encodeToByteArray())
        hasher.update("c".encodeToByteArray())
        val whole = StreamHasher().apply { update("abc".encodeToByteArray()) }.digest()

        assertContentEquals(whole, hasher.digest())
        assertNotEquals(hashOf("ab".encodeToByteArray(), "c".encodeToByteArray()).toList(), hashOf("a".encodeToByteArray(), "bc".encodeToByteArray()).toList())
        assertEquals(6, shortAuthCode(whole).length)
    }
}
