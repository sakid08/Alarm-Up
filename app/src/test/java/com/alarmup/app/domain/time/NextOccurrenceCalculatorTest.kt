package com.alarmup.app.domain.time

import com.alarmup.app.domain.model.AlarmDraft
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class NextOccurrenceCalculatorTest {
    private var zone: ZoneId = ZoneOffset.UTC
    private val calculator = NextOccurrenceCalculator { zone }
    private val morning = AlarmDraft(LocalTime.of(7, 0))
    private val now = Instant.parse("2026-12-21T07:00:00Z")

    @Test fun zoneChangesWithoutRecreatingCalculator() {
        assertEquals(now.plusSeconds(86400), calculator.next(morning, now))
        zone = ZoneId.of("America/Mexico_City")
        assertEquals(now.plusSeconds(21600), calculator.next(morning, now))
        zone = ZoneId.of("Asia/Tokyo")
        assertEquals(now.plusSeconds(54000), calculator.next(morning, now))
    }

    @Test fun weeklySkipAndExactBoundary() {
        val monday = morning.copy(days = 1)
        assertEquals(now.plusSeconds(7 * 86400L), calculator.next(monday, now))
        assertEquals(now.plusSeconds(14 * 86400L),
            calculator.next(monday, now, skipped = now.plusSeconds(7 * 86400L).toEpochMilli()))
        assertNull(calculator.next(morning, now.minusSeconds(1), skipped = now.toEpochMilli()))
        assertNull(calculator.next(morning, now, anchor = LocalDate.parse("2026-12-21")))
        assertThrows(IllegalArgumentException::class.java) { morning.copy(days = 128) }
    }

    @Test fun leapDayAndMidnight() {
        val leap = AlarmDraft(LocalTime.MIDNIGHT, date = LocalDate.of(2028, 2, 29))
        val expected = Instant.parse("2028-02-29T00:00:00Z")
        assertEquals(expected, calculator.next(leap, expected.minusMillis(1)))
        assertNull(calculator.next(leap, expected))
        assertEquals(expected, calculator.next(leap.copy(date = null, days = 127), expected.minusMillis(1)))
    }

    @Test fun shiftsGapAndChoosesFirstOverlapOnly() {
        zone = ZoneId.of("America/New_York")
        val gap = AlarmDraft(LocalTime.of(2, 30), date = LocalDate.of(2026, 3, 8))
        assertEquals(Instant.parse("2026-03-08T07:30:00Z"), calculator.next(gap, Instant.EPOCH))
        val overlap = AlarmDraft(LocalTime.of(1, 30), date = LocalDate.of(2026, 11, 1))
        val first = Instant.parse("2026-11-01T05:30:00Z")
        assertEquals(first, calculator.next(overlap, Instant.EPOCH))
        assertNull(calculator.next(overlap, first))
    }
}
