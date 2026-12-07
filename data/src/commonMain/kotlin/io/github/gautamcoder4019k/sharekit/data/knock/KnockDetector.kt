package io.github.gautamcoder4019k.sharekit.data.knock

import kotlinx.coroutines.flow.Flow

/** Detects two phones being tapped together end to end. */
interface KnockDetector {
    val available: Boolean

    /** Emits once per knock while collected; the sensor runs only while collected. */
    fun knocks(): Flow<Unit>
}
