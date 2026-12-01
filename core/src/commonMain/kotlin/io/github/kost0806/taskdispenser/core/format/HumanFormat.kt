package io.github.kost0806.taskdispenser.core.format

import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.time.SEOUL
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration

/** 사람에게 보여 줄 문자열. 앱과 봇 웹이 같은 표현을 쓰도록 core 에 둔다. */
object HumanFormat {
    private val WEEKDAYS = mapOf(
        DayOfWeek.MONDAY to "월", DayOfWeek.TUESDAY to "화", DayOfWeek.WEDNESDAY to "수", DayOfWeek.THURSDAY to "목",
        DayOfWeek.FRIDAY to "금", DayOfWeek.SATURDAY to "토", DayOfWeek.SUNDAY to "일",
    )

    fun two(n: Int) = if (n < 10) "0$n" else "$n"

    /** "14:32" */
    fun time(instant: Instant, zone: TimeZone = SEOUL): String {
        val t = instant.toLocalDateTime(zone)
        return "${two(t.hour)}:${two(t.minute)}"
    }

    /** "오늘 14:00", "내일 09:00", "어제 23:59", "12/5(금) 18:00" */
    fun dateTime(instant: Instant, now: Instant, zone: TimeZone = SEOUL): String {
        val t = instant.toLocalDateTime(zone)
        val today = now.toLocalDateTime(zone).date
        val day = when (t.date) {
            today -> "오늘"
            today.plus(1, DateTimeUnit.DAY) -> "내일"
            today.minus(1, DateTimeUnit.DAY) -> "어제"
            else -> "${t.monthNumber}/${t.dayOfMonth}(${WEEKDAYS.getValue(t.dayOfWeek)})"
        }
        return "$day ${two(t.hour)}:${two(t.minute)}"
    }

    /** "12월 1일 (화) 14:32" (앱 바 아래 날짜) */
    fun header(now: Instant, zone: TimeZone = SEOUL): String {
        val t = now.toLocalDateTime(zone)
        return "${t.monthNumber}월 ${t.dayOfMonth}일 (${WEEKDAYS.getValue(t.dayOfWeek)}) ${two(t.hour)}:${two(t.minute)}"
    }

    /** "3시간 28분", "45분", "2일" */
    fun span(d: Duration): String {
        val minutes = d.inWholeMinutes
        return when {
            minutes < 60 -> "${minutes}분"
            minutes < 48 * 60 -> if (minutes % 60 == 0L) "${minutes / 60}시간" else "${minutes / 60}시간 ${minutes % 60}분"
            else -> "${minutes / (60 * 24)}일"
        }
    }

    fun kind(kind: ItemKind): String = kind.label

    /** 목록 한 줄 메타: "마감 오늘 18:00 · 60분", "일정 내일 14:00", "마지막 6일 전 · 4번 함", "기한 없음" */
    fun meta(item: Item, now: Instant, zone: TimeZone = SEOUL): String {
        val parts = mutableListOf<String>()
        item.scheduledAt?.let { parts += "일정 ${dateTime(it, now, zone)}" }
        item.dueAt?.let { parts += "마감 ${dateTime(it, now, zone)}" }
        item.estimatedMinutes?.let { parts += "${it}분" }
        if (item.kind == ItemKind.SHOULD_DO) {
            val last = item.lastDoneAt
            parts += if (item.doneCount > 0 && last != null) "마지막 ${span(now - last)} 전 · ${item.doneCount}번 함" else "아직 안 해봄"
        }
        if (parts.isEmpty()) parts += "기한 없음"
        return parts.joinToString(" · ")
    }
}
