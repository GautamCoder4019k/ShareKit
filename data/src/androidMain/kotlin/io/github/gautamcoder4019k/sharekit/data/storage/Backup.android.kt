package io.github.gautamcoder4019k.sharekit.data.storage

import kotlinx.io.files.Path

// Android leaves these files out through the backup rules in androidApp.
internal actual fun excludeFromBackup(file: Path) = Unit
