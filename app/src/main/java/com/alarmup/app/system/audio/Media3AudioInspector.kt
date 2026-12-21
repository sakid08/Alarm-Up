package com.alarmup.app.system.audio

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import kotlinx.coroutines.android.asCoroutineDispatcher
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import com.alarmup.app.di.*
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.model.*
import com.alarmup.app.system.storage.PrivateSoundFileStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.*
import javax.inject.Inject
import kotlinx.coroutines.*

class Media3AudioInspector @Inject constructor(
    @ApplicationContext private val context: Context,
    private val files: PrivateSoundFileStore,

    @IoDispatcher private val io: CoroutineDispatcher,
) : AudioInspector {
    companion object {
        // First cold MP3 inspection took ~10 s on the loaded API 36.1 emulator.
        const val PREPARE_TIMEOUT_MS = 15_000L
    }

    override suspend fun inspect(uuid: String): AudioInfo {
        val file = files.staged(uuid)
        val format = withContext(io) { detect(file) }
        // ExoPlayer.release() may wait for codecs. Keep that wait off the alarm's main looper.
        return withContext(io) {
            val thread = HandlerThread("SoundInspection").apply { start() }
            try {
                withContext(Handler(thread.looper).asCoroutineDispatcher()) {
                    withTimeoutOrNull(PREPARE_TIMEOUT_MS) { prepare(file, format) }
                        ?: throw SoundFailure(SoundError.TIMEOUT)
                }
            } catch (e: CancellationException) { throw e }
            catch (e: SoundFailure) { throw e }
            catch (e: Exception) { throw SoundFailure(SoundError.PREPARE, e) }
            finally { thread.quitSafely() }
        }
    }

    private suspend fun prepare(file: File, format: SoundFormat): AudioInfo {
        val ready = CompletableDeferred<AudioInfo>()
        val player = ExoPlayer.Builder(context).build()
        try {
            player.setAudioAttributes(AudioAttributes.DEFAULT, false)
            player.playWhenReady = false
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true).build()
            player.addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    val reason = when (error.errorCode) {
                        in 4000..4999 -> SoundError.INCOMPATIBLE
                        in 2000..2999 -> SoundError.READ
                        else -> SoundError.PREPARE
                    }
                    ready.completeExceptionally(SoundFailure(reason, error))
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState != Player.STATE_READY && playbackState != Player.STATE_ENDED) return
                    val tracks = player.currentTracks
                    val duration = player.duration
                    val audio = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                    val reason = when {
                        tracks.containsType(C.TRACK_TYPE_VIDEO) -> SoundError.VIDEO
                        audio.none { it.isSupported && it.isSelected } -> SoundError.INCOMPATIBLE
                        format == SoundFormat.MP3 && audio.none {
                            it.getTrackFormat(0).sampleMimeType == MimeTypes.AUDIO_MPEG
                        } -> SoundError.FORMAT
                        duration <= 0 || duration == C.TIME_UNSET -> SoundError.DURATION
                        else -> null
                    }
                    if (reason == null) ready.complete(AudioInfo(format, duration))
                    else ready.completeExceptionally(SoundFailure(reason))
                }
            })
            player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            player.prepare()
            return ready.await()
        } finally {
            player.release()
        }
    }

    // Skip ID3 by offset, without allocating memory proportional to the tag size.
    private fun detect(file: File): SoundFormat = RandomAccessFile(file, "r").use { input ->
        val header = ByteArray(12)
        fun tag(offset: Int = 0) = String(header, offset, 4, Charsets.ISO_8859_1)
        if (input.length() < header.size) throw SoundFailure(SoundError.FORMAT)
        input.readFully(header)
        if (tag().startsWith("ID3")) {
            var length = 0
            for (i in 6..9) {
                if (header[i] < 0) throw SoundFailure(SoundError.FORMAT)
                length = (length shl 7) or header[i].toInt()
            }
            val offset = 10L + length + if (header[5].toInt() and 16 != 0) 10 else 0
            if (offset + header.size > input.length()) throw SoundFailure(SoundError.FORMAT)
            input.seek(offset)
            input.readFully(header)
        }
        when {
            tag() == "RIFF" && tag(8) == "WAVE" -> SoundFormat.WAV
            tag() == "OggS" -> SoundFormat.OGG
            tag() == "fLaC" -> SoundFormat.FLAC
            tag(4) == "ftyp" && tag(8) in setOf("M4A ", "isom", "mp41", "mp42", "iso2") -> SoundFormat.M4A
            header[0].toInt() == -1 && (header[1].toInt() and 0xe6) == 0xe2 -> SoundFormat.MP3
            else -> throw SoundFailure(SoundError.FORMAT)
        }
    }
}
