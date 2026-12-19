package com.alarmup.app.domain.time

import com.alarmup.app.domain.model.AlarmDraft
import java.time.*
import javax.inject.Inject

fun interface TimeZoneProvider {
    fun current(): ZoneId
}

class NextOccurrenceCalculator @Inject constructor(private val zones: TimeZoneProvider) {
    fun next(
        draft: AlarmDraft,
        now: Instant,
        anchor: LocalDate? = null,
        skipped: Long? = null,
        zone: ZoneId = zones.current(),
    ): Instant? {
        val today = now.atZone(zone).toLocalDate()
        // atZone shifts across a gap and chooses the earlier offset in an overlap.
        fun instant(day: LocalDate) = day.atTime(draft.time).atZone(zone).toInstant()
        if (draft.days == 0) {
            val date = draft.date ?: anchor ?: if (instant(today) > now) today else today.plusDays(1)
            return instant(date).takeIf { it > now && it.toEpochMilli() != skipped }
        }
        for (offset in 0L..14L) {
            val day = today.plusDays(offset)
            if (draft.days and (1 shl (day.dayOfWeek.value - 1)) == 0) continue
            val candidate = instant(day)
            if (candidate > now && candidate.toEpochMilli() != skipped) return candidate
        }
        return null
    }
}

internal const val DELIVERY_GRACE_MS = 60_000L

internal fun graceRemaining(at: Long, now: Long, ordinary: Boolean): Long =
    if (ordinary && at <= now) (DELIVERY_GRACE_MS - (now - at)).coerceAtLeast(0) else 0
