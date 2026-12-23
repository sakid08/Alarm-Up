package com.alarmup.app.data.repository

import com.alarmup.app.data.local.db.AlarmUpDatabase
import com.alarmup.app.data.local.db.entity.SoundEntity
import com.alarmup.app.di.IoDispatcher
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.usecase.AlarmPriority
import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.repository.*
import java.io.IOException
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class SoundLibraryManager @Inject constructor(
    db: AlarmUpDatabase,
    private val documents: SoundDocumentSource,
    private val files: SoundFileStore,
    private val inspector: AudioInspector,
    private val preferences: PreferencesRepository,
    private val engine: AlarmEngine,
    private val clock: Clock,
    @IoDispatcher private val io: CoroutineDispatcher,
    private val priority: AlarmPriority,
) : SoundRepository, PreviewSource {
    override suspend fun fileName(id: Long) = withContext(io) {
        dao.find(id)?.fileName?.takeIf(files::exists) ?: throw SoundFailure(SoundError.MISSING)
    }

    private val dao = db.soundDao()
    private val changes = Mutex()
    private val refresh = MutableStateFlow(0L)

    override fun observe() = combine(dao.observeAll(), refresh) { rows, _ ->
        rows.map {
            Sound(it.id, it.displayName, it.format, it.durationMs, files.exists(it.fileName),
                it.isFavorite, it.sizeBytes, it.createdAt)
        }
    }.flowOn(io)

    private suspend fun <T> change(block: suspend () -> T): T = withContext(io) {
        changes.withLock {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: SoundFailure) { throw e }
            catch (e: IOException) { throw SoundFailure(SoundError.STORAGE, e) }
            catch (e: Exception) { throw SoundFailure(SoundError.DATABASE, e) }
        }
    }

    override suspend fun import(document: SoundDocument, progress: (String, Long?, Long) -> Unit) =
        priority.importing { importOne(document, progress) }

    private suspend fun importOne(document: SoundDocument, progress: (String, Long?, Long) -> Unit) = change {
        engine.active.first { it == null }
        val uuid = UUID.randomUUID().toString()
        val info = documents.describe(document)
        val name = SoundNames.normalize(info.name, imported = true) ?: document.fallbackName
        progress(name, info.size, 0)
        var finalName: String? = null
        var saved = false
        try {
            val size = documents.read(document) { stream ->
                files.stage(uuid, stream) { progress(name, info.size, it) }
            }
            val audio = inspectWhenIdle(engine.active, inspector, uuid, priority)
            currentCoroutineContext().ensureActive()
            val file = files.commit(uuid, audio.format)
            finalName = file
            dao.insert(SoundEntity(
                uuid = uuid, displayName = name, fileName = file, format = audio.format.name,
                durationMs = audio.durationMs, sizeBytes = size, isFavorite = false, createdAt = clock.millis(),
            ))
            saved = true
        } finally {
            // Room may have committed even when cancellation prevents delivery of the result.
            if (!saved) withContext(NonCancellable) {
                try {
                    val file = finalName
                    if (file == null) files.discard(uuid)
                    else if (!dao.containsUuid(uuid)) files.remove(file)
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { /* Reconcile on the next library visit. */ }
            }
        }
    }

    override suspend fun toggleFavorite(id: Long) = change {
        if (dao.toggleFavorite(id) == 0) throw SoundFailure(SoundError.MISSING)
    }

    override suspend fun rename(id: Long, name: String) = change {
        val clean = SoundNames.normalize(name) ?: throw SoundFailure(SoundError.NAME)
        if (dao.rename(id, clean) == 0) throw SoundFailure(SoundError.MISSING)
    }

    private suspend fun clearDefault(id: Long) {
        preferences.update { if (it.soundId == id) it.copy(soundId = null) else it }
    }

    override suspend fun delete(id: Long) = change {
        val row = dao.find(id) ?: throw SoundFailure(SoundError.MISSING)
        dao.delete(id)
        if (preferences.preferences.first().soundId == id) clearDefault(id)
        if (row.fileName !in dao.files()) files.remove(row.fileName)
    }

    override suspend fun recover() = change {
        engine.active.first { it == null }
        preferences.preferences.first().soundId?.let { if (dao.find(it) == null) clearDefault(it) }
        files.recover(dao.files().toSet())
        refresh.value++
        Unit
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal suspend fun inspectWhenIdle(
    active: StateFlow<ActiveAlarm?>, inspector: AudioInspector, uuid: String,
    priority: AlarmPriority,
): AudioInfo = combine(active, priority.inspection) { alarm, (epoch, reserved) ->
    epoch to (alarm == null && !reserved)
}.distinctUntilChanged().transformLatest { (_, idle) ->
    if (idle) {
        val result = try { Result.success(inspector.inspect(uuid)) }
        catch (e: CancellationException) {
            // An alarm cancels this child. An independent cancellation must reach the caller.
            currentCoroutineContext().ensureActive()
            Result.failure(e)
        }
        emit(result)
    }
}.first().getOrThrow()
