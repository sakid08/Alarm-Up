package com.alarmup.app.system.audio

import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import androidx.core.net.toUri
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import com.alarmup.app.di.IoDispatcher
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.model.*
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Provider
import kotlinx.coroutines.*
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.flow.Flow

class Media3SoundPreviewPlayer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val focusFactory: Provider<PreviewAudioFocus>,
    @IoDispatcher private val io: CoroutineDispatcher,
) : SoundPreviewPlayer {
    override suspend fun session(block: suspend PreviewSession.() -> Unit) = withContext(io) {
        val thread = HandlerThread("SoundPreview").apply { start() }
        try {
            val handler = Handler(thread.looper)
            withContext(handler.asCoroutineDispatcher()) {
                block(PreviewSession { name, valid, paused, playing ->
                    play(handler, name, valid, paused, playing)
                })
            }
        } finally {
            thread.quitSafely()
        }
    }

    private suspend fun play(
        handler: Handler, name: String, valid: () -> Boolean,
        paused: Flow<Boolean>, playing: () -> Unit,
    ) = coroutineScope {
        require(File(name).name == name && name != ".." && name.isNotBlank())
        val file = File(context.filesDir, "sounds/$name")
        if (!file.isFile) throw SoundFailure(SoundError.MISSING)
        if (!valid()) return@coroutineScope
        val ready = CompletableDeferred<Unit>()
        val done = CompletableDeferred<Unit>()
        val focus = focusFactory.get()
        // The builder inherits the current HandlerThread looper, as in the audio inspector.
        val player = ExoPlayer.Builder(context).build()
        try {
            check(player.applicationLooper === handler.looper)
            player.setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), false)
            player.repeatMode = Player.REPEAT_MODE_OFF
            player.addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    val failure = SoundFailure(SoundError.PREPARE, error)
                    ready.completeExceptionally(failure)
                    done.completeExceptionally(failure)
                }
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying && valid() && !done.isCompleted) playing()
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) ready.complete(Unit)
                    if (playbackState == Player.STATE_ENDED) {
                        done.complete(Unit)
                        ready.complete(Unit)
                    }
                }
            })
            player.setMediaItem(MediaItem.fromUri(file.toUri()))
            player.prepare()
            withTimeoutOrNull(Media3AudioInspector.PREPARE_TIMEOUT_MS) { ready.await() }
                ?: throw SoundFailure(SoundError.TIMEOUT)
            val controls = launch {
                paused.collect { pause ->
                    if (!valid() || done.isCompleted) return@collect
                    if (pause) {
                        player.pause()
                        focus.abandon()
                    } else {
                        val granted = focus.acquire(handler) { done.complete(Unit) }
                        if (!granted) throw SoundFailure(SoundError.FOCUS)
                        if (valid() && !done.isCompleted) player.play() else done.complete(Unit)
                    }
                }
            }
            try { done.await() } finally { controls.cancel() }
        } finally {
            try { player.release() } finally { focus.abandon() }
        }
    }
}
