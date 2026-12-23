package com.alarmup.app.domain.usecase

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class AlarmPriority @Inject constructor() {
    private data class State(
        val alarms: Int = 0, val imports: Int = 0,
        val epoch: Long = 0, val permit: Permit? = null,
    )
    class Permit internal constructor()
    private val state = MutableStateFlow(State())
    private val sequence = AtomicLong()
    private val reservations = ConcurrentHashMap.newKeySet<Long>()
    private val pending = ConcurrentHashMap.newKeySet<Long>()

    fun delivery(): Long = reserve().also { pending.add(it) }

    // A restarted process or a replayed Intent cannot borrow another service job's lease.
    fun claim(id: Long): Long = if (pending.remove(id)) id else reserve()
    private val media = Mutex()

    // An epoch survives conflation even if an entire delivery fits between two emissions.
    val inspection = state.map { it.epoch to (it.alarms > 0) }.distinctUntilChanged()
    val blocked = state.map { it.alarms + it.imports > 0 }.distinctUntilChanged()

    fun reserve(): Long {
        val id = sequence.incrementAndGet()
        state.update { it.copy(alarms = it.alarms + 1, permit = null, epoch = it.epoch + 1) }
        reservations.add(id)
        return id
    }

    fun release(id: Long) {
        pending.remove(id)
        if (reservations.remove(id)) state.update { it.copy(alarms = it.alarms - 1) }
    }

    fun admit(): Permit? {
        val permit = Permit()
        while (true) {
            val old = state.value
            if (old.alarms != 0 || old.imports != 0) return null
            if (state.compareAndSet(old, old.copy(permit = permit))) return permit
        }
    }

    fun valid(permit: Permit) = state.value.permit === permit
    fun revoke(permit: Permit) {
        state.update { if (it.permit === permit) it.copy(permit = null) else it }
    }
    suspend fun invalidated(permit: Permit) { state.first { it.permit !== permit } }

    // Only library operations take this mutex. Alarm delivery never waits for codecs.
    suspend fun preview(permit: Permit, play: suspend () -> Unit) = media.withLock {
        if (valid(permit)) play()
    }

    suspend fun <T> importing(block: suspend () -> T): T {
        state.update { it.copy(imports = it.imports + 1, permit = null) }
        try {
            media.withLock { /* Drain the revoked player before inspecting files. */ }
            return block()
        } finally {
            state.update { it.copy(imports = it.imports - 1) }
        }
    }
}
