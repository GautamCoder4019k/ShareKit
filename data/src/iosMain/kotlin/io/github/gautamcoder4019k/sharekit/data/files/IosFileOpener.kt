package io.github.gautamcoder4019k.sharekit.data.files

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentInteractionController
import platform.UIKit.UIDocumentInteractionControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject

@Single(binds = [FileOpener::class])
class IosFileOpener : FileOpener {
    private var preview: UIDocumentInteractionController? = null
    private var delegate: PreviewDelegate? = null

    override suspend fun open(location: String): OpenResult = withContext(Dispatchers.Main) {
        val file = localFile(location) ?: return@withContext OpenResult.Missing
        val host = topViewController() ?: return@withContext OpenResult.Unsupported.also { file.close() }
        val previewDelegate = PreviewDelegate(host, file)
        val controller = UIDocumentInteractionController.interactionControllerWithURL(NSURL.fileURLWithPath(file.path))
        controller.delegate = previewDelegate
        preview = controller
        delegate = previewDelegate
        if (controller.presentPreviewAnimated(true)) {
            OpenResult.Opened
        } else {
            file.close()
            OpenResult.Unsupported
        }
    }

    private fun topViewController(): UIViewController? {
        val window = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
            .let { windows -> windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull() }
        var top = window?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        return top
    }
}

private class PreviewDelegate(private val host: UIViewController, private val file: LocalFile) :
    NSObject(),
    UIDocumentInteractionControllerDelegateProtocol {
    override fun documentInteractionControllerViewControllerForPreview(controller: UIDocumentInteractionController): UIViewController = host

    override fun documentInteractionControllerDidEndPreview(controller: UIDocumentInteractionController) = file.close()
}
