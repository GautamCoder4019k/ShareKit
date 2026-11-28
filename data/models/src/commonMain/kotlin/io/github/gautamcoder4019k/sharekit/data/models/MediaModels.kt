package io.github.gautamcoder4019k.sharekit.data.models

enum class MediaKind { Photo, Video, File, Folder }

enum class MediaGroup { Today, Yesterday, Earlier }

data class MediaItem(
    val id: String,
    val name: String,
    val kind: MediaKind,
    val sizeBytes: Long,
    val group: MediaGroup,
    val durationSeconds: Int? = null,
    val location: String? = null,
)
