package com.alarmup.app.system

import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.alarmup.app.MainActivity
import com.alarmup.app.ui.screens.home.HomeViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Requires an isolated emulator: schedules a real alarm and can produce sound. */
class AlarmDeliveryTest {
    // An active session may still be preparing. Never count teardown before playing as success.
    private fun awaitPlaying(key: String) {
        val deadline = android.os.SystemClock.elapsedRealtime() + 15_000L
        val pid = android.os.Process.myPid()
        var stages = emptyList<String>()
        do {
            val logs = ProcessBuilder("logcat", "-d", "-b", "main", "--pid=$pid", "-s", "AlarmTiming:D")
                .redirectErrorStream(true).start()
            val lines = logs.inputStream.bufferedReader().use { it.readLines() }
            check(logs.waitFor() == 0) { "Cannot read local AlarmTiming events" }
            val delivery = lines.indexOfLast { " received $key " in it }
            if (delivery >= 0) {
                stages = lines.drop(delivery + 1).filter { "elapsedMs=" in it }.map { it.substringAfterLast(' ') }
                if ("playing" in stages) return
            }
            Thread.sleep(250)
        } while (android.os.SystemClock.elapsedRealtime() < deadline)
        fail("No AlarmTiming playing for $key. Observed stages $stages")
    }

    @Test fun realAlarmStartsAndStops() {
        val args = InstrumentationRegistry.getArguments()
        val cold = args.getString("coldSchedule") == "true"
        assumeTrue(cold || args.getString("alarmSmoke") == "true")
        ActivityScenario.launch(MainActivity::class.java).use { activity ->
            lateinit var vm: HomeViewModel
            activity.onActivity { vm = ViewModelProvider(it)[HomeViewModel::class.java] }
            val initial = runBlocking { withTimeout(30_000) { vm.state.first { it.alarms != null } } }
            check(initial.alarms!!.isEmpty())
            check(initial.access.exact)
            activity.onActivity {
                vm.edit(null)
                vm.draft(vm.state.value.editor!!.draft.copy(label = "AlarmUp instrumentation"))
                vm.save()
            }
            val row = runBlocking {
                withTimeout(30_000) { vm.state.first { it.alarms?.size == 1 && !it.busy }.alarms!!.single() }
            }
            if (cold) {
                check(row.enabled && row.next != null && vm.blocked.value.isEmpty())
                return
            }
            val preview = if (android.os.Build.VERSION.SDK_INT >= 29 && args.getString("previewSmoke") == "true")
                PreviewFixture(activity) else null
            try {
                if (android.os.Build.VERSION.SDK_INT >= 29) preview?.start()
                assertTrue(row.enabled)
                assertNotNull(row.next)
                assertTrue(vm.blocked.value.isEmpty())
                val active = runBlocking { withTimeout(160_000) { vm.active.first { it != null }!! } }
                assertEquals(row.trigger(), active.trigger)
                if (android.os.Build.VERSION.SDK_INT >= 29 && preview != null) {
                    preview.awaitPhase(null)
                    assertTrue(preview.vm.state.value.blocked)
                    activity.onActivity { preview.vm.toggle(preview.id) }
                    assertNull(preview.vm.state.value.preview)
                }
                if (args.getString("limitedSmoke") == "true") {
                    assertFalse(initial.access.notifications)
                    assertFalse(initial.access.fullScreen)
                    activity.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
                    activity.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
                    activity.onActivity {
                        val current = ViewModelProvider(it)[HomeViewModel::class.java].active.value
                        assertEquals(active.trigger, current?.trigger)
                        assertTrue(current!!.canSnooze)
                    }
                }
                awaitPlaying(active.trigger.key)
                Thread.sleep(3000)
                assertEquals(active.trigger, vm.active.value?.trigger)
                if (args.getString("notificationSmoke") == "true") {
                    val context = InstrumentationRegistry.getInstrumentation().targetContext
                    val manager = context.getSystemService(android.app.NotificationManager::class.java)
                    val actions = manager.activeNotifications.single { it.id == 1 }.notification.actions
                    assertEquals(3, actions.size)
                    if (android.os.Build.VERSION.SDK_INT >= 31) assertTrue(actions.all { it.actionIntent.isImmutable })
                    actions.first().actionIntent.send()
                    val snoozed = runBlocking {
                        withTimeout(15_000) {
                            vm.state.first { it.alarms?.singleOrNull()?.snoozeUntil != null }.alarms!!.single()
                        }
                    }
                    assertEquals(1, snoozed.snoozesUsed)
                    actions[1].actionIntent.send()
                    activity.onActivity { vm.cancel(snoozed.snooze()!!) }
                    runBlocking {
                        withTimeout(15_000) { vm.state.first { !it.busy && it.alarms?.singleOrNull()?.snoozeUntil == null } }
                    }
                } else activity.onActivity { vm.stop(active) }
                runBlocking {
                    withTimeout(15_000) {
                        vm.active.first { it == null }
                        vm.state.first { it.alarms?.singleOrNull()?.enabled == false }
                    }
                }
            } finally {
                if (android.os.Build.VERSION.SDK_INT >= 29) preview?.close()
                activity.onActivity { vm.state.value.alarms?.singleOrNull()?.let(vm::remove) }
                runBlocking { withTimeout(15_000) { vm.state.first { it.alarms?.isEmpty() == true } } }
            }
        }
    }
}
