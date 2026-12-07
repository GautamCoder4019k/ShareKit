package io.github.gautamcoder4019k.sharekit.data.knock

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import org.koin.core.annotation.Single
import platform.CoreMotion.CMMotionManager
import platform.Foundation.NSOperationQueue

private const val GRAVITY = 9.81

@Single(binds = [KnockDetector::class])
class IosKnockDetector : KnockDetector {
    private val motion = CMMotionManager()

    override val available: Boolean get() = motion.accelerometerAvailable

    @OptIn(ExperimentalForeignApi::class)
    override fun knocks(): Flow<Unit> {
        if (!motion.accelerometerAvailable) return emptyFlow()
        return callbackFlow {
            val filter = KnockFilter()
            motion.accelerometerUpdateInterval = 0.0025
            motion.startAccelerometerUpdatesToQueue(NSOperationQueue()) { data, _ ->
                data ?: return@startAccelerometerUpdatesToQueue
                val knocked = data.acceleration.useContents { filter.add(data.timestamp, x * GRAVITY, y * GRAVITY, z * GRAVITY) }
                if (knocked) trySend(Unit)
            }
            awaitClose { motion.stopAccelerometerUpdates() }
        }
    }
}
