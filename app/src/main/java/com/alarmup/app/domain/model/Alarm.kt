package com.alarmup.app.domain.model

import java.time.LocalDate
import java.time.LocalTime

data class AlarmDraft(
    val time: LocalTime,
    val label: String = "",
    val days: Int = 0,
    val date: LocalDate? = null,
) {
    init {
        require(days in 0..127 && (days == 0 || date == null))
        require(time.second == 0 && time.nano == 0)
    }

    fun sameSchedule(other: AlarmDraft) = time == other.time && days == other.days && date == other.date
}

data class Alarm(
    val id: Long,
    val draft: AlarmDraft,
    val enabled: Boolean,
    val revision: Long,
    val anchor: LocalDate? = null,
    val skipped: Long? = null,
    val next: Long? = null,
    val snoozeRevision: Long = 0,
    val snoozeUntil: Long? = null,
    val snoozesUsed: Int = 0,
    val config: PlaybackConfig = PlaybackConfig(),
) {
    fun snooze() = snoozeUntil?.let { AlarmTrigger(id, snoozeRevision, it, TriggerKind.SNOOZE) }
    fun trigger() = next?.let { AlarmTrigger(id, revision, it) }
}

data class AlarmTrigger(val id: Long, val revision: Long, val at: Long, val kind: TriggerKind = TriggerKind.REGULAR) {
    val key get() = "$id/$kind/$revision/$at"
}

data class ActiveAlarm(
    val trigger: AlarmTrigger,
    val label: String,
    val config: PlaybackConfig = PlaybackConfig(),
    val used: Int = 0,
    val others: List<String> = emptyList(),
    val snoozeError: Boolean = false,
    val audioError: Boolean = false,
    val singleIntensity: Boolean = false,
) {
    val canSnooze get() = used < config.maxSnoozes
}

enum class ChangeResult { SAVED, BLOCKED, EXPIRED, STALE, FAILED }
enum class Recovery { NORMAL, ACCESS, BOOT, CLOCK, RESTORE }

data class Access(val exact: Boolean, val notifications: Boolean, val fullScreen: Boolean)
