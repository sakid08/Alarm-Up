package com.alarmup.app.domain.model

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentLight: Accent = Accent.BLUE,
    val accentDark: Accent = Accent.PURPLE,
    val vibrationIntensity: VibrationIntensity = VibrationIntensity.NORMAL,
    val initialVolume: Int = 20,
    val maxVolume: Int = 100,
    val soundId: Long? = null,
    val vibrationEnabled: Boolean = true,
    val snoozeMinutes: Int = 10,
    val maxSnoozes: Int = 3,
    val rampEnabled: Boolean = false,
    val rampDurationSec: Int = 30,
    val explained: Set<String> = emptySet(),
    val attempted: Set<String> = emptySet(),
) {
    init {
        require(maxVolume in 0..100 && initialVolume in 0..maxVolume)
        require(snoozeMinutes > 0 && maxSnoozes >= 0 && rampDurationSec > 0)
    }
}
