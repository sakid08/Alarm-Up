package com.alarmup.app.domain.model

data class PlaybackConfig(
    val loop: Boolean = true,
    val maxPlaySeconds: Int = 300,
    val initialVolume: Int = 20,
    val maxVolume: Int = 100,
    val rampEnabled: Boolean = false,
    val rampDurationSec: Int = 30,
    val vibrationEnabled: Boolean = true,
    val snoozeMinutes: Int = 10,
    val maxSnoozes: Int = 3,
    val soundId: Long? = null,
    val fileName: String? = null,
    val intensity: VibrationIntensity = VibrationIntensity.NORMAL,
) {
    init {
        require(maxPlaySeconds > 0 && rampDurationSec > 0)
        require(maxVolume in 0..100 && initialVolume in 0..maxVolume)
        require(snoozeMinutes > 0 && maxSnoozes >= 0)
    }

    fun gain(playedMs: Long): Float {
        if (!rampEnabled) return maxVolume / 100f
        val progress = (playedMs / (1000f * rampDurationSec)).coerceIn(0f, 1f)
        return (initialVolume + (maxVolume - initialVolume) * progress) / 100f
    }
}
