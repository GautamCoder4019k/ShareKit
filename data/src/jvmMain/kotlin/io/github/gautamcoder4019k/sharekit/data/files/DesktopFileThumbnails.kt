package io.github.gautamcoder4019k.sharekit.data.files

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.ImageIO

@Single(binds = [FileThumbnails::class])
class DesktopFileThumbnails : FileThumbnails {

    override suspend fun load(location: String, sizePx: Int): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(location)
            if (!file.exists()) return@runCatching null
            val source = ImageIO.read(file) ?: return@runCatching null
            val scale = minOf(1.0, sizePx.toDouble() / maxOf(source.width, source.height))
            val width = (source.width * scale).toInt().coerceAtLeast(1)
            val height = (source.height * scale).toInt().coerceAtLeast(1)
            val scaled = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
            scaled.createGraphics().apply {
                setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
                drawImage(source, 0, 0, width, height, null)
                dispose()
            }
            ByteArrayOutputStream().use { out ->
                ImageIO.write(scaled, "jpg", out)
                out.toByteArray()
            }
        }.getOrNull()
    }
}
