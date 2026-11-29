package io.github.gautamcoder4019k.sharekit.data.transfer

import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFileStore
import io.github.gautamcoder4019k.sharekit.transfer.transport.BonjourDiscovery
import io.github.gautamcoder4019k.sharekit.transfer.transport.ServiceDiscovery
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.io.files.Path
import org.koin.core.annotation.Single
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIDevice
import platform.UIKit.UIUserInterfaceIdiomPad
import platform.posix.uname
import platform.posix.utsname

@Single(binds = [TransferPlatform::class])
class IosTransferPlatform : TransferPlatform {

    override val discovery: ServiceDiscovery by lazy { BonjourDiscovery() }

    override val deviceType: String
        get() = if (UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPad) "tablet" else "phone"

    override val defaultDeviceName: String
        get() = UIDevice.currentDevice.name.takeUnless { it == UIDevice.currentDevice.model } ?: modelName() ?: UIDevice.currentDevice.model

    override val dataDirectory: Path
        get() = Path(directory(NSApplicationSupportDirectory), "ShareKit")

    override val incomingStore: IncomingFileStore by lazy { DirectoryFileStore(Path(directory(NSDocumentDirectory), "ShareKit")) }

    override val receivedFolderLabel: String = "Files › ShareKit"

    private fun directory(kind: ULong): String = NSSearchPathForDirectoriesInDomains(kind, NSUserDomainMask, true).first() as String
}

private val modelNames = mapOf(
    "iPhone12,1" to "iPhone 11", "iPhone12,3" to "iPhone 11 Pro", "iPhone12,5" to "iPhone 11 Pro Max", "iPhone12,8" to "iPhone SE",
    "iPhone13,1" to "iPhone 12 mini", "iPhone13,2" to "iPhone 12", "iPhone13,3" to "iPhone 12 Pro", "iPhone13,4" to "iPhone 12 Pro Max",
    "iPhone14,4" to "iPhone 13 mini", "iPhone14,5" to "iPhone 13", "iPhone14,2" to "iPhone 13 Pro", "iPhone14,3" to "iPhone 13 Pro Max",
    "iPhone14,6" to "iPhone SE", "iPhone14,7" to "iPhone 14", "iPhone14,8" to "iPhone 14 Plus", "iPhone15,2" to "iPhone 14 Pro",
    "iPhone15,3" to "iPhone 14 Pro Max", "iPhone15,4" to "iPhone 15", "iPhone15,5" to "iPhone 15 Plus", "iPhone16,1" to "iPhone 15 Pro",
    "iPhone16,2" to "iPhone 15 Pro Max", "iPhone17,3" to "iPhone 16", "iPhone17,4" to "iPhone 16 Plus", "iPhone17,1" to "iPhone 16 Pro",
    "iPhone17,2" to "iPhone 16 Pro Max", "iPhone17,5" to "iPhone 16e", "iPhone18,3" to "iPhone 17", "iPhone18,4" to "iPhone Air",
    "iPhone18,1" to "iPhone 17 Pro", "iPhone18,2" to "iPhone 17 Pro Max",
)

@OptIn(ExperimentalForeignApi::class)
private fun modelName(): String? {
    val identifier = NSProcessInfo.processInfo.environment["SIMULATOR_MODEL_IDENTIFIER"] as? String ?: memScoped {
        val info = alloc<utsname>()
        uname(info.ptr)
        info.machine.toKString()
    }
    return modelNames[identifier]
}
