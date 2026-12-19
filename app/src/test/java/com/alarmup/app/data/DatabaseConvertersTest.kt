package com.alarmup.app.data

import com.alarmup.app.data.local.db.converter.DatabaseConverters
import com.alarmup.app.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

class DatabaseConvertersTest {
    @Test fun persistedNamesRoundTrip() {
        with(DatabaseConverters()) {
            RepeatType.entries.forEach { assertEquals(it, decodeRepeatType(encode(it))) }
            SoundMode.entries.forEach { assertEquals(it, decodeSoundMode(encode(it))) }
            TriggerKind.entries.forEach { assertEquals(it, decodeTriggerKind(encode(it))) }
            OccurrenceState.entries.forEach { assertEquals(it, decodeOccurrenceState(encode(it))) }
            HistoryEventType.entries.forEach { assertEquals(it, decodeHistoryEventType(encode(it))) }
            HistoryReason.entries.forEach { assertEquals(it, decodeHistoryReason(encode(it))) }
        }
    }
}
