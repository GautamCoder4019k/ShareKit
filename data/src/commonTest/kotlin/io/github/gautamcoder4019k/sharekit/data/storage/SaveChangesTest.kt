package io.github.gautamcoder4019k.sharekit.data.storage

import io.github.gautamcoder4019k.sharekit.data.models.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class SaveChangesTest {
    private val directory = Path(SystemTemporaryDirectory, "sharekit-save-${Random.nextLong()}")
    private val file = JsonFile(directory, "settings.json", AppSettings.serializer())

    @AfterTest
    fun cleanUp() = deleteDirectory(directory)

    @Test
    fun latestValueIsSavedEvenWhenUpdatedRightAway() = runTest {
        val state = MutableStateFlow(AppSettings())
        file.saveChanges(state, backgroundScope)
        state.value = AppSettings(deviceName = "First")
        state.value = AppSettings(deviceName = "Second", onboarded = true)

        withContext(Dispatchers.IO) {
            withTimeout(5.seconds) {
                while (file.read() != state.value) delay(20)
            }
        }
        assertEquals(state.value, file.read())
    }
}
