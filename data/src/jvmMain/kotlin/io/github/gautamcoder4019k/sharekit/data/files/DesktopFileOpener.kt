package io.github.gautamcoder4019k.sharekit.data.files

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import java.awt.Desktop
import java.io.File

@Single(binds = [FileOpener::class])
class DesktopFileOpener : FileOpener {

    override suspend fun open(location: String): OpenResult = withContext(Dispatchers.IO) {
        val file = File(location)
        when {
            !file.exists() -> OpenResult.Missing
            !Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN) -> OpenResult.Unsupported
            else -> runCatching { Desktop.getDesktop().open(file) }.fold({ OpenResult.Opened }, { OpenResult.Unsupported })
        }
    }
}
