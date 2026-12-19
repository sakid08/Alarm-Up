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
    @Test fun realAlarmStartsAndStops() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("alarmSmoke") == "true")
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
            try {
                assertTrue(row.enabled)
                assertNotNull(row.next)
                assertTrue(vm.blocked.value.isEmpty())
                val active = runBlocking { withTimeout(160_000) { vm.active.first { it != null }!! } }
                assertEquals(row.trigger(), active.trigger)
                Thread.sleep(3000)
                assertEquals(active, vm.active.value)
                activity.onActivity { vm.stop(active) }
                runBlocking {
                    withTimeout(15_000) {
                        vm.active.first { it == null }
                        vm.state.first { it.alarms?.singleOrNull()?.enabled == false }
                    }
                }
            } finally {
                activity.onActivity { vm.state.value.alarms?.singleOrNull()?.let(vm::remove) }
                runBlocking { withTimeout(15_000) { vm.state.first { it.alarms?.isEmpty() == true } } }
            }
        }
    }
}
