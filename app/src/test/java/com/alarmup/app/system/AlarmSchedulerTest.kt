package com.alarmup.app.system

import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.repository.AlarmRepository
import com.alarmup.app.domain.time.*
import java.time.*
import javax.inject.Inject
import javax.inject.Singleton
import com.alarmup.app.domain.repository.PreferencesRepository
import com.alarmup.app.domain.usecase.DeleteAlarm
import com.alarmup.app.system.playback.AlarmPlaybackManager
import com.alarmup.app.system.scheduler.AlarmScheduler
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

private class Store : AlarmRepository {
    val rows = mutableMapOf<Long, Alarm>()
    val pending = mutableMapOf<Long, Pair<AlarmTrigger, String>>()
    val claimed = mutableMapOf<AlarmTrigger, ActiveAlarm>()
    val events = mutableListOf<Triple<Long, HistoryEventType, HistoryReason?>>()
    private var last = 0L
    override fun observe() = flowOf(rows.values.toList())
    override suspend fun <T> transaction(block: suspend AlarmRepository.() -> T) = block(this)
    override suspend fun all() = rows.values.toList()
    override suspend fun get(id: Long) = rows[id]
    override suspend fun insert(draft: AlarmDraft, defaults: AppPreferences, source: Long?): Long {
        val id = ++last
        rows[id] = Alarm(id, draft, false, 0)
        return id
    }
    override suspend fun persist(alarm: Alarm, zone: String, reset: Boolean) {
        rows[alarm.id] = alarm
        pending.remove(alarm.id)
        alarm.trigger()?.let { pending[alarm.id] = it to zone }
    }
    val reserved = mutableListOf<AlarmTrigger>()
    override suspend fun reservations() = reserved.toList()
    override suspend fun reserve(trigger: AlarmTrigger, zone: String) { reserved.add(trigger) }
    override suspend fun writeSnooze(alarm: Alarm, zone: String) {
        reserved.removeAll { it.id == alarm.id }
        rows[alarm.id] = alarm
    }
    override suspend fun sound(id: Long): String? = null
    override suspend fun delete(id: Long) { rows.remove(id); pending.remove(id) }
    override suspend fun due(at: Long) = (pending.values.map { it.first } + rows.values.mapNotNull { it.snooze() }).filter { it.at == at }.reversed()
    override suspend fun pending(id: Long) = pending[id]
    override suspend fun claim(trigger: AlarmTrigger): Boolean {
        if (trigger.kind == TriggerKind.REGULAR) {
            if (pending.remove(trigger.id)?.first != trigger) return false
        } else if (rows[trigger.id]?.snooze() != trigger) return false
        claimed[trigger] = ActiveAlarm(trigger, "")
        return true
    }
    override suspend fun orphans() = claimed.values.toList()
    override suspend fun record(active: ActiveAlarm, type: HistoryEventType, reason: HistoryReason?) {
        events.add(Triple(active.trigger.id, type, reason))
        if (type != HistoryEventType.TRIGGERED) claimed.remove(active.trigger)
    }
}

