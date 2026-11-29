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

    override val deviceType: String by lazy { if (runCatching(::hasBattery).getOrDefault(true)) "laptop" else "desktop" }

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

private fun hasBattery(): Boolean {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    return when {
        os.startsWith("mac") -> run("pmset", "-g", "batt").contains("InternalBattery")
        os.startsWith("windows") -> run("powershell", "-NoProfile", "-Command", "(Get-CimInstance Win32_Battery | Measure-Object).Count").trim().toIntOrNull()?.let { it > 0 } ?: true
        else -> java.io.File("/sys/class/power_supply").listFiles().orEmpty().any { it.name.startsWith("BAT") }
    }
}

private fun run(vararg command: String): String {
    val process = ProcessBuilder(*command).redirectErrorStream(true).start()
    return process.inputStream.bufferedReader().readText().also { process.waitFor() }
}

private fun hostLabel(): String = InetAddress.getLocalHost().hostName.substringBefore('.')
