package io.github.gautamcoder4019k.sharekit.transfer.transport

import kotlinx.coroutines.flow.Flow

const val SERVICE_TYPE = "_sharekit._tcp"

internal const val TXT_ID = "id"
internal const val TXT_NAME = "name"
internal const val TXT_TYPE = "type"

data class ServiceRecord(
    val advertisement: Advertisement,
    val host: String,
    val port: Int,
)

fun interface Registration {
    suspend fun unregister()
}

interface ServiceDiscovery {
    fun browse(): Flow<List<ServiceRecord>>

    suspend fun register(advertisement: Advertisement, port: Int): Registration
}

internal fun Advertisement.toTxt(): Map<String, String> = mapOf(TXT_ID to deviceId, TXT_NAME to name, TXT_TYPE to type)

internal fun advertisementFromTxt(txt: Map<String, String>): Advertisement? {
    val id = txt[TXT_ID] ?: return null
    return Advertisement(id, txt[TXT_NAME] ?: id, txt[TXT_TYPE] ?: "phone")
}
