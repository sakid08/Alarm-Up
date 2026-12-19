package com.alarmup.app.data.local.db.converter

import androidx.room.TypeConverter
import com.alarmup.app.domain.model.*

class DatabaseConverters {
    @TypeConverter fun encode(value: RepeatType): String = value.name
    @TypeConverter fun decodeRepeatType(value: String): RepeatType = RepeatType.valueOf(value)

    @TypeConverter fun encode(value: SoundMode): String = value.name
    @TypeConverter fun decodeSoundMode(value: String): SoundMode = SoundMode.valueOf(value)

    @TypeConverter fun encode(value: TriggerKind): String = value.name
    @TypeConverter fun decodeTriggerKind(value: String): TriggerKind = TriggerKind.valueOf(value)

    @TypeConverter fun encode(value: OccurrenceState): String = value.name
    @TypeConverter fun decodeOccurrenceState(value: String): OccurrenceState = OccurrenceState.valueOf(value)

    @TypeConverter fun encode(value: HistoryEventType): String = value.name
    @TypeConverter fun decodeHistoryEventType(value: String): HistoryEventType = HistoryEventType.valueOf(value)

    @TypeConverter fun encode(value: HistoryReason): String = value.name
    @TypeConverter fun decodeHistoryReason(value: String): HistoryReason = HistoryReason.valueOf(value)
}
