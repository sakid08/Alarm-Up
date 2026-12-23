package com.alarmup.app.system

import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.model.*
import com.alarmup.app.system.playback.AlarmPlaybackManager
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PlaybackTest : AudioPlayer, AudioFocus, VibratorGateway {
    override var volume = 0f
    var granted = true
    var held = false
    var running = false
    var vibrating = false
    var amplitude = 0
    var closed = 0
    lateinit var focus: (Focus) -> Unit
    lateinit var event: (PlaybackEvent) -> Unit
    val tones = mutableListOf<Tone>()
    val endings = mutableListOf<HistoryReason>()

    override fun play(tone: Tone, loop: Boolean, event: (PlaybackEvent) -> Unit) {
        assertFalse(running)
        tones.add(tone)
        this.event = event
        resume()
    }
    override fun stop() { running = false }
    override fun close() { closed++; stop() }
    override fun pause() { stop(); event(PlaybackEvent.PAUSED) }
    override fun resume() { running = true; event(PlaybackEvent.PLAYING) }
    override fun muted() = false
    override fun request(change: (Focus) -> Unit): Boolean {
        focus = change
        held = granted
        return granted
    }
    override fun abandon() { held = false }
    override fun cancel() { vibrating = false }
    override fun hasAmplitudeControl() = true
    override fun vibrate(timings: LongArray, amplitudes: IntArray?, repeatIndex: Int) {
        assertArrayEquals(longArrayOf(0, 500, 250, 500, 750), timings)
        assertEquals(0, repeatIndex)
        amplitude = amplitudes!![1]
        vibrating = true
    }
    private val priority = com.alarmup.app.domain.usecase.AlarmPriority()

    @Test fun sessionOutlivesDeliveryAndReleaseIsIdempotent() = runTest {
        val delivery = priority.delivery()
        val manager = begin(PlaybackConfig())
        priority.release(delivery)
        assertNull(priority.admit())
        manager.release()
        manager.release()
        assertNotNull(priority.admit())
    }

    private fun TestScope.begin(config: PlaybackConfig): AlarmPlaybackManager {
        val manager = AlarmPlaybackManager(this@PlaybackTest, this@PlaybackTest, this@PlaybackTest,
            priority) {
            testScheduler.currentTime
        }
        manager.start(ActiveAlarm(AlarmTrigger(1, 1, 1000), "", config), this) { _, reason ->
            endings.add(reason)
        }
        return manager
    }

    @Test fun rampFreezesButExpiryContinuesDuringCall() = runTest {
        val manager = begin(PlaybackConfig(maxPlaySeconds = 12, rampEnabled = true, rampDurationSec = 10))
        assertEquals(170, amplitude)
        advanceTimeBy(5000)
        runCurrent()
        assertEquals(.6f, volume, .001f)
        focus(Focus.TRANSIENT)
        assertTrue(running)
        focus(Focus.CALL)
        advanceTimeBy(5000)
        assertFalse(running)
        focus(Focus.GAIN)
        runCurrent()
        assertEquals(.6f, volume, .001f)
        advanceTimeBy(1000)
        runCurrent()
        assertEquals(.68f, volume, .001f)
        focus(Focus.CALL)
        advanceTimeBy(1000)
        runCurrent()
        focus(Focus.GAIN)
        assertFalse(running)
        assertEquals(HistoryReason.AUTO_EXPIRED, endings.single())
        manager.release()
        assertFalse(held || vibrating || running)
    }

    @Test fun boundedFallbackAndLateCallbacks() = runTest {
        val manager = begin(PlaybackConfig(maxPlaySeconds = 3, fileName = "missing.wav"))
        val stale = event
        advanceTimeBy(2000)
        event(PlaybackEvent.ERROR)
        stale(PlaybackEvent.ERROR)
        assertEquals(Tone.Bundled, tones.last())
        event(PlaybackEvent.ERROR)
        event(PlaybackEvent.ERROR)
        assertEquals(listOf(Tone.Private("missing.wav"), Tone.Bundled, Tone.System), tones)
        assertTrue(vibrating && manager.active.value!!.audioError)
        advanceTimeBy(1000)
        runCurrent()
        assertEquals(HistoryReason.AUTO_EXPIRED, endings.single())
        manager.release()
        stale(PlaybackEvent.PLAYING)
        focus(Focus.GAIN)
        assertFalse(held || vibrating || running)
    }

    @Test fun deniedFocusRetryNaturalEndAndCleanup() = runTest {
        granted = false
        val manager = begin(PlaybackConfig(loop = false, intensity = VibrationIntensity.OFF))
        assertFalse(running || vibrating)
        granted = true
        advanceTimeBy(2000)
        runCurrent()
        assertTrue(running)
        event(PlaybackEvent.ENDED)
        event(PlaybackEvent.ENDED)
        manager.release()
        manager.release()
        assertEquals(HistoryReason.PLAYBACK_COMPLETED, endings.single())
        assertEquals(1, closed)
        assertFalse(running || held)
    }
}
