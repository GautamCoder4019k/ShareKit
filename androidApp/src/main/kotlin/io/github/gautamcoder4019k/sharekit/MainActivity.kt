package io.github.gautamcoder4019k.sharekit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.arkivanov.decompose.defaultComponentContext
import io.github.gautamcoder4019k.sharekit.root.RootContent
import io.github.gautamcoder4019k.sharekit.root.createRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val root = createRoot(defaultComponentContext())
        setContent { RootContent(root) }
    }
}
