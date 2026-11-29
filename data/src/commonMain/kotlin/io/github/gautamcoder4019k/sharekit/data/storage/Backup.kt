package io.github.gautamcoder4019k.sharekit.data.storage

import kotlinx.io.files.Path

/** Keeps [file] out of device backups where the platform backs up app files itself. */
internal expect fun excludeFromBackup(file: Path)
