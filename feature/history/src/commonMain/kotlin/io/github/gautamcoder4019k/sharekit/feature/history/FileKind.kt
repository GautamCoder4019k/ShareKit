package io.github.gautamcoder4019k.sharekit.feature.history

import io.github.gautamcoder4019k.sharekit.data.models.TransferRecord

enum class FileKind { Photo, Video, Document }

private val photoExtensions = setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "bmp", "avif", "dng")
private val videoExtensions = setOf("mp4", "mov", "m4v", "mkv", "webm", "3gp", "avi")

fun fileKind(name: String): FileKind = when (name.substringAfterLast('.', "").lowercase()) {
    in photoExtensions -> FileKind.Photo
    in videoExtensions -> FileKind.Video
    else -> FileKind.Document
}

val TransferRecord.kind: FileKind
    get() = fileKind(files.firstOrNull()?.name ?: title.substringBefore(" and "))
