package com.alarmup.app.system.storage

import android.content.ContentValues
import android.os.Build
import android.provider.MediaStore
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.alarmup.app.domain.model.SoundDocument
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SafSoundDocumentSourceTest {
    @Test @SdkSuppress(minSdkVersion = Build.VERSION_CODES.Q)
    fun contentUriSurvivesOriginalRemovalAsPrivateCopy() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext
        val resolver = app.contentResolver
        val source = SafSoundDocumentSource(app)
        val store = PrivateSoundFileStore(app)
        val uuid = UUID.randomUUID().toString()
        val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$uuid.wav")
            put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }))
        var original = true
        var copy: String? = null
        try {
            val expected = instrumentation.context.assets.open("audio/tone.wav").use { input ->
                requireNotNull(resolver.openOutputStream(uri)).use { input.copyTo(it) }
            }
            val document = SoundDocument(uri.toString(), "fallback")
            assertTrue(source.describe(document).name.contains(uuid))
            assertEquals(expected, source.read(document) { store.stage(uuid, it) {} })
            copy = store.commit(uuid, com.alarmup.app.domain.model.SoundFormat.WAV)
            assertEquals(1, resolver.delete(uri, null, null))
            original = false
            assertTrue(store.exists(copy))
        } finally {
            if (original) resolver.delete(uri, null, null)
            copy?.let(store::remove)
            store.discard(uuid)
        }
    }
}
