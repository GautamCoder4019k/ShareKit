package io.github.gautamcoder4019k.sharekit.data.transfer

import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFileStore
import io.github.gautamcoder4019k.sharekit.transfer.transport.JmDnsDiscovery
import io.github.gautamcoder4019k.sharekit.transfer.transport.ServiceDiscovery
import kotlinx.io.files.Path
import org.koin.core.annotation.Single
import java.net.InetAddress

@Single(binds = [TransferPlatform::class])
class DesktopTransferPlatform : TransferPlatform {
    private val home = System.getProperty("user.home")
    private val isMac = System.getProperty("os.name").orEmpty().contains("mac", ignoreCase = true)

    override val discovery: ServiceDiscovery by lazy { JmDnsDiscovery() }

    override val deviceType: String = "laptop"

    override val defaultDeviceName: String
        get() = listOf(::macComputerName, { System.getenv("COMPUTERNAME") }, ::hostLabel)
            .firstNotNullOfOrNull { runCatching(it).getOrNull()?.trim()?.takeIf(String::isNotEmpty) }
            ?: "Computer"

    override val dataDirectory: Path =
        if (isMac) Path(home, "Library", "Application Support", "ShareKit") else Path(home, ".sharekit")

    override val incomingStore: IncomingFileStore by lazy { DirectoryFileStore(Path(home, "Downloads", "ShareKit")) }

    override val receivedFolderLabel: String = "Downloads/ShareKit"
}

private fun macComputerName(): String? {
    if (!System.getProperty("os.name").startsWith("Mac")) return null
    val process = ProcessBuilder("scutil", "--get", "ComputerName").redirectErrorStream(true).start()
    val name = process.inputStream.bufferedReader().readText()
    return name.takeIf { process.waitFor() == 0 }
}

private fun hostLabel(): String = InetAddress.getLocalHost().hostName.substringBefore('.')
