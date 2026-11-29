package io.github.gautamcoder4019k.sharekit.data.files

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single

@Single(binds = [FileOpener::class])
class AndroidFileOpener(private val context: Context) : FileOpener {

    override suspend fun open(location: String): OpenResult {
        if (!location.startsWith("content://")) return OpenResult.Unsupported
        val uri = Uri.parse(location)
        val resolver = context.contentResolver
        val exists = withContext(Dispatchers.IO) {
            runCatching { resolver.openFileDescriptor(uri, "r")?.use { true } ?: false }.getOrDefault(false)
        }
        if (!exists) return OpenResult.Missing
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, resolver.getType(uri))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        view.clipData = ClipData.newRawUri(null, uri)
        val chooser = Intent.createChooser(view, "Open with")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(chooser)
            OpenResult.Opened
        } catch (_: ActivityNotFoundException) {
            OpenResult.Unsupported
        }
    }

    override fun release(locations: Collection<String>) {
        val resolver = context.contentResolver
        val wanted = locations.toSet()
        resolver.persistedUriPermissions.filter { it.uri.toString() in wanted }.forEach {
            runCatching { resolver.releasePersistableUriPermission(it.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
    }
}
