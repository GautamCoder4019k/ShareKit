package io.github.gautamcoder4019k.sharekit.data.files

interface FileThumbnails {
    /** JPEG bytes of a preview at most [sizePx] on each side, or null when there is none. */
    suspend fun load(location: String, sizePx: Int): ByteArray?
}
