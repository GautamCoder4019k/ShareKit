package io.github.gautamcoder4019k.sharekit.data.storage

import io.github.gautamcoder4019k.sharekit.data.models.AppSettings
import io.github.gautamcoder4019k.sharekit.data.models.Visibility
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.writeString
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JsonFileTest {
    private val directory = Path(SystemTemporaryDirectory, "sharekit-test-${Random.nextLong()}")
    private val file = JsonFile(directory, "settings.json", AppSettings.serializer())

    @AfterTest
    fun cleanUp() = deleteDirectory(directory)

    @Test
    fun writtenValueReadsBack() {
        val settings = AppSettings(deviceName = "Poco", visibility = Visibility.Everyone, onboarded = true)
        file.write(settings)
        assertEquals(settings, file.read())
    }

    @Test
    fun missingOrCorruptFileReadsAsNothing() {
        assertNull(file.read())
        SystemFileSystem.createDirectories(directory)
        SystemFileSystem.sink(Path(directory, "settings.json")).buffered().use { it.writeString("{not json") }
        assertNull(file.read())
    }

    @Test
    fun unknownAndMissingKeysAreTolerated() {
        SystemFileSystem.createDirectories(directory)
        SystemFileSystem.sink(Path(directory, "settings.json")).buffered().use { it.writeString("""{"deviceName":"Mac","later":1}""") }
        assertEquals(AppSettings(deviceName = "Mac"), file.read())
    }
}
