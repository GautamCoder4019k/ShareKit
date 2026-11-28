package io.github.gautamcoder4019k.sharekit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.arkivanov.decompose.defaultComponentContext
import io.github.gautamcoder4019k.sharekit.di.ShareKit
import io.github.gautamcoder4019k.sharekit.root.RootContent
import io.github.gautamcoder4019k.sharekit.root.createRoot
import io.github.gautamcoder4019k.sharekit.transfer.transport.WifiDirectPermissions
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.init
import org.koin.android.ext.koin.androidContext

class MainActivity : ComponentActivity() {
    private val requestWifiDirect = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        FileKit.init(this)
        ShareKit.init { androidContext(applicationContext) }
        val root = createRoot(defaultComponentContext())
        setContent { RootContent(root) }
        if (savedInstanceState == null && WifiDirectPermissions.isSupported(this) && !WifiDirectPermissions.isGranted(this)) {
            requestWifiDirect.launch(WifiDirectPermissions.required)
        }
    }
}
