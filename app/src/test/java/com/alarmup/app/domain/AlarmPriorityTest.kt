package com.alarmup.app.domain

import com.alarmup.app.domain.usecase.AlarmPriority
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class AlarmPriorityTest {
    private val gate = AlarmPriority()

    @Test fun duplicateRejectedAndOverlappingDeliveriesNeverOpenAGap() {
        val old = gate.admit()!!
        val first = gate.delivery()
        val other = gate.delivery()
        assertFalse(gate.valid(old))
        val claimed = gate.claim(first)
        val duplicate = gate.claim(first)
        assertNotEquals(claimed, duplicate)
        val session = gate.reserve()
        for (id in listOf(other, other, claimed, duplicate)) {
            gate.release(id)
            assertNull(gate.admit())
        }
        gate.release(session)
        val next = gate.admit()!!
        gate.revoke(old)
        assertTrue(gate.valid(next))
    }

    @Test fun failedStartAndCancellationBeforeDispatchFreeTheirOwnTicket() = runTest {
        val ticket = gate.delivery()
        launch { error("must not start") }.apply {
            invokeOnCompletion { gate.release(ticket) }
            cancelAndJoin()
        }
        assertNotNull(gate.admit())
        val recovered = gate.claim(ticket)
        assertNull(gate.admit())
        gate.release(recovered)
        assertNotNull(gate.admit())
    }

    @Test fun reservationDoesNotWaitForStalledCodec() = runBlocking {
        val token = gate.admit()!!
        val entered = CompletableDeferred<Unit>()
        val unblock = CountDownLatch(1)
        val player = launch(Dispatchers.Default) {
            gate.preview(token) {
                entered.complete(Unit)
                check(unblock.await(5, TimeUnit.SECONDS))
            }
        }
        entered.await()
        try {
            val ticket = gate.reserve()
            assertFalse(gate.valid(token))
            assertTrue(player.isActive)
            gate.release(ticket)
            assertFalse(gate.valid(token))
        } finally { unblock.countDown() }
        player.join()
    }

    @Test fun importDrainsPlayerAndRemainsExclusiveUntilCancellation() = runTest {
        val token = gate.admit()!!
        val drain = CompletableDeferred<Unit>()
        val player = launch(start = CoroutineStart.UNDISPATCHED) { gate.preview(token) { drain.await() } }
        var inspecting = false
        val batch = launch(start = CoroutineStart.UNDISPATCHED) {
            gate.importing { inspecting = true; awaitCancellation() }
        }
        assertFalse(gate.valid(token))
        assertFalse(inspecting)
        drain.complete(Unit)
        player.join()
        yield()
        assertTrue(inspecting)
        assertNull(gate.admit())
        batch.cancelAndJoin()
        assertNotNull(gate.admit())
    }
}
