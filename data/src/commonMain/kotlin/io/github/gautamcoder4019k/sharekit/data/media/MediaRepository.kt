package io.github.gautamcoder4019k.sharekit.data.media

import io.github.gautamcoder4019k.sharekit.data.models.MediaGroup
import io.github.gautamcoder4019k.sharekit.data.models.MediaItem
import io.github.gautamcoder4019k.sharekit.data.models.MediaKind
import org.koin.core.annotation.Single

interface MediaRepository {
    fun photos(): List<MediaItem>
    fun videos(): List<MediaItem>
    fun recentFiles(): List<MediaItem>
}

@Single(binds = [MediaRepository::class])
class SampleMediaRepository : MediaRepository {
    override fun photos(): List<MediaItem> = (1..15).map { index ->
        MediaItem(
            id = "photo-$index",
            name = "IMG_${2040 + index}.HEIC",
            kind = MediaKind.Photo,
            sizeBytes = 3_800_000L + index * 61_000L,
            group = if (index <= 9) MediaGroup.Today else MediaGroup.Yesterday,
        )
    }

    override fun videos(): List<MediaItem> = listOf(42, 135, 723, 8, 90, 2717).mapIndexed { index, seconds ->
        MediaItem(
            id = "video-$index",
            name = "VID_${3100 + index}.MOV",
            kind = MediaKind.Video,
            sizeBytes = seconds * 1_400_000L,
            group = MediaGroup.Today,
            durationSeconds = seconds,
        )
    }

    override fun recentFiles(): List<MediaItem> = listOf(
        MediaItem("file-1", "Q3-report-final.pdf", MediaKind.File, 2_100_000, MediaGroup.Today, location = "Downloads"),
        MediaItem("file-2", "Trip to Coorg", MediaKind.Folder, 6_800_000_000, MediaGroup.Yesterday, location = "1,284 files"),
        MediaItem("file-3", "ShareKit-design.zip", MediaKind.File, 48_600_000, MediaGroup.Earlier, location = "Documents"),
    )
}
