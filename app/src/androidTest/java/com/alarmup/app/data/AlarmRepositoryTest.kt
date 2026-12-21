package com.alarmup.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.alarmup.app.data.local.db.AlarmUpDatabase
import com.alarmup.app.data.repository.AlarmRepositoryImpl
import com.alarmup.app.domain.model.*
import java.time.*
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AlarmRepositoryTest {
    @Test fun reservationSurvivesReopenAndCommitKeepsRegular() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "alarm-test-${UUID.randomUUID()}.db"
        fun open() = Room.databaseBuilder(context, AlarmUpDatabase::class.java, name).build()
        val clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)
        var db = open()
        try {
            val t = AlarmRepositoryImpl(db, clock).transaction {
                val draft = AlarmDraft(LocalTime.NOON, days = 127)
                val id = insert(draft, AppPreferences())
                persist(Alarm(id, draft, true, 2, next = 2000), "UTC", true)
                val snooze = AlarmTrigger(id, 2, 2000, TriggerKind.SNOOZE)
                reserve(snooze, "UTC")
                snooze
            }
            db.close()
            db = open()
            AlarmRepositoryImpl(db, clock).transaction {
                assertEquals(t, reservations().single())
                assertEquals(TriggerKind.REGULAR, due(t.at).single().kind)
                writeSnooze(get(t.id)!!.copy(snoozeRevision = t.revision, snoozeUntil = t.at, snoozesUsed = 1), "UTC")
                assertTrue(reservations().isEmpty())
                assertEquals(2, due(t.at).size)
                assertTrue(claim(t))
                assertFalse(claim(t))
                record(ActiveAlarm(t, "", audioError = true), HistoryEventType.TRIGGERED)
                record(ActiveAlarm(t, "", audioError = true), HistoryEventType.STOPPED)
                assertEquals(HistoryReason.PLAYBACK_ERROR, db.alarmHistoryDao().latest().last().reason)
                assertEquals(TriggerKind.REGULAR, due(t.at).single().kind)
            }
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun scheduleSurvivesReopenAndLateDeliveryCannotClaimAfterDelete() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "alarm-test-${UUID.randomUUID()}.db"
        val clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)
        fun open() = Room.databaseBuilder(context, AlarmUpDatabase::class.java, name).build()
        val draft = AlarmDraft(LocalTime.NOON, "Test", days = 127)
        var db = open()
        try {
            val first = AlarmRepositoryImpl(db, clock)
            val id = first.transaction {
                val id = insert(draft, AppPreferences())
                persist(Alarm(id, draft, true, 1, next = 1000), "UTC", true)
                id
            }
            db.close()
            db = open()
            val second = AlarmRepositoryImpl(db, clock)
            second.transaction {
                assertEquals(draft, get(id)?.draft)
                val trigger = AlarmTrigger(id, 1, 1000)
                assertEquals(trigger, pending(id)?.first)
                assertTrue(claim(trigger))
                assertFalse(claim(trigger))
                val active = ActiveAlarm(trigger, draft.label)
                record(active, HistoryEventType.TRIGGERED)
                record(active, HistoryEventType.STOPPED)
                val copy = insert(draft, AppPreferences(), id)
                assertNotEquals(db.alarmDao().find(id)?.uuid, db.alarmDao().find(copy)?.uuid)
                assertFalse(requireNotNull(get(copy)).enabled)
                assertNull(pending(copy))
                delete(id)
                assertFalse(claim(trigger))
                val events = db.alarmHistoryDao().latest()
                assertEquals(2, events.size)
                assertTrue(events.all { it.alarmId == null && it.alarmLabelSnapshot == draft.label })
            }
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }
}
