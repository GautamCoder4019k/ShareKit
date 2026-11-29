package io.github.gautamcoder4019k.sharekit.data.files

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import java.io.ByteArrayOutputStream

@Single(binds = [FileThumbnails::class])
class AndroidFileThumbnails(private val context: Context) : FileThumbnails {

    override suspend fun load(location: String, sizePx: Int): ByteArray? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < 29 || !location.startsWith("content://")) return@withContext null
        runCatching {
            val bitmap = context.contentResolver.loadThumbnail(Uri.parse(location), Size(sizePx, sizePx), null)
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                out.toByteArray()
            }
        }.getOrNull()
    }
}
