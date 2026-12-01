package io.github.kost0806.taskdispenser.core.dispense

import io.github.kost0806.taskdispenser.core.format.HumanFormat
import io.github.kost0806.taskdispenser.core.time.SEOUL
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** 미루기 선택지. 앱과 봇 웹이 같은 선택지를 쓴다. */
enum class SnoozePreset(val key: String, val label: String) {
    MIN_30("30m", "30분 뒤"),
    HOURS_2("2h", "2시간 뒤"),
    TONIGHT("tonight", "오늘 저녁 7시"),
    TOMORROW("tomorrow", "내일 아침 9시"),
    ;

    fun until(now: Instant, zone: TimeZone = SEOUL): Instant = when (this) {
        MIN_30 -> now + 30.minutes
        HOURS_2 -> now + 2.hours
        TONIGHT -> {
            val tonight = now.toLocalDateTime(zone).date.atTime(LocalTime(19, 0)).toInstant(zone)
            if (tonight > now) tonight else tonight + 1.days
        }
        TOMORROW -> now.toLocalDateTime(zone).date.plus(1, DateTimeUnit.DAY).atTime(LocalTime(9, 0)).toInstant(zone)
    }

    /** 선택지 옆 작은 글씨: 오늘이면 "15:02", 아니면 "내일 09:00" */
    fun hint(now: Instant, zone: TimeZone = SEOUL): String {
        val at = until(now, zone)
        val sameDay = at.toLocalDateTime(zone).date == now.toLocalDateTime(zone).date
        return if (sameDay) HumanFormat.time(at, zone) else HumanFormat.dateTime(at, now, zone)
    }

    companion object {
        fun fromKey(key: String?): SnoozePreset? = entries.firstOrNull { it.key == key }
    }
}
