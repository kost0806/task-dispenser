package io.github.kost0806.taskdispenser.core.api

import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import io.github.kost0806.taskdispenser.core.model.Priority
import io.github.kost0806.taskdispenser.core.time.FlexibleTime
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

/** 요청 검증 실패. 서버에서는 400으로, MCP에서는 isError 결과로 바뀐다. */
class ValidationException(message: String) : IllegalArgumentException(message)

/** 요청 DTO → 모델 변환과 검증. 서버와 앱이 같은 규칙을 쓰도록 core에 둔다. */
object ItemCommands {
    const val CLEARABLE_DUE = "due_at"
    const val CLEARABLE_SCHEDULED = "scheduled_at"
    const val CLEARABLE_NOTE = "note"
    const val CLEARABLE_ESTIMATE = "estimated_minutes"
    private val CLEARABLE = setOf(CLEARABLE_DUE, CLEARABLE_SCHEDULED, CLEARABLE_NOTE, CLEARABLE_ESTIMATE)

    fun create(req: CreateItemRequest, now: Instant, zone: ZoneId, source: String): Item {
        val title = validTitle(req.title)
        return Item(
            id = req.id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
            kind = req.kind,
            title = title,
            note = req.note?.trim()?.takeIf { it.isNotEmpty() },
            priority = req.priority?.let(::validPriority) ?: Priority.DEFAULT,
            dueAt = parseTime(req.dueAt, zone, "due_at"),
            // 일정 시각에 날짜만 오면 그날 아침 9시로 본다.
            scheduledAt = parseTime(req.scheduledAt, zone, "scheduled_at", LocalTime.of(9, 0)),
            estimatedMinutes = req.estimatedMinutes?.let(::validEstimate),
            source = source,
            createdAt = now,
            updatedAt = now,
        )
    }

    fun update(item: Item, req: UpdateItemRequest, now: Instant, zone: ZoneId): Item {
        val unknown = req.clear.filterNot { it in CLEARABLE }
        if (unknown.isNotEmpty()) throw ValidationException("clear에 넣을 수 없는 필드: $unknown (가능: $CLEARABLE)")

        var out = item.copy(
            title = req.title?.let(::validTitle) ?: item.title,
            kind = req.kind ?: item.kind,
            note = req.note?.trim() ?: item.note,
            priority = req.priority?.let(::validPriority) ?: item.priority,
            dueAt = parseTime(req.dueAt, zone, "due_at") ?: item.dueAt,
            scheduledAt = parseTime(req.scheduledAt, zone, "scheduled_at", LocalTime.of(9, 0)) ?: item.scheduledAt,
            estimatedMinutes = req.estimatedMinutes?.let(::validEstimate) ?: item.estimatedMinutes,
            needsReview = false,
            updatedAt = now,
        )
        if (CLEARABLE_DUE in req.clear) out = out.copy(dueAt = null)
        if (CLEARABLE_SCHEDULED in req.clear) out = out.copy(scheduledAt = null)
        if (CLEARABLE_NOTE in req.clear) out = out.copy(note = null)
        if (CLEARABLE_ESTIMATE in req.clear) out = out.copy(estimatedMinutes = null)

        req.status?.let { status ->
            out = when (status) {
                item.status -> out
                ItemStatus.OPEN -> out.reopen(now)
                ItemStatus.DONE -> out.complete(now, final = true)
                ItemStatus.DROPPED -> out.drop(now)
            }
        }
        return out
    }

    fun snoozeUntil(req: SnoozeRequest, now: Instant, zone: ZoneId): Instant {
        val until = parseTime(req.until, zone, "until", LocalTime.of(9, 0))
        return when {
            until != null -> until
            req.minutes != null -> {
                if (req.minutes !in 1..(60 * 24 * 30)) throw ValidationException("minutes는 1~43200 사이여야 합니다")
                now.plusSeconds(req.minutes * 60L)
            }
            else -> throw ValidationException("minutes 또는 until 중 하나는 필요합니다")
        }
    }

    /** 사람이 읽을 한 줄 요약. 봇 응답에 그대로 써도 되게. */
    fun summarize(item: Item, zone: ZoneId): String {
        val kindLabel = if (item.kind == ItemKind.SHOULD_DO) "해야하는데" else "할 일"
        val parts = mutableListOf("[$kindLabel·${item.priority.label}] ${item.title}")
        item.scheduledAt?.let { parts += "일정 ${shortTime(it, zone)}" }
        item.dueAt?.let { parts += "마감 ${shortTime(it, zone)}" }
        item.estimatedMinutes?.let { parts += "${it}분 예상" }
        return parts.joinToString(" · ")
    }

    fun shortTime(instant: Instant, zone: ZoneId): String {
        val t = instant.atZone(zone)
        return "%d/%d %02d:%02d".format(t.monthValue, t.dayOfMonth, t.hour, t.minute)
    }

    private fun validTitle(title: String): String {
        val t = title.trim()
        if (t.isEmpty()) throw ValidationException("title은 비어 있을 수 없습니다")
        if (t.length > Item.MAX_TITLE_LENGTH) throw ValidationException("title은 ${Item.MAX_TITLE_LENGTH}자 이하여야 합니다")
        return t
    }

    private fun validPriority(p: Int): Priority =
        if (p in Priority.MIN_LEVEL..Priority.MAX_LEVEL) {
            Priority.fromLevel(p)
        } else {
            throw ValidationException("priority는 1(언젠가)~5(최우선) 사이여야 합니다. 숫자가 클수록 중요합니다")
        }

    private fun validEstimate(m: Int): Int =
        if (m in 1..(60 * 24)) m else throw ValidationException("estimated_minutes는 1~1440 사이여야 합니다")

    private fun parseTime(text: String?, zone: ZoneId, field: String, dateOnlyTime: LocalTime = FlexibleTime.END_OF_DAY): Instant? =
        try {
            FlexibleTime.parseOrNull(text, zone, dateOnlyTime)
        } catch (e: IllegalArgumentException) {
            throw ValidationException("$field: ${e.message}")
        }
}
