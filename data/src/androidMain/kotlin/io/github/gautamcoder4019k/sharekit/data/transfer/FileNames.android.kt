package io.github.gautamcoder4019k.sharekit.data.transfer

import android.content.Context
import android.net.Uri
import io.github.vinceglb.filekit.AndroidFile
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.mimeType
import io.github.vinceglb.filekit.name
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PICKER_DATE_TAKEN = "date_taken_millis"

internal var appContext: Context? = null

actual fun PlatformFile.shareName(): String {
    val name = name
    val uri = (androidFile as? AndroidFile.UriWrapper)?.uri ?: return name
    if (!uri.isPhotoPicker() || !name.isPickerPlaceholder()) return name
    val mime = mimeType()?.toString().orEmpty()
    val prefix = if (mime.startsWith("video/")) "VID" else "IMG"
    val extension = name.substringAfterLast('.', "").ifEmpty { mime.substringAfter('/', "") }
    val takenAt = appContext?.let { context -> runCatching { dateTaken(context, uri) }.getOrNull() } ?: System.currentTimeMillis()
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(takenAt))
    return if (extension.isEmpty()) "${prefix}_$stamp" else "${prefix}_$stamp.$extension"
}

private fun Uri.isPhotoPicker() = authority.orEmpty().contains("media") && pathSegments.contains("picker")

private fun String.isPickerPlaceholder(): Boolean {
    val base = substringBeforeLast('.')
    return base.startsWith("photopicker") || base.all(Char::isDigit)
}

private fun dateTaken(context: Context, uri: Uri): Long? = context.contentResolver.query(uri, arrayOf(PICKER_DATE_TAKEN), null, null, null)?.use { cursor ->
    val column = cursor.getColumnIndex(PICKER_DATE_TAKEN)
    if (column >= 0 && cursor.moveToFirst() && !cursor.isNull(column)) cursor.getLong(column).takeIf { it > 0 } else null
}
