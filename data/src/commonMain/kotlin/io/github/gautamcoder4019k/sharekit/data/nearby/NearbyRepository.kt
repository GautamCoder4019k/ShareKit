package io.github.gautamcoder4019k.sharekit.data.nearby

import io.github.gautamcoder4019k.sharekit.data.models.DeviceType
import io.github.gautamcoder4019k.sharekit.data.models.NearbyDevice
import io.github.gautamcoder4019k.sharekit.data.models.Trust
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.koin.core.annotation.Single

interface NearbyRepository {
    fun discover(): Flow<List<NearbyDevice>>
}

@Single(binds = [NearbyRepository::class])
class SampleNearbyRepository : NearbyRepository {
    private val devices = listOf(
        NearbyDevice("priya", "Priya's iPhone", DeviceType.Phone, Trust.Trusted),
        NearbyDevice("macbook", "My MacBook Pro", DeviceType.Laptop, Trust.Own),
        NearbyDevice("arjun", "Arjun's Galaxy S24", DeviceType.Phone, Trust.New),
    )

    override fun discover(): Flow<List<NearbyDevice>> = flow {
        emit(emptyList())
        devices.indices.forEach { found ->
            delay(700)
            emit(devices.take(found + 1))
        }
    }
}
