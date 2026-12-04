package io.github.kost0806.taskdispenser.app.widget

import io.github.kost0806.taskdispenser.app.ui.components.Ball
import io.github.kost0806.taskdispenser.core.dispense.CurrentDraw
import io.github.kost0806.taskdispenser.core.dispense.Dispenser
import io.github.kost0806.taskdispenser.core.dispense.DrawOutcome
import io.github.kost0806.taskdispenser.core.dispense.DrawState
import io.github.kost0806.taskdispenser.core.dispense.Gacha
import io.github.kost0806.taskdispenser.core.dispense.StaleReason
import io.github.kost0806.taskdispenser.core.format.HumanFormat
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import kotlinx.datetime.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

// 홈 화면 위젯이 그리는 값. 화면(Glance)과 떨어져 있어 단위 테스트로 본다.
// 상태·문구는 시안(design/src/components/widget.js 의 WIDGET_STATES, COPY)과 같다.

/** 위젯 상태. */
enum class Phase { BEFORE, DRAWING, DRAWN, DONE, STALE, OFFLINE, EMPTY, SIGNED_OUT }

/** 위젯 크기. 칸 수는 4열 홈 화면 기준. */
enum class WidgetSize(val cells: String) {
    /** 2×2 작게 */
    S("2×2"),

    /** 4×2 기본 */
    M("4×2"),

    /** 4×1 한 줄 */
    ROW("4×1"),
    ;

    companion object {
        /** 기본 크기는 폭 250dp·높이 140dp 이상. 높이가 모자라면 한 줄, 폭이 모자라면 작게(둘 다 모자라면 한 줄). */
        fun of(widthDp: Float, heightDp: Float): WidgetSize = when {
            heightDp < 140f -> ROW
            widthDp < 250f -> S
            else -> M
        }
    }
}

enum class MetaIcon { CALENDAR, FLAG, CLOCK, TIMER }

/** 일정·마감 시각 한 줄. 위젯은 분마다 새로 그리지 않아서 남은 시간 대신 시각을 쓴다. */
data class Meta(val icon: MetaIcon, val text: String, val urgent: Boolean = false)

/** 상태 알약. */
enum class Status(val label: String) { NOW("지금 일정"), OVERDUE("마감 지남"), REVIEW("확인 필요") }

/** 뽑힌 캡슐. */
data class DrawnCard(
    val itemId: String,
    val title: String,
    val level: Int,
    val levelLabel: String,
    val kind: ItemKind,
    val meta: Meta?,
    val status: Status?,
    /** "14:32" */
    val drawnAt: String,
    val fixed: Boolean,
    val rerollsLeft: Int,
)

data class WidgetModel(
    val phase: Phase,
    /** 기계 안 캡슐(점수순, 그다음 지금은 후보가 아닌 것). */
    val machine: List<Ball> = emptyList(),
    /** 이번에 뽑힐 수 있는 후보. 한 줄 위젯 그림과 "후보 N개". */
    val pool: List<Ball> = emptyList(),
    val drawn: DrawnCard? = null,
    /** 끝낸 직후: 끝낸 캡슐 제목. */
    val doneTitle: String? = null,
    /** 빈 기계: 다음 일정 "내일 14:00" 과 제목. */
    val nextAt: String? = null,
    val nextTitle: String? = null,
    /** 누른 뒤 잠깐 보여 주는 상태(뽑는 중·끝냈어요·뽑지 못했어요)가 끝나는 때. 그때 다시 그린다. 아니면 null. */
    val until: Instant? = null,
)

/** 위젯이 기억하는 것(누른 뒤 잠깐 보여 줄 상태). [WidgetMemory] 가 저장한다. 시각은 epoch 밀리초. */
data class WidgetMemo(
    /** 뽑는 중(트랜잭션을 기다리는 동안). */
    val drawingSince: Long? = null,
    /** 인터넷이 없어 뽑지 못한 때. */
    val failedAt: Long? = null,
    /** 위젯에서 완료를 누른 캡슐(되돌리기용). */
    val done: DoneMemo? = null,
)

data class DoneMemo(val itemId: String, val title: String, val at: Long)

object WidgetModels {
    /** 끝낸 직후 상태(되돌리기)는 30초 뒤 또는 다음에 뽑으면 끝나고 뽑기 전으로 돌아간다. */
    val DONE_FOR: Duration = 30.seconds

    /** "뽑지 못했어요"도 30분 뒤 또는 다음에 뽑으면 끝난다. */
    val FAILED_FOR: Duration = 30.minutes

    /** 뽑다가 앱이 죽어도 "뽑는 중"에 갇히지 않게. */
    val DRAWING_FOR: Duration = 1.minutes

    val signedOut = WidgetModel(Phase.SIGNED_OUT)

