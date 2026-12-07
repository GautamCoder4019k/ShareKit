package io.github.gautamcoder4019k.sharekit.data.knock

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.koin.core.annotation.Single

@Single(binds = [KnockDetector::class])
class DesktopKnockDetector : KnockDetector {
    override val available = false

    override fun knocks(): Flow<Unit> = emptyFlow()
}
