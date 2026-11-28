package io.github.gautamcoder4019k.sharekit.transfer.transport

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

object WifiDirectPermissions {
    val required: Array<String>
        get() = if (Build.VERSION.SDK_INT >= 33) {
            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    fun isSupported(context: Context): Boolean = Build.VERSION.SDK_INT >= 29 && context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)

    fun isGranted(context: Context): Boolean = required.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
}
