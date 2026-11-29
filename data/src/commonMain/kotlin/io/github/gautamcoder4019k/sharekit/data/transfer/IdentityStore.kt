package io.github.gautamcoder4019k.sharekit.data.transfer

import io.github.gautamcoder4019k.sharekit.data.storage.excludeFromBackup
import io.github.gautamcoder4019k.sharekit.transfer.crypto.IdentityKeyPair
import kotlinx.io.Buffer
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlin.random.Random

internal class StoredIdentity(val deviceId: String, val identity: IdentityKeyPair)

internal object IdentityStore {
    private const val FILE_NAME = "identity.bin"

    fun loadOrCreate(directory: Path): StoredIdentity {
        SystemFileSystem.createDirectories(directory)
        val file = Path(directory, FILE_NAME)
        if (SystemFileSystem.exists(file)) {
            runCatching { return read(file).also { excludeFromBackup(file) } }
        }
        val created = StoredIdentity(
            deviceId = Random.nextBytes(8).joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') },
            identity = IdentityKeyPair.generate(),
        )
        write(directory, file, created)
        return created
    }

    private fun read(file: Path): StoredIdentity = SystemFileSystem.source(file).buffered().use { source ->
        val deviceId = source.readByteArray(source.readInt()).decodeToString()
        val publicKey = source.readByteArray(source.readInt())
        val secretKey = source.readByteArray(source.readInt())
        StoredIdentity(deviceId, IdentityKeyPair.restore(publicKey, secretKey))
    }

    private fun write(directory: Path, file: Path, stored: StoredIdentity) {
        val buffer = Buffer()
        listOf(stored.deviceId.encodeToByteArray(), stored.identity.publicKey, stored.identity.exportSecretKey()).forEach { part ->
            buffer.writeInt(part.size)
            buffer.write(part)
        }
        val temp = Path(directory, "$FILE_NAME.tmp")
        SystemFileSystem.sink(temp).use { sink -> sink.write(buffer, buffer.size) }
        SystemFileSystem.atomicMove(temp, file)
        excludeFromBackup(file)
    }
}
