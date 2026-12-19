package com.alarmup.app.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.alarmup.app.R

enum class AppDestination(@StringRes val title: Int, @DrawableRes val icon: Int, val phase: Int) {
    Home(R.string.alarms, R.drawable.ic_schedule, 2),
    Sounds(R.string.sounds, R.drawable.ic_musicnote, 5),
    Vibration(R.string.vibration, R.drawable.ic_graphiceq, 5),
    History(R.string.history, R.drawable.ic_history, 7),
    Settings(R.string.settings, R.drawable.ic_settings, 6),
    AlarmDefaults(R.string.defaults, R.drawable.ic_schedule, 6),
    VibrationIntensity(R.string.intensity, R.drawable.ic_graphiceq, 5),
    Appearance(R.string.appearance, R.drawable.ic_palette, 6),
    Permissions(R.string.permissions, R.drawable.ic_lock, 4),
    Backup(R.string.backup, R.drawable.ic_backup, 7);

    companion object {
        val tabs = listOf(Home, Sounds, Vibration, History, Settings)
        val settings = listOf(AlarmDefaults, VibrationIntensity, Appearance, Permissions, Backup)
    }
}
