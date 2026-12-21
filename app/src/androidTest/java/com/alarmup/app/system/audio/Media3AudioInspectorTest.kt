package com.alarmup.app.system.audio

import androidx.test.platform.app.InstrumentationRegistry
import com.alarmup.app.domain.model.*
import com.alarmup.app.system.storage.PrivateSoundFileStore
import java.util.UUID
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class Media3AudioInspectorTest {
    @Test fun corruptHeaderRejectedAndReleased() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = PrivateSoundFileStore(context)
        val inspector = Media3AudioInspector(context, store, Dispatchers.IO)
        for (bytes in listOf(ByteArray(100), "RIFF1234WAVE".toByteArray())) {
            val id = UUID.randomUUID().toString()
            try {
                bytes.inputStream().use { store.stage(id, it) {} }
                inspector.inspect(id)
                fail("Invalid file accepted")
            } catch (e: SoundFailure) {
                assertTrue(e.reason in setOf(SoundError.FORMAT, SoundError.PREPARE, SoundError.READ, SoundError.INCOMPATIBLE))
            } finally { store.discard(id) }
        }
    }

    @Test fun formatsAndVideo() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val store = PrivateSoundFileStore(context)
        val inspector = Media3AudioInspector(context, store, Dispatchers.IO)
        for (ext in SoundFormat.entries.map { it.name.lowercase() } + "mp4") {
            val id = UUID.randomUUID().toString()
            try {
                instrumentation.context.assets.open("audio/tone.$ext").use { store.stage(id, it) {} }
                val start = android.os.SystemClock.elapsedRealtime()
                try {
                    val info = inspector.inspect(id)
                    assertEquals(ext, info.format.name.lowercase())
                    assertTrue(info.durationMs > 0)
                } catch (e: SoundFailure) {
                    assertEquals("mp4", ext)
                    assertEquals(SoundError.VIDEO, e.reason)
                }
                android.util.Log.i("SoundInspectionTest", "$ext ${android.os.SystemClock.elapsedRealtime() - start} ms")
            } finally { store.discard(id) }
        }
    }
}
