package com.alarmup.app.system

import android.content.ContentValues
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.alarmup.app.MainActivity
import com.alarmup.app.R
import com.alarmup.app.domain.model.SoundDocument
import com.alarmup.app.domain.usecase.PreviewPhase
import com.alarmup.app.ui.screens.sounds.SoundsViewModel
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*

@RequiresApi(29)
internal class PreviewFixture(private val scenario: ActivityScenario<MainActivity>) : AutoCloseable {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = UUID.randomUUID().toString()
    lateinit var vm: SoundsViewModel
    var id = 0L

    fun start() {
        scenario.onActivity {
            vm = ViewModelProvider(it)[SoundsViewModel::class.java]
            vm.visit()
        }
        val resolver = context.contentResolver
        val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.wav")
            put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }))
        try {
            // Extend the bundled PCM WAV beyond the two-minute scheduling window.
            val wav = context.resources.openRawResource(R.raw.default_alarm).use { it.readBytes() }
            val length = (wav.size - 44) * 50
            ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN).putInt(4, length + 36).putInt(40, length)
            checkNotNull(resolver.openOutputStream(uri)).use { out ->
                out.write(wav, 0, 44)
                repeat(50) { out.write(wav, 44, wav.size - 44) }
            }
            scenario.onActivity { vm.import(listOf(SoundDocument(uri.toString(), name))) }
            val ui = runBlocking { withTimeout(60_000) {
                vm.state.first { !it.running && it.sounds.orEmpty().any { sound -> sound.name == name } }
            } }
            id = ui.sounds!!.single { it.name == name }.id
        } finally { resolver.delete(uri, null, null) }
        toggle(PreviewPhase.PLAYING)
    }

    fun toggle(phase: PreviewPhase) {
        scenario.onActivity { vm.toggle(id) }
        awaitPhase(phase)
    }

    fun awaitPhase(phase: PreviewPhase?) {
        val result = runBlocking { withTimeout(25_000) {
            vm.state.first { it.error != null || it.preview?.phase == phase }
        } }
        assertNull(result.error)
        assertEquals(phase, result.preview?.phase)
    }

    override fun close() {
        scenario.onActivity {
            vm.leave()
            vm.filter(com.alarmup.app.domain.usecase.SoundFilter())
        }
        if (id != 0L) {
            runBlocking { withTimeout(15_000) { vm.state.first { it.sounds.orEmpty().any { sound -> sound.id == id } } } }
            scenario.onActivity { vm.delete(id) }
        }
        runBlocking { withTimeout(15_000) {
            vm.state.first { !it.running && it.sounds.orEmpty().none { sound -> sound.name == name } }
            while (Thread.getAllStackTraces().keys.any { it.name == "SoundPreview" && it.isAlive }) delay(50)
        } }
    }
}
