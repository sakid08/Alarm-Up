package com.alarmup.app.system.playback

import android.content.Context
import android.media.*
import com.alarmup.app.domain.gateway.*
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

internal val alarmAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()

class AndroidAudioFocus @Inject constructor(@ApplicationContext context: Context) : AudioFocus {
    private val manager = context.getSystemService(AudioManager::class.java)
    private var request: AudioFocusRequest? = null
    override fun muted() = manager.getStreamVolume(AudioManager.STREAM_ALARM) == 0
    override fun request(change: (Focus) -> Unit): Boolean {
        val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(alarmAttributes)
            .setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener { code ->
                change(when {
                    code == AudioManager.AUDIOFOCUS_LOSS -> Focus.LOSS
                    manager.mode in listOf(AudioManager.MODE_IN_CALL, AudioManager.MODE_RINGTONE) -> Focus.CALL
                    code == AudioManager.AUDIOFOCUS_GAIN -> Focus.GAIN
                    else -> Focus.TRANSIENT
                })
            }.build()
        request = focus
        return manager.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }
    override fun abandon() {
        val previous = request ?: return
        request = null
        manager.abandonAudioFocusRequest(previous)
    }
}
