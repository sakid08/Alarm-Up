package com.alarmup.app.system.playback

import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.gateway.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

@Singleton
class AlarmPlaybackManager @Inject constructor(
    private val player: AudioPlayer,
    private val focus: AudioFocus,
    private val vibrator: VibratorGateway,
    private val priority: com.alarmup.app.domain.usecase.AlarmPriority,
    private val time: PlaybackTime,
) {
    private val current = MutableStateFlow<ActiveAlarm?>(null)
    val active = current.asStateFlow()
    private var owner: Session? = null
    fun mark(stage: String) = time.mark(stage)
    fun winner(group: List<ActiveAlarm>) = group.minWith(compareBy({ it.trigger.id }, { it.trigger.kind }))
    fun expired() = owner?.expired() != false
    fun snoozeFailed() { current.value = current.value?.copy(snoozeError = true) }

    fun start(session: ActiveAlarm, scope: CoroutineScope, end: (String, HistoryReason) -> Unit) {
        check(owner == null)
        val run = Session(session, scope, end)
        owner = run
        current.value = session
        try {
            run.start()
        } catch (failure: Throwable) {
            release()
            throw failure
        }
    }

    fun release() {
        val previous = owner ?: return
        owner = null
        try {
            previous.release()
        } finally {
            current.value = null
            priority.release(previous.reservation)
        }
    }

    private inner class Session(
        val alarm: ActiveAlarm, parent: CoroutineScope, val end: (String, HistoryReason) -> Unit,
    ) {
        val config = alarm.config
        val scope = CoroutineScope(parent.coroutineContext + SupervisorJob(parent.coroutineContext[Job]))
        val deadline = time.elapsed() + config.maxPlaySeconds * 1000L
        val sources = ArrayDeque(buildList {
            config.fileName?.let { add(Tone.Private(it)) }
            add(Tone.Bundled)
            add(Tone.System)
        })
        var attempt = 0
        var focusAttempt = 0
        var paused = false
        var playingSince: Long? = null
        var played = 0L
        var ending = false
        var loaded = false
        var vibrating = false
        val reservation = priority.reserve()

        fun expired() = time.elapsed() >= deadline
        fun valid(): Boolean {
            if (owner !== this || ending) return false
            if (!expired()) return true
            finish(HistoryReason.AUTO_EXPIRED)
            return false
        }
        fun finish(reason: HistoryReason) {
            if (ending || owner !== this) return
            ending = true
            end(alarm.trigger.key, reason)
        }
        fun warn() { current.value = current.value?.copy(audioError = true) }

        fun start() {
            scope.launch {
                delay((deadline - time.elapsed()).coerceAtLeast(0))
                if (valid()) finish(HistoryReason.AUTO_EXPIRED)
            }
            val amplitude = when (config.intensity) {
                VibrationIntensity.OFF -> 0
                VibrationIntensity.LOW -> 85
                VibrationIntensity.NORMAL -> 170
                VibrationIntensity.HIGH -> 255
            }
            if (config.vibrationEnabled && amplitude > 0) runCatching {
                val control = vibrator.hasAmplitudeControl()
                if (!control) current.value = current.value?.copy(singleIntensity = true)
                vibrating = true
                vibrator.vibrate(longArrayOf(0, 500, 250, 500, 750),
                    if (control) intArrayOf(0, amplitude, 0, amplitude, 0) else null, 0)
            }.onFailure { warn() }
            if (config.soundId != null && config.fileName == null) warn()
            if (config.rampEnabled) scope.launch {
                while (valid() && played < config.rampDurationSec * 1000L) {
                    delay(100)
                    if (valid() && playingSince != null) {
                        player.volume = config.gain(effective())
                        if (effective() >= config.rampDurationSec * 1000L) break
                    }
                }
            }
            requestFocus()
        }

        fun requestFocus() {
            val token = ++focusAttempt
            val granted = runCatching {
                focus.request { change ->
                    if (token == focusAttempt && valid()) when (change) {
                        Focus.TRANSIENT -> Unit
                        Focus.CALL -> { paused = true; freeze(); if (loaded) player.pause() }
                        Focus.GAIN -> if (paused) {
                            paused = false
                            if (loaded) player.resume() else next()
                        }
                        Focus.LOSS -> {
                            paused = true
                            freeze()
                            if (loaded) player.pause()
                            warn()
                            retryFocus()
                        }
                    }
                }
            }.getOrDefault(false)
            if (token != focusAttempt || !valid()) return
            if (granted) {
                paused = false
                if (loaded) player.resume() else next()
            } else {
                warn()
                retryFocus()
            }
        }

        fun retryFocus() {
            focusAttempt++
            runCatching { focus.abandon() }
            scope.launch { delay(2000); if (valid()) requestFocus() }
        }

        fun effective() = played + (playingSince?.let { time.elapsed() - it } ?: 0L)
        fun freeze() {
            played = effective()
            playingSince = null
        }

        fun next() {
            if (!valid() || paused) return
            val tone = sources.removeFirstOrNull() ?: return
            val token = ++attempt
            loaded = true
            try {
                player.volume = config.gain(effective())
                player.play(tone, config.loop) { event ->
                    if (token == attempt && valid()) when (event) {
                        PlaybackEvent.ERROR -> failed()
                        PlaybackEvent.ENDED -> finish(HistoryReason.PLAYBACK_COMPLETED)
                        PlaybackEvent.PLAYING -> if (!paused && playingSince == null) playingSince = time.elapsed()
                        PlaybackEvent.PAUSED -> freeze()
                    }
                }
            } catch (_: Exception) {
                if (token == attempt) failed()
            }
        }

        fun failed() {
            attempt++
            freeze()
            warn()
            loaded = false
            runCatching { player.close() }
            next()
        }

        fun release() {
            scope.cancel()
            runCatching { player.close() }
            if (vibrating) runCatching { vibrator.cancel() }
            runCatching { focus.abandon() }
        }
    }
}
