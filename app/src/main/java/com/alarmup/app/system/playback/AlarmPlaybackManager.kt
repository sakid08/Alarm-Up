package com.alarmup.app.system.playback

import com.alarmup.app.domain.model.*
import com.alarmup.app.domain.gateway.*
import com.alarmup.app.domain.repository.AlarmRepository
import com.alarmup.app.domain.time.*
import java.time.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal const val MAX_PLAY_MS = 300_000L

@Singleton
class AlarmPlaybackManager @Inject constructor(private val player: AudioPlayer) {
    private val current = MutableStateFlow<ActiveAlarm?>(null)
    val active = current.asStateFlow()
    private var expiry: Job? = null

    fun winner(group: List<ActiveAlarm>) = group.minBy { it.trigger.id }

    fun start(session: ActiveAlarm, scope: CoroutineScope, end: (String, HistoryReason) -> Unit) {
        check(current.value == null)
        current.value = session
        val key = session.trigger.key
        try {
            player.volume = 1f
            player.play(null, true) { end(key, HistoryReason.PLAYBACK_ERROR) }
            // Coroutine delay uses elapsed time, independent of the wall clock.
            expiry = scope.launch {
                delay(MAX_PLAY_MS)
                end(key, HistoryReason.AUTO_EXPIRED)
            }
        } catch (_: Exception) {
            end(key, HistoryReason.PLAYBACK_ERROR)
        }
    }

    fun release() {
        expiry?.cancel()
        expiry = null
        try { player.close() } finally { current.value = null }
    }
}
