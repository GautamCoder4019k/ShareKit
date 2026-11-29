package io.github.gautamcoder4019k.sharekit.data.storage

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

private val json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

/** One value stored as JSON in [directory]/[name]. Writes go to a temp file first, so a crash never leaves half a file. */
internal class JsonFile<T>(
    private val directory: Path,
    name: String,
    private val serializer: KSerializer<T>,
    private val backedUp: Boolean = true,
) {
    private val file = Path(directory, name)
    private val temp = Path(directory, "$name.tmp")

    fun read(): T? = runCatching {
        if (!SystemFileSystem.exists(file)) return null
        if (!backedUp) excludeFromBackup(file)
        SystemFileSystem.source(file).buffered().use { json.decodeFromString(serializer, it.readString()) }
    }.getOrNull()

    fun write(value: T) {
        SystemFileSystem.createDirectories(directory)
        SystemFileSystem.sink(temp).buffered().use { it.writeString(json.encodeToString(serializer, value)) }
        SystemFileSystem.atomicMove(temp, file)
        if (!backedUp) excludeFromBackup(file)
    }

    /** Saves every later value of [state]. StateFlow skips values that arrive while a write runs, so the newest one is written next. */
    fun saveChanges(state: StateFlow<T>, scope: CoroutineScope) {
        scope.launch(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) {
            state.drop(1).collect { value ->
                runCatching { write(value) }.onFailure { println("ShareKit couldn't save $file: $it") }
            }
        }
    }
}
