package io.github.gautamcoder4019k.sharekit.data.transfer

import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFileStore
import io.github.gautamcoder4019k.sharekit.transfer.transport.BonjourDiscovery
import io.github.gautamcoder4019k.sharekit.transfer.transport.ServiceDiscovery
import kotlinx.io.files.Path
import org.koin.core.annotation.Single
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIDevice
import platform.UIKit.UIUserInterfaceIdiomPad

@Single(binds = [TransferPlatform::class])
class IosTransferPlatform : TransferPlatform {

    override val discovery: ServiceDiscovery by lazy { BonjourDiscovery() }

    override val deviceType: String
        get() = if (UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPad) "tablet" else "phone"

    override val defaultDeviceName: String
        get() = UIDevice.currentDevice.name

    override val dataDirectory: Path
        get() = Path(directory(NSApplicationSupportDirectory), "ShareKit")

    override val incomingStore: IncomingFileStore by lazy { DirectoryFileStore(Path(directory(NSDocumentDirectory), "ShareKit")) }

    override val receivedFolderLabel: String = "Files › ShareKit"

    private fun directory(kind: ULong): String =
        NSSearchPathForDirectoriesInDomains(kind, NSUserDomainMask, true).first() as String
}
