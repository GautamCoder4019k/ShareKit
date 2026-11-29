package io.github.gautamcoder4019k.sharekit.data.files

import android.content.Intent
import io.github.gautamcoder4019k.sharekit.data.transfer.appContext
import io.github.vinceglb.filekit.AndroidFile
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual suspend fun PlatformFile.reopenLocation(): String? {
    val uri = (androidFile as? AndroidFile.UriWrapper)?.uri ?: return null
    val resolver = appContext?.contentResolver ?: return null
    return withContext(Dispatchers.IO) {
        runCatching {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            uri.toString()
        }.getOrNull()
    }
}