    fun build(
        items: List<Item>,
        state: DrawState?,
        memo: WidgetMemo,
        now: Instant,
        gacha: Gacha = Gacha(),
        dispenser: Dispenser = Dispenser(),
    ): WidgetModel {
        val ranked = dispenser.rank(items, now)
        val rankedIds = ranked.map { it.item.id }.toSet()
        val machine = (ranked.map { it.item } + items.filter { it.isActive && it.id !in rankedIds }).map { Ball(it.priority.level, it.kind) }
        val pool = gacha.pool(ranked).map { Ball(it.item.priority.level, it.item.kind) }
        val nowMs = now.toEpochMilliseconds()
        val lastDraw = state?.drawnAt ?: Long.MIN_VALUE
        // 누른 뒤의 상태는 그 뒤에 새로 뽑지 않았고(앱·피클 포함) 시간이 지나지 않았을 때만
        fun recent(at: Long?, within: Duration) = at != null && at > lastDraw && nowMs - at in 0 until within.inWholeMilliseconds
        fun until(at: Long, within: Duration) = Instant.fromEpochMilliseconds(at) + within

        val drawingSince = memo.drawingSince
        if (drawingSince != null && nowMs - drawingSince in 0 until DRAWING_FOR.inWholeMilliseconds) {
            return WidgetModel(Phase.DRAWING, machine, pool, until = until(drawingSince, DRAWING_FOR))
        }
        memo.done?.takeIf { recent(it.at, DONE_FOR) }?.let {
            return WidgetModel(Phase.DONE, machine, pool, doneTitle = it.title, until = until(it.at, DONE_FOR))
        }

        val current = gacha.current(items, state, now)
        if (current is CurrentDraw.Valid) return WidgetModel(Phase.DRAWN, machine, pool, drawn = card(current.outcome, now))
        if (ranked.isEmpty()) {
            val next = dispenser.upcoming(items, now).firstOrNull()
            val at = next?.scheduledAt
            return WidgetModel(Phase.EMPTY, nextAt = at?.let { HumanFormat.dateTime(it, now) }, nextTitle = next?.title.takeIf { at != null })
        }
        memo.failedAt?.takeIf { recent(it, FAILED_FOR) }?.let { return WidgetModel(Phase.OFFLINE, machine, pool, until = until(it, FAILED_FOR)) }
        if (current is CurrentDraw.Stale && current.reason == StaleReason.PUSHED_OUT) return WidgetModel(Phase.STALE, machine, pool)
        return WidgetModel(Phase.BEFORE, machine, pool)
    }

    fun card(o: DrawOutcome, now: Instant): DrawnCard {
        val item = o.picked.item
        val reasons = o.picked.reasons.map { it.label }
        val status = when {
            reasons.any { it.startsWith("지금 일정") } -> Status.NOW
            reasons.any { it.startsWith("마감 지남") } -> Status.OVERDUE
            item.needsReview -> Status.REVIEW
            else -> null
        }
        return DrawnCard(
            itemId = item.id,
            title = item.title,
            level = item.priority.level,
            levelLabel = item.priority.label,
            kind = item.kind,
            meta = meta(item, now),
            status = status,
            drawnAt = HumanFormat.time(Instant.fromEpochMilliseconds(o.state.drawnAt)),
            fixed = o.fixed,
            rerollsLeft = o.rerollsLeft,
        )
    }

    /** 일정 > 마감 > 해야하는데 기록 > 예상 시간. 없으면 null. */
    fun meta(item: Item, now: Instant): Meta? {
        item.scheduledAt?.let { return Meta(MetaIcon.CALENDAR, "일정 ${HumanFormat.dateTime(it, now)}") }
        item.dueAt?.let { return Meta(MetaIcon.FLAG, "마감 ${HumanFormat.dateTime(it, now)}", urgent = it <= now) }
        if (item.kind == ItemKind.SHOULD_DO) {
            val last = item.lastDoneAt
            val text = when {
                last == null || item.doneCount == 0 -> "아직 안 해봄"
                now - last >= 2.days -> "마지막으로 한 지 ${(now - last).inWholeDays}일"
                else -> "마지막 ${HumanFormat.dateTime(last, now)}"
            }
            return Meta(MetaIcon.CLOCK, text)
        }
        item.estimatedMinutes?.let { return Meta(MetaIcon.TIMER, "예상 ${it}분") }
        return null
    }
}

// ------------------------------------------------------------------ 문구 (시안의 COPY)

enum class CopyIcon { CHECK, INFO, ALERT }

/** 제목·설명 한 벌. 아이콘은 크기마다 보이는 곳만 그린다(작게·한 줄은 제목 아이콘만, 한 줄은 없음). */
data class WidgetCopy(
    val title: String,
    val caption: String,
    val titleIcon: CopyIcon? = null,
    val captionIcon: CopyIcon? = null,
    val danger: Boolean = false,
)

