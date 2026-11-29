package io.github.gautamcoder4019k.sharekit.data.files

import io.github.vinceglb.filekit.BookmarkData
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.bookmarkData
import io.github.vinceglb.filekit.fromBookmarkData
import io.github.vinceglb.filekit.startAccessingSecurityScopedResource
import io.github.vinceglb.filekit.stopAccessingSecurityScopedResource
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

private const val BOOKMARK_PREFIX = "bookmark:"

// Picked photos are temporary copies that iOS deletes, so only files picked in place get a bookmark.
@OptIn(ExperimentalEncodingApi::class)
actual suspend fun PlatformFile.reopenLocation(): String? {
    if ("/tmp/" in absolutePath()) return null
    return runCatching { BOOKMARK_PREFIX + Base64.encode(bookmarkData().bytes) }.getOrNull()
}

internal class LocalFile(val path: String, private val scoped: PlatformFile?) {
    fun close() {
        scoped?.stopAccessingSecurityScopedResource()
    }
}

@OptIn(ExperimentalEncodingApi::class)
internal fun localFile(location: String): LocalFile? {
    if (!location.startsWith(BOOKMARK_PREFIX)) return currentFilePath(location)?.let { LocalFile(it, null) }
    val file = runCatching { PlatformFile.fromBookmarkData(BookmarkData(Base64.decode(location.removePrefix(BOOKMARK_PREFIX)))) }.getOrNull() ?: return null
    val granted = file.startAccessingSecurityScopedResource()
    val path = file.absolutePath()
    if (!NSFileManager.defaultManager.fileExistsAtPath(path)) {
        if (granted) file.stopAccessingSecurityScopedResource()
        return null
    }
    return LocalFile(path, file.takeIf { granted })
}

// The app container path changes between installs, so files under Documents are looked up again by their relative path.
private fun currentFilePath(location: String): String? {
    val files = NSFileManager.defaultManager
    if (files.fileExistsAtPath(location)) return location
    val relative = location.substringAfter("/Documents/", missingDelimiterValue = "").ifEmpty { return null }
    val documents = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String
    return "$documents/$relative".takeIf { files.fileExistsAtPath(it) }
}
