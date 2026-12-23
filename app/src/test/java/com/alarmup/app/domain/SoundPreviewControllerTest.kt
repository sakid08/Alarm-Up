package com.alarmup.app.domain

import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.usecase.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SoundPreviewControllerTest {
    private val gate = AlarmPriority()
    private var opened = 0
    private var closed = 0
    private var released = 0
    private val callbacks = mutableListOf<() -> Unit>()
    private val pauses = mutableListOf<Boolean>()
    private val finish = CompletableDeferred<Unit>()
    private val player = SoundPreviewPlayer { session ->
        opened++
        try {
            session(PreviewSession { name, valid, paused, playing ->
                check(valid())
                if (name == "4") throw SoundFailure(SoundError.FOCUS)
                callbacks += playing
                try {
                    coroutineScope {
                        val controls = launch { paused.collect { pauses += it } }
                        finish.await()
                        controls.cancel()
                    }
                } finally { released++ }
            })
        } finally { closed++ }
    }

    private fun TestScope.controller() = SoundPreviewController(gate, PreviewSource { it.toString() },
        player, StandardTestDispatcher(testScheduler))

    @Test fun staleCallbacksCannotStartReplacementOrResumeAfterAlarm() = runTest {
        val c = controller()
        c.toggle(backgroundScope, 1)
        runCurrent()
        c.toggle(backgroundScope, 2)
        runCurrent()
        callbacks.first()()
        assertEquals(SoundPreviewState(2, PreviewPhase.PREPARING), c.state.first())
        callbacks.last()()
        assertEquals(PreviewPhase.PLAYING, c.state.first()?.phase)
        val ticket = gate.reserve()
        gate.release(ticket)
        runCurrent()
        callbacks.last()()
        assertNull(c.id)
        assertEquals(2, released)
        c.leave()
        runCurrent()
        assertEquals(1, opened)
        assertEquals(1, closed)
    }

    @Test fun pauseAndManualResumeReusePlayerAndEndOnce() = runTest {
        val c = controller()
        c.toggle(backgroundScope, 1)
        runCurrent()
        callbacks.single()()
        c.toggle(backgroundScope, 1)
        runCurrent()
        callbacks.single()()
        assertEquals(PreviewPhase.PAUSED, c.state.first()?.phase)
        c.toggle(backgroundScope, 1)
        runCurrent()
        assertEquals(listOf(false, true, false), pauses)
        finish.complete(Unit)
        runCurrent()
        assertNull(c.id)
        assertEquals(1, released)
        c.leave()
    }

    @Test fun rapidPauseResumeIsNotConflated() = runTest {
        val c = controller()
        c.toggle(backgroundScope, 1)
        runCurrent()
        callbacks.single()()
        c.toggle(backgroundScope, 1)
        c.toggle(backgroundScope, 1)
        runCurrent()
        assertEquals(listOf(false, true, false), pauses)
        c.leave()
    }

    @Test fun alarmBeforeDispatchAndDeniedFocusCannotLeaveOwner() = runTest {
        val c = controller()
        c.toggle(backgroundScope, 1)
        val ticket = gate.reserve()
        runCurrent()
        assertTrue(callbacks.isEmpty())
        c.toggle(backgroundScope, 2)
        assertNull(c.id)
        gate.release(ticket)
        val error = async(start = CoroutineStart.UNDISPATCHED) { c.errors.first() }
        c.toggle(backgroundScope, 4)
        runCurrent()
        assertEquals(SoundError.FOCUS, error.await())
        assertNull(c.id)
        c.leave()
        runCurrent()
        assertEquals(opened, closed)
    }

    @Test fun importCancelsPreparationAndNoAutomaticRestartOnExit() = runTest {
        val c = controller()
        c.toggle(backgroundScope, 1)
        runCurrent()
        gate.importing {
            assertEquals(1, released)
            c.toggle(backgroundScope, 2)
            assertNull(gate.admit())
        }
        runCurrent()
        assertNull(c.id)
        c.toggle(backgroundScope, 3)
        runCurrent()
        c.leave()
        runCurrent()
        assertEquals(2, released)
        assertEquals(1, closed)
    }
}
