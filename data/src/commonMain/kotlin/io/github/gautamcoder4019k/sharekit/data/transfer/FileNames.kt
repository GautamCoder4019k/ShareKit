package io.github.gautamcoder4019k.sharekit.data.transfer

import io.github.vinceglb.filekit.PlatformFile

/** The name to send [this] under; Android's photo picker hides real names, so a camera-style name is built there. */
expect fun PlatformFile.shareName(): String
