package io.github.gautamcoder4019k.sharekit.transfer.engine

import kotlinx.io.Buffer
import kotlinx.io.RawSource

/** Marks a transfer entry as typed text that the receiver shows instead of saving. */
const val TEXT_NOTE_MIME = "text/x-sharekit-note"

/** The largest text note a receiver keeps in memory. */
const val MAX_TEXT_NOTE_BYTES = 1024 * 1024

class TextNote(text: String) : OutgoingFile {
    private val bytes = text.encodeToByteArray()
    override val name = "Text"
    override val size = bytes.size.toLong()
    override val mimeType = TEXT_NOTE_MIME

    override fun open(): RawSource = Buffer().apply { write(bytes) }
}
