package io.github.gautamcoder4019k.sharekit.data.transfer

import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.Settings
import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFileStore
import io.github.gautamcoder4019k.sharekit.transfer.transport.NsdDiscovery
import io.github.gautamcoder4019k.sharekit.transfer.transport.ServiceDiscovery
import io.github.gautamcoder4019k.sharekit.transfer.transport.Transport
import io.github.gautamcoder4019k.sharekit.transfer.transport.WifiDirectPermissions
import io.github.gautamcoder4019k.sharekit.transfer.transport.WifiDirectTransport
import kotlinx.io.files.Path
import org.koin.core.annotation.Single

@Single(binds = [TransferPlatform::class])
class AndroidTransferPlatform(private val context: Context) : TransferPlatform {

    init {
        appContext = context.applicationContext
    }

    override val discovery: ServiceDiscovery by lazy { NsdDiscovery(context) }

    override val offlineTransports: List<Transport> by lazy {
        if (WifiDirectPermissions.isSupported(context)) listOf(WifiDirectTransport(context)) else emptyList()
    }

    override val deviceType: String
        get() = if (context.resources.configuration.smallestScreenWidthDp >= 600) "tablet" else "phone"

    override val defaultDeviceName: String
        get() = Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)?.takeIf { it.isNotBlank() } ?: "${Build.BRAND.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"

    override val dataDirectory: Path
        get() = Path(context.filesDir.absolutePath)

    override val incomingStore: IncomingFileStore by lazy {
        if (Build.VERSION.SDK_INT >= 29) {
            MediaStoreFileStore(context)
        } else {
            val downloads = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            DirectoryFileStore(Path(downloads.absolutePath, "ShareKit"))
        }
    }

    override val receivedFolderLabel: String = "Downloads/ShareKit"
}
