package com.alarmup.app.system.playback

import android.content.Context
import androidx.core.net.toUri
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import com.alarmup.app.R
import com.alarmup.app.domain.gateway.*
import java.io.File
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class Media3AudioPlayer @Inject constructor(@ApplicationContext private val context: Context, private val time: PlaybackTime) : AudioPlayer {
    private var player: ExoPlayer? = null
    override var volume = 1f
        set(value) {
            field = value.coerceIn(0f, 1f)
            player?.volume = field
        }
    override fun play(tone: Tone, loop: Boolean, event: (PlaybackEvent) -> Unit) {
        check(player == null)
        val uri = when (tone) {
            Tone.Bundled -> "android.resource://${context.packageName}/${R.raw.default_alarm}".toUri()
            Tone.System -> android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI
            is Tone.Private -> {
                require(tone.name.isNotBlank() && File(tone.name).name == tone.name && tone.name != "..")
                File(context.filesDir, "sounds/${tone.name}").toUri()
            }
        }
        time.mark("buildPlayer")
        val exo = ExoPlayer.Builder(context).build()
        player = exo
        exo.setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_ALARM)
            .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION).build(), false)
        exo.volume = volume
        exo.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        exo.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) = event(PlaybackEvent.ERROR)
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) time.mark("playing")
                event(if (isPlaying) PlaybackEvent.PLAYING else PlaybackEvent.PAUSED)
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) event(PlaybackEvent.ENDED)
            }
        })
        exo.setMediaItem(MediaItem.fromUri(uri))
        time.mark("prepare")
        exo.prepare()
        exo.play()
    }
    override fun stop() { player?.stop() }
    override fun pause() { player?.pause() }
    override fun resume() { player?.play() }
    override fun close() {
        val old = player
        player = null
        old?.release()
    }
}
