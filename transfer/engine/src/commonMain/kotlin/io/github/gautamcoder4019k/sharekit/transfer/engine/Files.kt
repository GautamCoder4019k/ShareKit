package io.github.gautamcoder4019k.sharekit.transfer.engine

import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import kotlinx.io.RawSink
import kotlinx.io.RawSource

interface OutgoingFile {
    val name: String
    val size: Long
    val mimeType: String?

    fun open(): RawSource

    suspend fun reopenLocation(): String? = null
}

interface IncomingFile {
    val sink: RawSink

    fun commit(): String

    fun discard()
}

fun interface IncomingFileStore {
    fun create(transferId: String, entry: FileEntry): IncomingFile
}
