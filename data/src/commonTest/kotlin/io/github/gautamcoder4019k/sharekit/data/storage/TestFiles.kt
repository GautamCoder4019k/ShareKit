package io.github.gautamcoder4019k.sharekit.data.storage

import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

fun deleteDirectory(directory: Path) {
    repeat(5) {
        runCatching {
            if (SystemFileSystem.exists(directory)) {
                SystemFileSystem.list(directory).forEach { SystemFileSystem.delete(it, mustExist = false) }
                SystemFileSystem.delete(directory, mustExist = false)
            }
        }
        if (!SystemFileSystem.exists(directory)) return
    }
}