object WidgetCopies {
    /**
     * 뽑힌 캡슐이 아닌 상태의 제목·설명. 크기마다 들어가는 글자 수가 달라 짧은 문구를 따로 둔다.
     * [big]: 글자 130% 이상. 기본 크기도 한 줄 위젯의 짧은 문구를 쓴다.
     */
    fun of(model: WidgetModel, size: WidgetSize, big: Boolean): WidgetCopy {
        val n = model.pool.size
        val next = model.nextAt?.let { at -> model.nextTitle?.let { "$at $it" } }
        // m: 기본, s: 작게(없으면 m), row: 한 줄(없으면 m). 아이콘·danger 는 m(작게는 s) 것을 쓴다.
        val (m, s, row) = when (model.phase) {
            Phase.BEFORE -> Triple(
                WidgetCopy("뭐 할지 뽑아 볼까요?", "점수가 비슷한 할 일 ${n}개 중에서 하나가 나와요."),
                null,
                WidgetCopy("뽑아 볼까요?", "후보 ${n}개 중 하나"),
            )
            Phase.DRAWING -> Triple(
                WidgetCopy("뭐 할지 뽑아 볼까요?", "뽑는 중이에요."),
                null,
                WidgetCopy("뽑아 볼까요?", "뽑는 중이에요"),
            )
            Phase.DONE -> Triple(
                WidgetCopy("끝냈어요", model.doneTitle.orEmpty(), titleIcon = CopyIcon.CHECK),
                null,
                WidgetCopy("끝냈어요", model.doneTitle.orEmpty()),
            )
            Phase.STALE -> Triple(
                WidgetCopy("다시 뽑아 볼까요?", "더 급한 일이 생겨서 뽑힌 캡슐이 밀려났어요.", captionIcon = CopyIcon.INFO),
                WidgetCopy("밀려났어요", "더 급한 일이 생겨서 뽑힌 캡슐이 밀려났어요.", titleIcon = CopyIcon.INFO, captionIcon = CopyIcon.INFO),
                WidgetCopy("밀려났어요", "급한 일이 생겼어요"),
            )
            Phase.OFFLINE -> Triple(
                WidgetCopy("뽑지 못했어요", "인터넷 연결이 없어요. 연결되면 다시 눌러 주세요.", captionIcon = CopyIcon.ALERT, danger = true),
                WidgetCopy("뽑지 못했어요", "인터넷 연결이 없어요. 연결되면 다시 눌러 주세요.", titleIcon = CopyIcon.ALERT, captionIcon = CopyIcon.ALERT, danger = true),
                WidgetCopy("뽑지 못했어요", "인터넷이 끊겼어요"),
            )
            Phase.EMPTY -> Triple(
                WidgetCopy("뽑을 캡슐이 없어요", if (next != null) "다음 일정은 $next${eyo(next)}." else "들어온 할 일을 다 끝냈어요."),
                WidgetCopy("캡슐이 없어요", if (next != null) "다음 일정은 $next${eyo(next)}." else "들어온 할 일을 다 끝냈어요."),
                WidgetCopy("캡슐이 없어요", if (model.nextAt != null) "다음 일정 ${model.nextAt}" else "다 끝냈어요"),
            )
            Phase.SIGNED_OUT -> Triple(
                WidgetCopy("로그인이 필요해요", "앱에서 구글 계정으로 들어오면 여기서 바로 뽑을 수 있어요."),
                null,
                WidgetCopy("로그인이 필요해요", "앱에서 들어와 주세요"),
            )
            Phase.DRAWN -> error("뽑힌 캡슐은 문구 대신 캡슐 카드를 그린다")
        }
        return when (size) {
            WidgetSize.S -> s ?: m
            WidgetSize.ROW -> row.copy(titleIcon = m.titleIcon, captionIcon = m.captionIcon, danger = m.danger)
            WidgetSize.M -> if (big) row.copy(titleIcon = m.titleIcon, captionIcon = m.captionIcon, danger = m.danger) else m
        }
    }

    /** "~예요 / ~이에요": 마지막 글자에 받침이 있으면 이에요. 숫자는 읽는 소리로(1 일, 2 이 …). */
    fun eyo(word: String): String {
        val last = word.trimEnd().lastOrNull() ?: return "예요"
        val batchim = when (last) {
            in '가'..'힣' -> (last - '가') % 28 != 0
            in '0'..'9' -> last in "013678"
            in 'A'..'Z', in 'a'..'z' -> last.lowercaseChar() in "lmnr"
            else -> false
        }
        return if (batchim) "이에요" else "예요"
    }
}
