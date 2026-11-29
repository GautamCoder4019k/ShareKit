package io.github.gautamcoder4019k.sharekit.data.models

/** A Wi‑Fi network this device hosts, which other devices can join to reach it without a router. */
data class NetworkInvite(val networkName: String, val passphrase: String) {
    /** The standard Wi‑Fi QR payload, which phone cameras offer to join. */
    val qrText: String get() = "WIFI:T:WPA;S:${networkName.escaped()};P:${passphrase.escaped()};;"
}

private fun String.escaped() = buildString {
    for (char in this@escaped) {
        if (char in "\\;,:\"") append('\\')
        append(char)
    }
}
