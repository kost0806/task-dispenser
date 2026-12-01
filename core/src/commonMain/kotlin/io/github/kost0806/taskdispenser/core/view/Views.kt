package io.github.kost0806.taskdispenser.core.view

import io.github.kost0806.taskdispenser.core.dispense.DrawOutcome
import io.github.kost0806.taskdispenser.core.dispense.DrawState
import io.github.kost0806.taskdispenser.core.dispense.SnoozePreset
import io.github.kost0806.taskdispenser.core.format.HumanFormat
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.time.SEOUL
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** 화면(앱·봇 웹)이 그대로 그리는 값. 봇 웹에는 JSON 으로 넘어간다. */
@Serializable
data class FactView(val label: String, val value: String)

@Serializable
data class ReasonView(val label: String, val points: Int)

@Serializable
data class PoolView(val id: String, val title: String, val kind: String, val level: Int, val score: Int, val odds: Int)

@Serializable
data class DrawView(
    val itemId: String,
    val title: String,
    val kind: String,
    val kindLabel: String,
    val level: Int,
    val levelLabel: String,
    val note: String? = null,
    val source: String,
    val needsReview: Boolean,
    /** 마감·일정·예상 시간: [("마감", "오늘 23:59 · 9시간 27분 남음"), ...] */
    val facts: List<FactView>,
    val score: Int,
    val reasons: List<ReasonView>,
    val pool: List<PoolView>,
    val fixed: Boolean,
    /** 화면 한 줄: "점수가 비슷한 후보 3개 중에서 점수에 비례한 확률로 뽑았어요." */
    val why: String,
    val odds: Int,
    val rerollsLeft: Int,
    val drawnAt: Long,
    val drawnAtLabel: String,
)

@Serializable
data class DrawResultView(val state: DrawState, val view: DrawView)

/** status: none(뽑은 게 없음) | valid | stale. reason: finished | pushed_out */
@Serializable
data class CurrentView(val status: String, val reason: String? = null, val view: DrawView? = null)

@Serializable
data class RowView(
    val id: String,
    val title: String,
    val kind: String,
    val kindLabel: String,
    val level: Int,
    val levelLabel: String,
    val status: String,
    val meta: String,
    val needsReview: Boolean,
    val source: String,
)

@Serializable
data class SnoozeOptionView(val key: String, val label: String, val hint: String)

object Views {
    fun facts(item: Item, now: Instant, zone: TimeZone = SEOUL): List<FactView> = buildList {
        item.scheduledAt?.let { at ->
            val rel = if (at > now) " · ${HumanFormat.span(at - now)} 뒤" else ""
            add(FactView("일정", HumanFormat.dateTime(at, now, zone) + rel))
        }
        item.dueAt?.let { at ->
            val rel = if (at > now) " · ${HumanFormat.span(at - now)} 남음" else " · ${HumanFormat.span(now - at)} 지남"
            add(FactView("마감", HumanFormat.dateTime(at, now, zone) + rel))
        }
        item.estimatedMinutes?.let { add(FactView("예상 시간", "${it}분")) }
        if (item.kind.key == "should_do") {
            val last = item.lastDoneAt
            add(FactView("한 기록", if (item.doneCount > 0 && last != null) "${item.doneCount}번 · 마지막 ${HumanFormat.dateTime(last, now, zone)}" else "아직 안 해봄"))
        }
    }

    fun draw(o: DrawOutcome, now: Instant, zone: TimeZone = SEOUL): DrawView {
        val item = o.picked.item
        val odds = o.pool.firstOrNull { it.id == item.id }?.odds ?: 100
        val why = when {
            o.fixed -> when {
                o.picked.reasons.any { it.label.startsWith("지금 일정") } -> "일정 시각이 돼서 이번엔 확정이에요."
                o.picked.reasons.any { it.label.startsWith("마감 지남") } -> "마감이 지나서 이번엔 확정이에요."
                else -> "점수가 비슷한 다른 할 일이 없어서 확정이에요."
            }
            else -> "점수가 비슷한 후보 ${o.pool.size}개 중에서 점수에 비례한 확률로 뽑았어요."
        }
        return DrawView(
            itemId = item.id,
            title = item.title,
            kind = item.kind.key,
            kindLabel = item.kind.label,
            level = item.priority.level,
            levelLabel = item.priority.label,
            note = item.note,
            source = item.source,
            needsReview = item.needsReview,
            facts = facts(item, now, zone),
            score = o.picked.scoreInt,
            reasons = o.picked.reasons.map { ReasonView(it.label, it.points.roundToInt()) },
            pool = o.pool.map { e ->
                val s = e.scored
                PoolView(
                    id = e.id,
                    title = s?.item?.title ?: "(지금은 후보 아님)",
                    kind = s?.item?.kind?.key ?: "task",
                    level = s?.item?.priority?.level ?: 3,
                    score = s?.scoreInt ?: 0,
                    odds = e.odds,
                )
            },
            fixed = o.fixed,
            why = why,
            odds = odds,
            rerollsLeft = o.rerollsLeft,
            drawnAt = o.state.drawnAt,
            drawnAtLabel = HumanFormat.time(Instant.fromEpochMilliseconds(o.state.drawnAt), zone),
        )
    }

    fun row(item: Item, now: Instant, zone: TimeZone = SEOUL) = RowView(
        id = item.id,
        title = item.title,
        kind = item.kind.key,
        kindLabel = item.kind.label,
        level = item.priority.level,
        levelLabel = item.priority.label,
        status = item.status.key,
        meta = HumanFormat.meta(item, now, zone),
        needsReview = item.needsReview,
        source = item.source,
    )

    fun snoozeOptions(now: Instant, zone: TimeZone = SEOUL) =
        SnoozePreset.entries.map { SnoozeOptionView(it.key, it.label, it.hint(now, zone)) }
}
