package io.github.gautamcoder4019k.sharekit.data.transfer

import android.annotation.TargetApi
import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFile
import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFileStore
import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import kotlinx.io.RawSink
import kotlinx.io.asSink

@TargetApi(29)
class MediaStoreFileStore(context: Context) : IncomingFileStore {
    private val resolver = context.applicationContext.contentResolver

    override fun create(transferId: String, entry: FileEntry): IncomingFile {
        val name = safeFileName(entry.name)
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, entry.mimeType ?: "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ShareKit")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("Couldn't create $name")
        val stream = resolver.openOutputStream(uri) ?: error("Couldn't write $name")
        return object : IncomingFile {
            override val sink: RawSink = stream.asSink()

            override fun commit(): String {
                resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
                return "Downloads/ShareKit/$name"
            }

            override fun discard() {
                resolver.delete(uri, null, null)
            }
        }
    }
}
