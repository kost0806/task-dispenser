package io.github.kost0806.taskdispenser.core.format

import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/** 사람에게 보여줄 문자열. 앱 화면과 웹 화면이 같은 표현을 쓰도록 core 에 둔다. */
object HumanFormat {
    /** "오늘 14:00", "내일 09:00", "12/5(금) 18:00" */
    fun dateTime(instant: Instant, zone: ZoneId, now: Instant = Instant.now()): String {
        val t = instant.atZone(zone)
        val today: LocalDate = now.atZone(zone).toLocalDate() // LocalDate.ofInstant 는 Android API 34+ 라 쓰지 않음
        val day = when (t.toLocalDate()) {
            today -> "오늘"
            today.plusDays(1) -> "내일"
            today.minusDays(1) -> "어제"
            else -> "${t.monthValue}/${t.dayOfMonth}(${t.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN)})"
        }
        return "%s %02d:%02d".format(day, t.hour, t.minute)
    }

    fun kind(kind: ItemKind): String = if (kind == ItemKind.SHOULD_DO) "해야하는데" else "할 일"

    /** "일정 오늘 14:00 · 마감 12/5(금) 18:00 · 30분 · 🤖 pickle" */
    fun meta(item: Item, zone: ZoneId, now: Instant = Instant.now()): String {
        val parts = mutableListOf<String>()
        item.scheduledAt?.let { parts += "일정 ${dateTime(it, zone, now)}" }
        item.dueAt?.let { parts += "마감 ${dateTime(it, zone, now)}" }
        item.estimatedMinutes?.let { parts += "${it}분" }
        if (item.kind == ItemKind.SHOULD_DO) {
            val last = item.lastDoneAt
            parts += if (item.doneCount > 0 && last != null) "${item.doneCount}번 함 · 마지막 ${dateTime(last, zone, now)}" else "아직 안 해봄"
        }
        if (item.source != "app") parts += "🤖 ${item.source}"
        return parts.joinToString(" · ")
    }
}
