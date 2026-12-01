package io.github.kost0806.taskdispenser.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/** 화면 표시용 포맷 모음. */
object Fmt {
    /** "오늘 14:00", "내일 09:00", "12/5(금) 18:00" */
    fun dateTime(instant: Instant, zone: ZoneId, now: Instant = Instant.now()): String {
        val t = instant.atZone(zone)
        val today: LocalDate = now.atZone(zone).toLocalDate() // LocalDate.ofInstant 는 API 34+ 라 쓰지 않음
        val day = when (t.toLocalDate()) {
            today -> "오늘"
            today.plusDays(1) -> "내일"
            today.minusDays(1) -> "어제"
            else -> "${t.monthValue}/${t.dayOfMonth}(${t.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN)})"
        }
        return "%s %02d:%02d".format(day, t.hour, t.minute)
    }

    fun kind(kind: ItemKind): String = if (kind == ItemKind.SHOULD_DO) "해야하는데" else "할 일"

    fun priority(p: Priority): String = "${p.label}(${p.level})"

    /** "일정 오늘 14:00 · 마감 12/5(금) 18:00 · 30분" */
    fun meta(item: Item, zone: ZoneId, now: Instant = Instant.now()): String {
        val parts = mutableListOf<String>()
        item.scheduledAt?.let { parts += "일정 ${dateTime(it, zone, now)}" }
        item.dueAt?.let { parts += "마감 ${dateTime(it, zone, now)}" }
        item.estimatedMinutes?.let { parts += "${it}분" }
        if (item.kind == ItemKind.SHOULD_DO) {
            parts += if (item.doneCount > 0 && item.lastDoneAt != null) {
                "${item.doneCount}번 함 · 마지막 ${dateTime(item.lastDoneAt!!, zone, now)}"
            } else {
                "아직 안 해봄"
            }
        }
        if (item.source != "app") parts += "🤖 ${item.source}"
        return parts.joinToString(" · ")
    }

    @Composable
    fun priorityColor(p: Priority): Color = when (p) {
        // 임시 색. 디자인 시스템의 heat 토큰으로 교체 예정.
        Priority.TOP -> MaterialTheme.colorScheme.error
        Priority.HIGH -> MaterialTheme.colorScheme.tertiary
        Priority.NORMAL -> MaterialTheme.colorScheme.primary
        Priority.LOW -> MaterialTheme.colorScheme.secondary
        Priority.SOMEDAY -> MaterialTheme.colorScheme.outline
    }
}
