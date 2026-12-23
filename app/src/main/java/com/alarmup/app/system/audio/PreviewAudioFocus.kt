package com.alarmup.app.system.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class PreviewAudioFocus @Inject constructor(@ApplicationContext context: Context) {
    private val manager = context.getSystemService(AudioManager::class.java)
    private var owner: AudioFocusRequest? = null

    fun acquire(handler: Handler, lost: () -> Unit): Boolean {
        check(owner == null)
        lateinit var request: AudioFocusRequest
        request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener({ change ->
                if (owner === request && change < 0) lost()
            }, handler)
            .build()
        if (manager.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
        owner = request
        return true
    }

    fun abandon() {
        val previous = owner ?: return
        owner = null
        manager.abandonAudioFocusRequest(previous)
    }
}
