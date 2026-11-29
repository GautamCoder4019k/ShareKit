package io.github.gautamcoder4019k.sharekit.data.storage

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.io.files.Path
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey

@OptIn(ExperimentalForeignApi::class)
internal actual fun excludeFromBackup(file: Path) {
    NSURL.fileURLWithPath(file.toString()).setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
}
