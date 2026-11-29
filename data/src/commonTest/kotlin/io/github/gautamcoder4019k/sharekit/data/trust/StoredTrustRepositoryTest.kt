package io.github.gautamcoder4019k.sharekit.data.trust

import io.github.gautamcoder4019k.sharekit.data.storage.deleteDirectory
import io.github.gautamcoder4019k.sharekit.data.transfer.TransferPlatform
import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFileStore
import io.github.gautamcoder4019k.sharekit.transfer.engine.PeerTrust
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeviceInfo
import io.github.gautamcoder4019k.sharekit.transfer.transport.ServiceDiscovery
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class StoredTrustRepositoryTest {
    private val directory = Path(SystemTemporaryDirectory, "sharekit-trust-${Random.nextLong()}")

    private val platform = object : TransferPlatform {
        override val discovery: ServiceDiscovery get() = error("unused")
        override val deviceType = "phone"
        override val defaultDeviceName = "Test"
        override val dataDirectory = directory
        override val incomingStore: IncomingFileStore get() = error("unused")
        override val receivedFolderLabel = "Downloads"
    }

    private val poco = DeviceInfo("poco", "POCO F4", "phone")
    private val pocoKey = Random.nextBytes(32)

    @AfterTest
    fun cleanUp() = deleteDirectory(directory)

    @Test
    fun rememberedKeyIsTrustedAndNewKeyForSameDeviceIsChanged() {
        val trust = StoredTrustRepository(platform)
        assertEquals(PeerTrust.New, trust.trustOf("poco", pocoKey))
        trust.remember(poco, pocoKey)
        assertEquals(PeerTrust.Trusted, trust.trustOf("poco", pocoKey))
        assertEquals(PeerTrust.KeyChanged, trust.trustOf("poco", Random.nextBytes(32)))
    }

    @Test
    fun rememberingANewKeyReplacesTheOldEntry() {
        val trust = StoredTrustRepository(platform)
        trust.remember(poco, pocoKey)
        val newKey = Random.nextBytes(32)
        trust.remember(poco.copy(name = "Poco"), newKey)
        assertEquals(1, trust.devices.value.size)
        assertEquals("Poco", trust.devices.value.single().name)
        assertEquals(PeerTrust.Trusted, trust.trustOf("poco", newKey))
        assertEquals(PeerTrust.KeyChanged, trust.trustOf("poco", pocoKey))
    }

    @Test
    fun forgottenDeviceIsNewAgain() {
        val trust = StoredTrustRepository(platform)
        trust.remember(poco, pocoKey)
        trust.forget("poco")
        assertEquals(PeerTrust.New, trust.trustOf("poco", pocoKey))
    }
}
