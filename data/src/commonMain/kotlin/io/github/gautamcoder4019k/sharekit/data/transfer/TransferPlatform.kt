package io.github.gautamcoder4019k.sharekit.data.transfer

import io.github.gautamcoder4019k.sharekit.transfer.engine.IncomingFileStore
import io.github.gautamcoder4019k.sharekit.transfer.transport.ServiceDiscovery
import kotlinx.io.files.Path

interface TransferPlatform {
    val discovery: ServiceDiscovery
    val deviceType: String
    val defaultDeviceName: String
    val dataDirectory: Path
    val incomingStore: IncomingFileStore
    val receivedFolderLabel: String
}
