package com.alarmup.app.system.playback

import android.content.Context
import androidx.core.net.toUri
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import com.alarmup.app.R
import com.alarmup.app.domain.gateway.AudioPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class Media3AudioPlayer @Inject constructor(@ApplicationContext private val context: Context) : AudioPlayer {
    private var player: ExoPlayer? = null
    override var volume = 1f
        set(value) {
            field = value.coerceIn(0f, 1f)
            player?.volume = field
        }
    override fun play(fileName: String?, loop: Boolean, onError: (Throwable) -> Unit) {
        require(fileName == null)
        check(player == null)
        val tone = "android.resource://${context.packageName}/${R.raw.default_alarm}".toUri()
        val exo = ExoPlayer.Builder(context).build()
        player = exo
        exo.setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_ALARM)
            .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION).build(), false)
        exo.volume = volume
        exo.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        exo.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) = onError(error)
        })
        exo.setMediaItem(MediaItem.fromUri(tone))
        exo.prepare()
        exo.play()
    }
    override fun stop() { player?.stop() }
    override fun pause() { player?.pause() }
    override fun resume() { player?.play() }
    override fun close() {
        player?.release()
        player = null
    }
}
