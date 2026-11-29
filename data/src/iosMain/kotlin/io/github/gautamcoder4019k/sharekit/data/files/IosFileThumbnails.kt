package io.github.gautamcoder4019k.sharekit.data.files

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import org.koin.core.annotation.Single
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSURL
import platform.QuickLookThumbnailing.QLThumbnailGenerationRequest
import platform.QuickLookThumbnailing.QLThumbnailGenerationRequestRepresentationTypeThumbnail
import platform.QuickLookThumbnailing.QLThumbnailGenerator
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIScreen
import platform.posix.memcpy
import kotlin.coroutines.resume

@Single(binds = [FileThumbnails::class])
class IosFileThumbnails : FileThumbnails {

    @OptIn(ExperimentalForeignApi::class)
    override suspend fun load(location: String, sizePx: Int): ByteArray? {
        val file = localFile(location) ?: return null
        val scale = UIScreen.mainScreen.scale
        val points = sizePx / scale
        val request = QLThumbnailGenerationRequest(
            fileAtURL = NSURL.fileURLWithPath(file.path),
            size = CGSizeMake(points, points),
            scale = scale,
            representationTypes = QLThumbnailGenerationRequestRepresentationTypeThumbnail,
        )
        return try {
            generate(request)
        } finally {
            file.close()
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private suspend fun generate(request: QLThumbnailGenerationRequest): ByteArray? = suspendCancellableCoroutine { continuation ->
        QLThumbnailGenerator.sharedGenerator.generateBestRepresentationForRequest(request) { representation, _ ->
            val data = representation?.CGImage?.let { UIImageJPEGRepresentation(UIImage.imageWithCGImage(it), 0.85) }
            val bytes = data?.let { ByteArray(it.length.toInt()).apply { usePinned { pinned -> memcpy(pinned.addressOf(0), it.bytes, it.length) } } }
            continuation.resume(bytes?.takeIf { it.isNotEmpty() })
        }
        continuation.invokeOnCancellation { QLThumbnailGenerator.sharedGenerator.cancelRequest(request) }
    }
}
