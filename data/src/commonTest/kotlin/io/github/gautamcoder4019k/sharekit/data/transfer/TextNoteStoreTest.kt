package io.github.gautamcoder4019k.sharekit.data.transfer

import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFile
import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFileStore
import io.github.gautamcoder4019k.sharekit.transfer.engine.TEXT_NOTE_MIME
import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import kotlinx.io.Buffer
import kotlinx.io.RawSink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TextNoteStoreTest {
    private val savedNames = mutableListOf<String>()
    private val files = IncomingFileStore { _, entry ->
        savedNames += entry.name
        object : IncomingFile {
            override val sink: RawSink = Buffer()
            override fun commit() = "saved/${entry.name}"
            override fun discard() = Unit
        }
    }

    @Test
    fun textNotesStayInMemory() {
        val received = mutableMapOf<String, String>()
        val store = TextNoteStore(files) { id, text -> received[id] = text }
        val bytes = "https://kotlinlang.org ✓".encodeToByteArray()
        val note = store.create("t1", FileEntry(0, "Text", bytes.size.toLong(), TEXT_NOTE_MIME))
        note.sink.write(Buffer().apply { write(bytes) }, bytes.size.toLong())

        assertEquals("", note.commit())
        assertEquals("https://kotlinlang.org ✓", received["t1"])
        assertTrue(savedNames.isEmpty())
    }

    @Test
    fun ordinaryTextFilesAreStillSaved() {
        val store = TextNoteStore(files) { _, _ -> error("not a note") }
        assertEquals("saved/notes.txt", store.create("t2", FileEntry(0, "notes.txt", 5, "text/plain")).commit())
        assertEquals(listOf("notes.txt"), savedNames)
    }
}
