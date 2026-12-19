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
) {
    fun trigger() = next?.let { AlarmTrigger(id, revision, it) }
}

data class AlarmTrigger(val id: Long, val revision: Long, val at: Long) {
    val key get() = "$id/$revision/$at"
}

data class ActiveAlarm(val trigger: AlarmTrigger, val label: String)

enum class ChangeResult { SAVED, BLOCKED, EXPIRED, STALE, FAILED }
enum class Recovery { NORMAL, BOOT, CLOCK, RESTORE }

data class Access(val exact: Boolean, val notifications: Boolean, val fullScreen: Boolean)
