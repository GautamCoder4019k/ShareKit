package io.github.gautamcoder4019k.sharekit.data.files

import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath

actual suspend fun PlatformFile.reopenLocation(): String? = absolutePath()
