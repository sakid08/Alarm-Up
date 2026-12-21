package com.alarmup.app.system.storage

import android.content.Context
import android.system.ErrnoException
import android.system.OsConstants
import com.alarmup.app.domain.gateway.SoundFileStore
import com.alarmup.app.domain.model.*
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.*
import java.nio.file.Files
import javax.inject.Inject
import kotlinx.coroutines.*

internal suspend fun copySound(input: InputStream, out: OutputStream, progress: (Long) -> Unit): Long {
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (true) {
        currentCoroutineContext().ensureActive()
        val n = try {
            input.read(buffer, 0, minOf(buffer.size.toLong(), MAX_SOUND_BYTES - total + 1).toInt())
        } catch (e: IOException) {
            throw SoundFailure(SoundError.READ, e)
        }
        if (n < 0) break
        if (n == 0) throw SoundFailure(SoundError.READ)
        if (total + n > MAX_SOUND_BYTES) throw SoundFailure(SoundError.LARGE)
        out.write(buffer, 0, n)
        total += n
        progress(total)
    }
    if (total == 0L) throw SoundFailure(SoundError.EMPTY)
    return total
}

class PrivateSoundFileStore @Inject constructor(@ApplicationContext private val context: Context) : SoundFileStore {
    private val root get() = File(context.filesDir, "sounds")
    private val staging get() = File(root, ".staging")
    private val uuidPattern = "[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}"
    private val managed = Regex("$uuidPattern[.](mp3|wav|flac|ogg|m4a)")
    private val temporary = Regex("$uuidPattern[.]part")

    internal fun staged(uuid: String): File {
        require(temporary.matches("$uuid.part"))
        return File(staging, "$uuid.part")
    }

    override suspend fun stage(uuid: String, input: InputStream, progress: (Long) -> Unit): Long {
        try {
            staging.mkdirs()
            return Files.newOutputStream(staged(uuid).toPath(), java.nio.file.StandardOpenOption.CREATE_NEW)
                .use { copySound(input, it, progress) }
        } catch (e: IOException) {
            val full = generateSequence<Throwable>(e) { it.cause }.any {
                it is ErrnoException && it.errno == OsConstants.ENOSPC || it.message?.contains("ENOSPC") == true
            }
            throw SoundFailure(if (full) SoundError.SPACE else SoundError.STORAGE, e)
        }
    }

    override fun commit(uuid: String, format: SoundFormat): String {
        val name = "$uuid.${format.name.lowercase()}"
        Files.move(staged(uuid).toPath(), File(root, name).toPath())
        return name
    }

    override fun discard(uuid: String) { Files.deleteIfExists(staged(uuid).toPath()) }
    override fun exists(fileName: String) = File(fileName).name == fileName && File(root, fileName).isFile
    override fun remove(fileName: String) {
        if (managed.matches(fileName)) Files.deleteIfExists(File(root, fileName).toPath())
    }

    override suspend fun recover(registered: Set<String>) {
        for (dir in listOf(staging, root)) {
            if (!dir.isDirectory || Files.isSymbolicLink(dir.toPath())) continue
            Files.newDirectoryStream(dir.toPath()).use { entries ->
                for (path in entries) {
                    currentCoroutineContext().ensureActive()
                    val name = path.fileName.toString()
                    if (name in registered || !Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)) continue
                    if (dir == staging && temporary.matches(name)) Files.deleteIfExists(path)
                    if (dir == root) remove(name)
                }
            }
        }
    }
}
