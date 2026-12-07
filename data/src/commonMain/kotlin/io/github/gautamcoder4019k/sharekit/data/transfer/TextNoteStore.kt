package io.github.gautamcoder4019k.sharekit.data.transfer

import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFile
import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFileStore
import io.github.gautamcoder4019k.sharekit.transfer.engine.MAX_TEXT_NOTE_BYTES
import io.github.gautamcoder4019k.sharekit.transfer.engine.TEXT_NOTE_MIME
import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import kotlinx.io.Buffer
import kotlinx.io.RawSink
import kotlinx.io.readString

/** Keeps text notes in memory and hands them to [onText]; every other file goes to [files]. */
internal class TextNoteStore(
    private val files: IncomingFileStore,
    private val onText: (transferId: String, text: String) -> Unit,
) : IncomingFileStore {
    override fun create(transferId: String, entry: FileEntry): IncomingFile {
        if (entry.mimeType != TEXT_NOTE_MIME || entry.size > MAX_TEXT_NOTE_BYTES) return files.create(transferId, entry)
        val buffer = Buffer()
        return object : IncomingFile {
            override val sink: RawSink = buffer

            override fun commit(): String {
                onText(transferId, buffer.readString())
                return ""
            }

            override fun discard() = buffer.clear()
        }
    }
}
