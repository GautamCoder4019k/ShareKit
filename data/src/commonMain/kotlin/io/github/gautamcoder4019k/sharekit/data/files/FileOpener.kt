package io.github.gautamcoder4019k.sharekit.data.files

enum class OpenResult { Opened, Missing, Unsupported }

interface FileOpener {
    suspend fun open(location: String): OpenResult

    /** Gives up any lasting access held for [locations]. */
    fun release(locations: Collection<String>) {}
}
