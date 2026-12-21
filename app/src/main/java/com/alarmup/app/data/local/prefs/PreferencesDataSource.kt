package com.alarmup.app.data.local.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.alarmup.app.domain.model.*
import javax.inject.Inject
import kotlinx.coroutines.flow.map

class PreferencesDataSource @Inject constructor(private val store: DataStore<Preferences>) {
    private val defaults = AppPreferences()
    val preferences = store.data.map(::decode)

    private inline fun <reified E : Enum<E>> enumValue(raw: String?, fallback: E): E =
        enumValues<E>().firstOrNull { it.name == raw } ?: fallback

    private fun decode(values: Preferences): AppPreferences = with(PreferenceKeys) {
        val maximum = (values[maxVolume] ?: defaults.maxVolume).coerceIn(0, 100)
        AppPreferences(
            explained = values[explained].orEmpty(),
            attempted = values[attempted].orEmpty(),
            themeMode = enumValue(values[themeMode], defaults.themeMode),
            accentLight = enumValue(values[accentLight], defaults.accentLight),
            accentDark = enumValue(values[accentDark], defaults.accentDark),
            vibrationIntensity = enumValue(values[vibrationIntensity], defaults.vibrationIntensity),
            initialVolume = (values[initialVolume] ?: defaults.initialVolume).coerceIn(0, maximum),
            maxVolume = maximum,
            soundId = values[soundId],
            vibrationEnabled = values[vibrationEnabled] ?: defaults.vibrationEnabled,
            snoozeMinutes = values[snoozeMinutes]?.takeIf { it > 0 } ?: defaults.snoozeMinutes,
            maxSnoozes = values[maxSnoozes]?.takeIf { it >= 0 } ?: defaults.maxSnoozes,
            rampEnabled = values[rampEnabled] ?: defaults.rampEnabled,
            rampDurationSec = values[rampDurationSec]?.takeIf { it > 0 } ?: defaults.rampDurationSec,
        )
    }

    suspend fun update(transform: (AppPreferences) -> AppPreferences) {
        store.edit { values ->
            val next = transform(decode(values))
            with(PreferenceKeys) {
                values[explained] = next.explained
                values[attempted] = next.attempted
                values[themeMode] = next.themeMode.name
                values[accentLight] = next.accentLight.name
                values[accentDark] = next.accentDark.name
                values[vibrationIntensity] = next.vibrationIntensity.name
                values[initialVolume] = next.initialVolume
                values[maxVolume] = next.maxVolume
                next.soundId?.let { values[soundId] = it } ?: values.remove(soundId)
                values[vibrationEnabled] = next.vibrationEnabled
                values[snoozeMinutes] = next.snoozeMinutes
                values[maxSnoozes] = next.maxSnoozes
                values[rampEnabled] = next.rampEnabled
                values[rampDurationSec] = next.rampDurationSec
            }
        }
    }
}
