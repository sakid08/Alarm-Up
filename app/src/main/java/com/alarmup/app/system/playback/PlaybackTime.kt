package com.alarmup.app.system.playback

import android.os.SystemClock
import android.util.Log
import com.alarmup.app.BuildConfig
import javax.inject.Inject

fun interface PlaybackTime {
    fun elapsed(): Long
    fun mark(stage: String) {}
}

class AndroidPlaybackTime @Inject constructor() : PlaybackTime {
    override fun elapsed() = SystemClock.elapsedRealtime()
    override fun mark(stage: String) {
        if (BuildConfig.DEBUG) Log.d("AlarmTiming", "elapsedMs=${elapsed()} $stage")
    }
}
