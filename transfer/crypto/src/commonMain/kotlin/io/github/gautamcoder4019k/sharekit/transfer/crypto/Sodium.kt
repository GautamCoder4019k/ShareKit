package io.github.gautamcoder4019k.sharekit.transfer.crypto

import com.ionspin.kotlin.crypto.LibsodiumInitializer

object Sodium {
    suspend fun init() {
        if (!LibsodiumInitializer.isInitialized()) LibsodiumInitializer.initialize()
    }
}
