package io.github.gautamcoder4019k.sharekit.data.files

import io.github.vinceglb.filekit.PlatformFile

/** A location [FileOpener] and [FileThumbnails] can use later, or null when the file can't be reached again. */
expect suspend fun PlatformFile.reopenLocation(): String?
