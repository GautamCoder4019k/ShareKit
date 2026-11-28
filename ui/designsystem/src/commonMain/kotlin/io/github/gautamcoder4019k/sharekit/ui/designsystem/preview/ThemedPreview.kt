package io.github.gautamcoder4019k.sharekit.ui.designsystem.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.ShareKitTheme
import io.github.gautamcoder4019k.sharekit.ui.designsystem.theme.screenBackdrop

@Composable
fun ThemedPreview(content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(false, true).forEach { dark ->
            ShareKitTheme(dark) {
                Box(Modifier.screenBackdrop().padding(16.dp)) { content() }
            }
        }
    }
}

@Composable
fun ScreenPreview(width: Dp = 390.dp, height: Dp = 844.dp, content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(false, true).forEach { dark ->
            ShareKitTheme(dark) {
                Box(Modifier.size(width, height).screenBackdrop()) { content() }
            }
        }
    }
}

@Preview(name = "Small phone", widthDp = 320, heightDp = 640)
@Preview(name = "Phone", widthDp = 411, heightDp = 891)
@Preview(name = "Phone dark", widthDp = 411, heightDp = 891, uiMode = AndroidUiModes.UI_MODE_NIGHT_YES or AndroidUiModes.UI_MODE_TYPE_NORMAL)
@Preview(name = "Large text", widthDp = 411, heightDp = 891, fontScale = 1.5f)
@Preview(name = "Largest text", widthDp = 411, heightDp = 891, fontScale = 2f)
@Preview(name = "Landscape", widthDp = 891, heightDp = 411)
@Preview(name = "Desktop", widthDp = 1280, heightDp = 800)
@Preview(name = "Gesture nav", device = "spec:width=411dp,height=891dp,navigation=gesture", showSystemUi = true)
@Preview(name = "3-button nav", device = "spec:width=411dp,height=891dp,navigation=buttons", showSystemUi = true)
annotation class ScreenVariants

@Composable
fun VariantPreview(contentMaxWidth: Dp = 760.dp, content: @Composable () -> Unit) {
    ShareKitTheme {
        Box(Modifier.fillMaxSize().screenBackdrop().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = contentMaxWidth)) { content() }
        }
    }
}