private class Fixture(scope: TestScope) : Clock(), PermissionChecker, AlarmClockGateway, AudioPlayer,
    PreferencesRepository, AudioFocus, VibratorGateway {
    var now = Instant.parse("2026-12-21T06:59:00Z")
    var zoneId: ZoneId = ZoneOffset.UTC
    var exact = true
    val store = Store()
    val snoozes = mutableMapOf<Long, AlarmTrigger>()
    var schedules = 0
    var reject = false
    val scheduled = mutableMapOf<Long, AlarmTrigger>()
    var plays = 0
    var playing = false
    val once = AlarmDraft(LocalTime.of(7, 0), "A")
    private val zones = TimeZoneProvider { zoneId }
    val engine = AlarmScheduler(store, this, this, this, NextOccurrenceCalculator(zones), zones,
        this, AlarmPlaybackManager(this, this, this, com.alarmup.app.domain.usecase.AlarmPriority()) { scope.testScheduler.currentTime },
        DeleteAlarm(store, this), StandardTestDispatcher(scope.testScheduler))
    override fun instant() = now
    override fun getZone() = ZoneOffset.UTC
    override fun withZone(zone: ZoneId): Clock = Clock.fixed(now, zone)
    override fun canScheduleExactAlarms() = exact
    override fun canPostNotifications() = false
    override fun canUseFullScreenIntent() = false
    override val preferences = MutableStateFlow(AppPreferences())
    override suspend fun update(transform: (AppPreferences) -> AppPreferences) {
        preferences.value = transform(preferences.value)
    }
    override fun schedule(id: Long, kind: TriggerKind, revision: Long, at: Instant) {
        if (reject) throw SecurityException()
        schedules++
        val target = if (kind == TriggerKind.REGULAR) scheduled else snoozes
        target[id] = AlarmTrigger(id, revision, at.toEpochMilli(), kind)
    }
    override fun cancel(id: Long, kind: TriggerKind) { if (kind == TriggerKind.REGULAR) scheduled.remove(id) else snoozes.remove(id) }
    override var volume = 0f
    override fun request(change: (Focus) -> Unit) = true
    override fun muted() = false
    override fun abandon() = Unit
    override fun cancel() = Unit
    override fun hasAmplitudeControl() = true
    override fun vibrate(timings: LongArray, amplitudes: IntArray?, repeatIndex: Int) = Unit
    override fun play(tone: Tone, loop: Boolean, event: (PlaybackEvent) -> Unit) {
        assertFalse(playing)
        assertTrue(loop)
        assertEquals(1f, volume)
        assertTrue(scheduled.values.all { it.at > now.toEpochMilli() })
        plays++
        playing = true
    }
    override fun stop() { playing = false }
    override fun pause() = Unit
    override fun resume() = Unit
    override fun close() { playing = false }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmSchedulerTest {
    private suspend fun Fixture.ring(): AlarmTrigger {
        engine.save(null, once)
        val t = scheduled.getValue(1)
        now = now.plusSeconds(60)
        engine.deliver(t)
        return t
    }

    @Test fun failureThenRepeatedSnoozeAndStaleActions() = runTest {
        with(Fixture(this)) {
            var key = ring()
            reject = true
            engine.snooze(key.key)
            assertTrue(playing && engine.active.value!!.snoozeError)
            assertEquals(0, store.rows.getValue(1).snoozesUsed)
            assertTrue(store.reserved.isEmpty())
            reject = false
            repeat(3) { index ->
                val old = key
                coroutineScope { repeat(5) { launch { engine.snooze(old.key) } } }
                assertFalse(playing)
                assertEquals(index + 1, store.rows.getValue(1).snoozesUsed)
                key = snoozes.getValue(1)
                snoozes.clear()
                engine.reconcile(Recovery.BOOT)
                assertEquals(key, snoozes[1])
                assertFalse(store.rows.getValue(1).enabled)
                now = now.plusSeconds(600)
                repeat(2) { engine.deliver(key) }
                engine.stop(old.key)
                engine.snooze(old.key)
                engine.end(old.key, HistoryReason.AUTO_EXPIRED)
                assertTrue(playing)
            }
            assertFalse(engine.active.value!!.canSnooze)
            engine.snooze(key.key)
            assertTrue(playing)
            engine.stop(key.key)
            assertEquals(0, store.rows.getValue(1).snoozesUsed)
            assertEquals(3, store.events.count { it.second == HistoryEventType.SNOOZED })
        }
    }

    @Test fun cancelledOrExpiredOnceNeverRestored() = runTest {
        for (cancel in listOf(true, false)) with(Fixture(this)) {
            engine.snooze(ring().key)
            val t = snoozes.getValue(1)
            if (cancel) engine.cancelSnooze(t)
            now = now.plusSeconds(601)
            repeat(2) { engine.reconcile(Recovery.BOOT) }
            engine.deliver(t)
            assertFalse(playing)
            assertNull(store.rows.getValue(1).snoozeUntil)
            assertEquals(if (cancel) 0 else 1, store.events.count { it.third == HistoryReason.DEVICE_OFF })
        }
    }

    @Test fun crashBetweenReserveAndConfirm() = runTest {
        with(Fixture(this)) {
            engine.save(null, once)
            val regular = scheduled.getValue(1)
            now = now.plusSeconds(60)
            store.claim(regular)
            store.rows[1] = store.rows.getValue(1).copy(enabled = false, next = null)
            val reserved = AlarmTrigger(1, 1, now.plusSeconds(600).toEpochMilli(), TriggerKind.SNOOZE)
            store.reserve(reserved, "UTC")
            exact = false
            engine.reconcile()
            assertTrue(store.events.isEmpty())
            exact = true
            repeat(2) { engine.reconcile() }
            assertEquals(reserved, snoozes[1])
            assertEquals(HistoryEventType.SNOOZED, store.events.single().second)
            assertEquals(1, store.rows.getValue(1).snoozesUsed)
        }
    }

    @Test fun snoozeCompetesWithRegularAndStopRacesExpiry() = runTest {
        with(Fixture(this)) {
            engine.snooze(ring().key)
            engine.save(null, once.copy(time = LocalTime.of(7, 10), days = 127))
            val regular = scheduled.getValue(2)
            val snooze = snoozes.getValue(1)
            now = now.plusSeconds(600)
            engine.deliver(regular)
            engine.deliver(snooze)
            assertEquals(snooze, engine.active.value!!.trigger)
            assertEquals(listOf("A"), engine.active.value!!.others)
            assertTrue(scheduled.getValue(2).at > regular.at)
            coroutineScope {
                launch { engine.stop(snooze.key) }
                launch { engine.snooze(snooze.key) }
                launch { engine.end(snooze.key, HistoryReason.AUTO_EXPIRED) }
            }
            assertFalse(playing)
            assertEquals(1, store.events.count { it.second == HistoryEventType.STOPPED })
        }
    }

    @Test fun simultaneousReceiversAndDuplicateDelivery() = runTest {
        with(Fixture(this)) {
            repeat(2) { engine.save(null, once.copy(days = 127)) }
            val keys = scheduled.values.toList()
            now = now.plusSeconds(60)
            coroutineScope { (keys.reversed() + keys).map { launch { engine.deliver(it) } }.joinAll() }
            assertEquals(1, plays)
            assertEquals(1L, engine.active.value!!.trigger.id)
            assertEquals(2, scheduled.size)
            assertEquals(1, store.events.count { it.third == HistoryReason.COINCIDENCE })
            engine.stop(keys.first().key)
            assertFalse(playing)
        }
    }

    @Test fun laterReplacesAndOldStopIsIgnored() = runTest {
        with(Fixture(this)) {
            engine.save(null, once)
            engine.save(null, once.copy(time = LocalTime.of(7, 1)))
            val a = scheduled.getValue(1)
            val b = scheduled.getValue(2)
            now = now.plusSeconds(60)
            engine.deliver(a)
            now = now.plusSeconds(60)
            engine.deliver(b)
            engine.stop(a.key)
            assertTrue(playing)
            assertEquals(2, plays)
            assertTrue(store.events.any { it.third == HistoryReason.REPLACED_BY_NEWER })
            now = Instant.EPOCH
            advanceTimeBy(299_999)
            assertTrue(playing)
            advanceTimeBy(1)
            runCurrent()
            assertFalse(playing)
            assertEquals(HistoryReason.AUTO_EXPIRED, store.events.last().third)
            assertEquals(HistoryEventType.MISSED, store.events.last().second)
        }
    }

    @Test fun graceRechecksAndBootDoesNotWait() = runTest {
        for (boot in listOf(false, true)) {
            with(Fixture(this)) {
                engine.save(null, once)
                now = now.plusSeconds(61)
                engine.reconcile(if (boot) Recovery.BOOT else Recovery.NORMAL)
                if (!boot) {
                    advanceTimeBy(58_999)
                    assertTrue(store.events.isEmpty())
                    now = now.plusSeconds(59)
                    advanceTimeBy(1)
                    runCurrent()
                }
                assertFalse(store.rows.getValue(1).enabled)
                engine.reconcile()
                assertEquals(HistoryEventType.MISSED, store.events.single().second)
            }
        }
    }

    @Test fun deliveryDuringGraceIsImmediate() = runTest {
        with(Fixture(this)) {
            engine.save(null, once)
            val trigger = scheduled.getValue(1)
            now = now.plusSeconds(61)
            engine.reconcile()
            engine.deliver(trigger)
            assertTrue(playing)
            engine.stop(trigger.key)
            advanceTimeBy(60_000)
            assertEquals(listOf(HistoryEventType.TRIGGERED, HistoryEventType.STOPPED), store.events.map { it.second })
        }
    }

    @Test fun recoveryCoalescesGrantAndResumeForRegularAndDisabledOnceSnooze() = runTest {
        with(Fixture(this)) {
            engine.snooze(ring().key)
            val pending = snoozes.getValue(1)
            engine.save(null, once.copy(time = LocalTime.NOON, days = 127))
            val regular = scheduled.getValue(2)
            exact = false
            snoozes.clear()
            scheduled.clear()
            engine.reconcile(Recovery.ACCESS)
            assertFalse(store.rows.getValue(1).enabled)
            assertTrue(store.rows.getValue(2).enabled)
            assertEquals(setOf(1L, 2L), engine.blocked.value)
            exact = true
            schedules = 0
            coroutineScope { repeat(4) { launch { engine.reconcile(Recovery.ACCESS) } } }
            assertEquals(2, schedules)
            assertEquals(pending, snoozes[1])
            assertEquals(regular, scheduled[2])
            assertTrue(engine.blocked.value.isEmpty())
            engine.cancelSnooze(pending)
            engine.enable(store.rows.getValue(2), false)
            exact = false
            engine.reconcile(Recovery.ACCESS)
            exact = true
            engine.reconcile(Recovery.ACCESS)
            assertTrue(snoozes.isEmpty() && scheduled.isEmpty())
        }
    }

    @Test fun permissionAndZoneChangesKeepIntent() = runTest {
        with(Fixture(this)) {
            engine.save(null, once)
            val key = scheduled.getValue(1)
            exact = false
            scheduled.clear()
            engine.reconcile()
            assertTrue(store.rows.getValue(1).enabled)
            assertTrue(1L in engine.blocked.value)
            assertEquals(ChangeResult.BLOCKED, engine.save(null, once))
            assertFalse(store.rows.getValue(2).enabled)
            exact = true
            repeat(2) { engine.reconcile() }
            assertEquals(listOf(key), scheduled.values.toList())
            zoneId = ZoneId.of("America/Mexico_City")
            engine.reconcile(Recovery.CLOCK)
            assertEquals(key.at + 21_600_000, scheduled.getValue(1).at)
        }
    }

    @Test fun editDisableCopyAndDeleteInvalidateOldDeliveries() = runTest {
        with(Fixture(this)) {
            engine.save(null, once)
            val key = scheduled.getValue(1)
            engine.save(store.rows[1], once.copy(label = "B"))
            assertEquals(key, scheduled[1])
            engine.save(store.rows[1], once.copy(time = LocalTime.of(7, 1)))
            val updated = scheduled.getValue(1)
            engine.duplicate(store.rows.getValue(1))
            assertFalse(store.rows.getValue(2).enabled)
            engine.enable(store.rows.getValue(1), false)
            now = now.plusSeconds(120)
            engine.deliver(key)
            engine.deliver(updated)
            engine.remove(store.rows.getValue(1))
            engine.deliver(updated)
            assertTrue(scheduled.isEmpty())
            assertEquals(0, plays)
        }
    }
}
