package com.alarmup.app.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import com.alarmup.app.data.local.db.AlarmUpDatabase
import com.alarmup.app.data.local.db.entity.*
import com.alarmup.app.domain.model.*
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AlarmUpDatabaseTest {
    private lateinit var db: AlarmUpDatabase
    private val alarm = AlarmEntity(
        uuid = "alarm", label = "Trabajo", hour = 7, minute = 30, repeatType = RepeatType.WEEKLY,
        daysMask = 31, enabled = true, soundMode = SoundMode.SINGLE, loop = true,
        maxPlaySeconds = 120, initialVolume = 20, maxVolume = 100, rampEnabled = false,
        rampDurationSec = 30, vibrationEnabled = true, snoozeMinutes = 10, maxSnoozes = 3,
        createdAt = 1, updatedAt = 1,
    )

    @Before fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AlarmUpDatabase::class.java).build()
    }
    @After fun close() = db.close()

    @Test fun alarmRoundTripAndUniqueUuid() = runTest {
        val dao = db.alarmDao()
        val id = dao.insert(alarm)
        assertEquals(alarm.copy(id = id), dao.find(id))
        val edited = alarm.copy(id = id, label = "Otro")
        dao.update(edited)
        assertEquals(edited, dao.find(id))
        try {
            dao.insert(alarm)
            fail("Duplicate UUID")
        } catch (_: SQLiteConstraintException) {
            assertEquals(edited, dao.find(id))
        }
    }

    @Test fun soundAndPatternForeignKeys() = runTest {
        val sound = SoundEntity(0, "s", "Aurora", "s.wav", "wav", 500, 1200, false, 1)
        val sid = db.soundDao().insert(sound)
        val pattern = VibrationPatternEntity(0, "v", "Pulso", "[]", 1, false, 1)
        val pid = db.vibrationPatternDao().insert(pattern)
        assertEquals(sound.copy(id = sid), db.soundDao().find(sid))
        assertEquals(pattern.copy(id = pid), db.vibrationPatternDao().find(pid))
        val id = db.alarmDao().insert(alarm.copy(singleSoundId = sid, lastPlayedSoundId = sid, vibrationPatternId = pid))
        val links = db.alarmSoundDao()
        links.insert(AlarmSoundCrossRef(id, sid))
        assertEquals(listOf(sid), links.soundIds(id))
        db.soundDao().delete(sid)
        db.vibrationPatternDao().delete(pid)
        assertTrue(links.soundIds(id).isEmpty())
        assertEquals(alarm.copy(id = id), db.alarmDao().find(id))
    }

    @Test fun occurrenceReplacementAndCascade() = runTest {
        val id = db.alarmDao().insert(alarm)
        val dao = db.alarmOccurrenceDao()
        val first = AlarmOccurrenceEntity(id, TriggerKind.REGULAR, 0, 100, OccurrenceState.PENDING, "UTC")
        dao.replacePending(first)
        val second = first.copy(revision = 1, scheduledFor = 200)
        dao.replacePending(second)
        dao.replacePending(first.copy(kind = TriggerKind.SNOOZE))
        assertFalse(dao.claim(first))
        assertEquals(listOf(second), dao.pendingAt(200))
        assertTrue(dao.claim(second))
        assertFalse(dao.claim(second))
        assertTrue(dao.finish(second))
        dao.replacePending(second.copy(scheduledFor = 300))
        assertEquals(3, dao.byAlarm(id).size)
        db.alarmDao().delete(id)
        assertTrue(dao.byAlarm(id).isEmpty())
    }

    @Test fun historyRetainsLatestAndSurvivesDeletion() = runTest {
        val id = db.alarmDao().insert(alarm)
        val dao = db.alarmHistoryDao()
        db.withTransaction {
            repeat(501) {
                dao.insert(AlarmHistoryEntity(alarmId = id, alarmLabelSnapshot = alarm.label,
                    eventType = HistoryEventType.TRIGGERED, scheduledFor = null, occurredAt = it.toLong(),
                    kind = TriggerKind.REGULAR, revision = 0))
            }
        }
        db.alarmDao().delete(id)
        val events = dao.latest()
        assertEquals(500, events.size)
        assertEquals(1L, events.last().occurredAt)
        assertTrue(events.all { it.alarmId == null && it.alarmLabelSnapshot == alarm.label })
    }
}
