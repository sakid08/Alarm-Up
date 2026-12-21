package com.alarmup.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.alarmup.app.data.local.prefs.PreferencesDataSource
import com.alarmup.app.domain.model.*
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Test

class PreferencesDataSourceTest {
    @Test fun persistsAcrossReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("settings", ".preferences_pb", context.cacheDir)
        suspend fun open(block: suspend (PreferencesDataSource) -> Unit) {
            val job = SupervisorJob()
            val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO)) { file }
            try {
                block(PreferencesDataSource(store))
            } finally {
                job.cancelAndJoin()
            }
        }
        try {
            val expected = AppPreferences(themeMode = ThemeMode.DARK, accentDark = Accent.LIME,
                initialVolume = 15, maxVolume = 60, soundId = 42,
                explained = setOf("FULL", "REQUEST_NOTICE"), attempted = setOf("REQUEST_NOTICE"))
            open { source ->
                assertEquals(AppPreferences(), source.preferences.first())
                source.update { expected }
            }
            open { source ->
                assertEquals(expected, source.preferences.first())
                source.update { it.copy(soundId = null) }
                assertEquals(expected.copy(soundId = null), source.preferences.first())
            }
        } finally {
            file.delete()
        }
    }
}
