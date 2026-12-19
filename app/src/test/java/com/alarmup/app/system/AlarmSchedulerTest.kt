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
    override suspend fun delete(id: Long) { rows.remove(id); pending.remove(id) }
    override suspend fun due(at: Long) = pending.values.map { it.first }.filter { it.at == at }.reversed()
    override suspend fun pending(id: Long) = pending[id]
    override suspend fun claim(trigger: AlarmTrigger): Boolean {
        if (pending[trigger.id]?.first != trigger) return false
        pending.remove(trigger.id)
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
    PreferencesRepository {
    var now = Instant.parse("2026-12-21T06:59:00Z")
    var zoneId: ZoneId = ZoneOffset.UTC
    var exact = true
    val store = Store()
    val scheduled = mutableMapOf<Long, AlarmTrigger>()
    var plays = 0
    var playing = false
    val once = AlarmDraft(LocalTime.of(7, 0), "A")
    private val zones = TimeZoneProvider { zoneId }
    val engine = AlarmScheduler(store, this, this, this, NextOccurrenceCalculator(zones), zones,
        this, AlarmPlaybackManager(this), DeleteAlarm(store, this), StandardTestDispatcher(scope.testScheduler))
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
        scheduled[id] = AlarmTrigger(id, revision, at.toEpochMilli())
    }
    override fun cancel(id: Long, kind: TriggerKind) { if (kind == TriggerKind.REGULAR) scheduled.remove(id) }
    override var volume = 0f
    override fun play(fileName: String?, loop: Boolean, onError: (Throwable) -> Unit) {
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
