package io.github.gautamcoder4019k.sharekit.data.trust

import io.github.gautamcoder4019k.sharekit.data.models.DeviceType
import io.github.gautamcoder4019k.sharekit.data.models.TrustedDevice
import io.github.gautamcoder4019k.sharekit.data.storage.JsonFile
import io.github.gautamcoder4019k.sharekit.data.transfer.TransferPlatform
import io.github.gautamcoder4019k.sharekit.transfer.engine.PeerTrust
import io.github.gautamcoder4019k.sharekit.transfer.engine.TrustStore
import io.github.gautamcoder4019k.sharekit.transfer.protocol.DeviceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.builtins.ListSerializer
import org.koin.core.annotation.Single
import kotlin.time.Clock

interface TrustRepository : TrustStore {
    val devices: StateFlow<List<TrustedDevice>>

    fun forget(deviceId: String)
}

@Single(binds = [TrustRepository::class])
class StoredTrustRepository(platform: TransferPlatform) : TrustRepository {
    private val file = JsonFile(platform.dataDirectory, "trusted-devices.json", ListSerializer(TrustedDevice.serializer()), backedUp = false)

    override val devices: StateFlow<List<TrustedDevice>>
        field = MutableStateFlow(file.read().orEmpty())

    init {
        file.saveChanges(devices, CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }

    override fun trustOf(deviceId: String, identityKey: ByteArray): PeerTrust {
        val key = identityKey.toHex()
        val known = devices.value
        return when {
            known.any { it.identityKey == key } -> PeerTrust.Trusted
            known.any { it.deviceId == deviceId } -> PeerTrust.KeyChanged
            else -> PeerTrust.New
        }
    }

    override fun remember(peer: DeviceInfo, identityKey: ByteArray) {
        val key = identityKey.toHex()
        devices.update { list ->
            val addedAt = list.firstOrNull { it.identityKey == key }?.addedAt ?: Clock.System.now().toEpochMilliseconds()
            listOf(TrustedDevice(peer.deviceId, peer.name, deviceTypeOf(peer.type), key, addedAt)) +
                list.filterNot { it.identityKey == key || it.deviceId == peer.deviceId }
        }
    }

    override fun forget(deviceId: String) = devices.update { list -> list.filterNot { it.deviceId == deviceId } }
}

fun deviceTypeOf(type: String) = when (type) {
    "tablet" -> DeviceType.Tablet
    "laptop" -> DeviceType.Laptop
    "desktop" -> DeviceType.Desktop
    else -> DeviceType.Phone
}

private fun ByteArray.toHex() = joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
