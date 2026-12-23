package com.alarmup.app.data

import android.content.ContextWrapper
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.alarmup.app.data.local.db.AlarmUpDatabase
import com.alarmup.app.data.repository.SoundLibraryManager
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.repository.PreferencesRepository
import com.alarmup.app.system.storage.PrivateSoundFileStore
import java.io.*
import java.lang.reflect.Proxy
import java.time.Clock
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Test

class SoundLibraryManagerTest {
    @Test fun lifecycleAndRecovery() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(app.cacheDir, UUID.randomUUID().toString()).apply { mkdirs() }
        val context = object : ContextWrapper(app) { override fun getFilesDir() = directory }
        val db = Room.inMemoryDatabaseBuilder(app, AlarmUpDatabase::class.java).build()
        val files = PrivateSoundFileStore(context)
        val prefs = object : PreferencesRepository {
            override val preferences = MutableStateFlow(AppPreferences())
            var replace: Long? = null
            override suspend fun update(transform: (AppPreferences) -> AppPreferences) {
                replace?.let { preferences.value = AppPreferences(soundId = it) }
                preferences.update(transform)
            }
        }
        val active = MutableStateFlow<ActiveAlarm?>(null)
        val engine = Proxy.newProxyInstance(AlarmEngine::class.java.classLoader, arrayOf(AlarmEngine::class.java)) { _, method, _ ->
            check(method.name == "getActive")
            active
        } as AlarmEngine
        val input = object : SoundDocumentSource {
            override fun describe(document: SoundDocument) = DocumentInfo("Café.mp3", document.reference.toLongOrNull())
            override suspend fun <T> read(document: SoundDocument, consume: suspend (InputStream) -> T) =
                ByteArrayInputStream(ByteArray(128)).use { consume(it) }
        }
        var interrupt = false
        val inspector = object : AudioInspector {
            override suspend fun inspect(uuid: String): AudioInfo {
                if (interrupt) throw CancellationException()
                return AudioInfo(SoundFormat.WAV, 20)
            }
        }
        val manager = SoundLibraryManager(db, input, files, inspector, prefs, engine, Clock.systemUTC(),
            Dispatchers.IO, com.alarmup.app.domain.usecase.AlarmPriority())
        try {
            for (declared in listOf("1", "30000001", "?")) {
                manager.import(SoundDocument(declared, "fallback")) { _, _, _ -> }
            }
            val dao = db.soundDao()
            val rows = dao.observeAll().first()
            assertEquals(3, rows.map { it.uuid }.distinct().size)
            assertTrue(rows.all { it.displayName == "Café" && it.sizeBytes == 128L && files.exists(it.fileName) })
            val first = rows.first()
            coroutineScope {
                repeat(21) { launch { manager.toggleFavorite(first.id) } }
                launch { manager.rename(first.id, "Nuevo.wav") }
            }
            assertEquals(first.copy(displayName = "Nuevo", isFavorite = true), dao.find(first.id))
            assertFalse(manager.observe().first()[1].isFavorite)
            assertEquals(128L, manager.observe().first()[0].sizeBytes)
            prefs.preferences.value = AppPreferences(soundId = first.id)
            prefs.replace = rows[1].id
            manager.delete(first.id)
            assertFalse(files.exists(first.fileName))
            assertEquals(rows[1].id, prefs.preferences.value.soundId)
            prefs.replace = null
            dao.delete(rows[1].id)
            files.remove(rows.last().fileName)
            val unknown = File(directory, "sounds/unknown.wav").apply { writeText("keep") }
            val abandoned = UUID.randomUUID().toString()
            files.stage(abandoned, ByteArrayInputStream(byteArrayOf(1))) {}
            repeat(2) { manager.recover() }
            assertNull(prefs.preferences.value.soundId)
            assertFalse(files.exists(rows[1].fileName))
            assertTrue(unknown.exists())
            manager.toggleFavorite(rows.last().id)
            val missing = manager.observe().first().single()
            assertFalse(missing.available)
            assertTrue(missing.isFavorite)
            try {
                manager.toggleFavorite(first.id)
                fail("Deleted sound updated")
            } catch (e: SoundFailure) { assertEquals(SoundError.MISSING, e.reason) }
            assertTrue(File(directory, "sounds/.staging").list()!!.isEmpty())
            interrupt = true
            try {
                withTimeout(2000) { manager.import(SoundDocument("?", "fallback")) { _, _, _ -> } }
                fail()
            } catch (e: CancellationException) {
                assertFalse(e is TimeoutCancellationException)
                assertTrue(File(directory, "sounds/.staging").list()!!.isEmpty())
            }
        } finally {
            db.close()
            directory.deleteRecursively()
        }
        Unit
    }
}
