package io.github.gautamcoder4019k.sharekit.data.transfer

import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFile
import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFileStore
import io.github.gautamcoder4019k.sharekit.transfer.protocol.FileEntry
import kotlinx.io.RawSink
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

class DirectoryFileStore(private val directory: Path) : IncomingFileStore {

    override fun create(transferId: String, entry: FileEntry): IncomingFile {
        SystemFileSystem.createDirectories(directory)
        val part = Path(directory, ".$transferId-${entry.id}.part")
        val sink = SystemFileSystem.sink(part)
        return object : IncomingFile {
            override val sink: RawSink = sink

            override fun commit(): String {
                val target = uniquePath(safeFileName(entry.name))
                SystemFileSystem.atomicMove(part, target)
                return target.toString()
            }

            override fun discard() = SystemFileSystem.delete(part, mustExist = false)
        }
    }

    private fun uniquePath(name: String): Path {
        val dot = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
        val base = name.substring(0, dot)
        val extension = name.substring(dot)
        var candidate = Path(directory, name)
        var counter = 1
        while (SystemFileSystem.exists(candidate)) {
            candidate = Path(directory, "$base ($counter)$extension")
            counter++
        }
        return candidate
    }
}

fun safeFileName(name: String): String {
    val cleaned = name.substringAfterLast('/').substringAfterLast('\\')
        .filterNot { it.isISOControl() || it in "<>:\"|?*" }
        .trim()
        .trimStart('.')
    return cleaned.ifEmpty { "file" }.take(180)
}
