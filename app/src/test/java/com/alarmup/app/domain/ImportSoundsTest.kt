package com.alarmup.app.domain

import com.alarmup.app.data.repository.inspectWhenIdle
import com.alarmup.app.domain.gateway.AudioInspector
import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.repository.SoundRepository
import com.alarmup.app.domain.usecase.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ImportSoundsTest {
    private class Library : SoundRepository {
        val seen = mutableListOf<String>()
        override fun observe() = flowOf(emptyList<Sound>())
        override suspend fun toggleFavorite(id: Long) = error("unexpected favorite")
        override suspend fun delete(id: Long) = error("unexpected delete")
        override suspend fun rename(id: Long, name: String) = error("unexpected rename")
        override suspend fun recover() = error("unexpected recovery")
        override suspend fun import(document: SoundDocument, progress: (String, Long?, Long) -> Unit) {
            seen.add(document.reference)
            progress(document.reference, null, 1)
            when (document.reference) {
                "bad" -> throw SoundFailure(SoundError.FORMAT)
                "full" -> throw SoundFailure(SoundError.SPACE)
                "cancel" -> throw CancellationException()
            }
        }
    }

    @Test fun partialAndFatalErrors() = runTest {
        val library = Library()
        val input = listOf("a", "bad", "a", "full", "b")
        var state = ImportProgress(0)
        ImportSounds(library, AlarmPriority())(input.map { SoundDocument(it, it) }) { state = it }
        assertEquals(input.take(4), library.seen)
        assertEquals(2, state.accepted)
        assertEquals(listOf("bad", "full"), state.issues.map { it.name })
    }

    @Test fun cancellationIsNotAFailure() = runTest {
        val library = Library()
        var state = ImportProgress(0)
        try {
            ImportSounds(library, AlarmPriority())(listOf("a", "cancel", "b").map { SoundDocument(it, it) }) { state = it }
            fail()
        } catch (_: CancellationException) {
            assertEquals(1, state.accepted)
            assertTrue(state.issues.isEmpty())
            assertEquals(2, library.seen.size)
        }
    }

    @Test fun alarmCancelsInspectionAndDefersRetry() = runTest {
        val alarm = ActiveAlarm(AlarmTrigger(1, 1, 42), "test")
        val active = MutableStateFlow<ActiveAlarm?>(alarm)
        var count = 0
        var released = 0
        val inspector = object : AudioInspector {
            override suspend fun inspect(uuid: String): AudioInfo {
                try {
                    if (++count == 1) awaitCancellation()
                    return AudioInfo(SoundFormat.WAV, 100)
                } finally { released++ }
            }
        }
        val priority = AlarmPriority()
        val job = async { inspectWhenIdle(active, inspector, "sound", priority) }
        runCurrent()
        assertEquals(0, count)
        active.value = null
        runCurrent()
        val pending = priority.delivery()
        runCurrent()
        assertEquals(1, released)
        assertFalse(job.isCompleted)
        priority.release(pending)
        assertEquals(100L, job.await().durationMs)
        assertEquals(2, released)
    }
}
