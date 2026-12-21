package com.alarmup.app.data.local.prefs

import androidx.datastore.preferences.core.*

internal object PreferenceKeys {
    val explained = stringSetPreferencesKey("permission_explanations")
    val attempted = stringSetPreferencesKey("permission_attempts")
    val themeMode = stringPreferencesKey("theme_mode")
    val accentLight = stringPreferencesKey("accent_light")
    val accentDark = stringPreferencesKey("accent_dark")
    val vibrationIntensity = stringPreferencesKey("vibration_intensity")
    val initialVolume = intPreferencesKey("default_initial_volume")
    val maxVolume = intPreferencesKey("default_max_volume")
    val soundId = longPreferencesKey("default_sound_id")
    val vibrationEnabled = booleanPreferencesKey("default_vibration_enabled")
    val snoozeMinutes = intPreferencesKey("default_snooze_minutes")
    val maxSnoozes = intPreferencesKey("default_max_snoozes")
    val rampEnabled = booleanPreferencesKey("default_ramp_enabled")
    val rampDurationSec = intPreferencesKey("default_ramp_duration_sec")
}
