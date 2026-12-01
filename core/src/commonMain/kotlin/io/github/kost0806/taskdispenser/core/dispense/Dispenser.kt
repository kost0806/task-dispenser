package io.github.kost0806.taskdispenser.core.dispense

import io.github.kost0806.taskdispenser.core.format.HumanFormat
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import io.github.kost0806.taskdispenser.core.time.SEOUL
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** 점수 설정값. 써 보면서 체감에 맞게 조정한다 (docs/PLANNING.md 6장). */
data class DispenserConfig(
    val priorityPoints: Map<Priority, Double> = mapOf(
        Priority.TOP to 100.0,
        Priority.HIGH to 75.0,
        Priority.NORMAL to 50.0,
        Priority.LOW to 30.0,
        Priority.SOMEDAY to 10.0,
    ),
    /** 해야하는데는 같은 우선순위의 할 일보다 한 발 양보한다. */
    val shouldDoPriorityFactor: Double = 0.5,
    /** 일정 시각이 됐을 때(지금 해야 하는 일정) 가산점. */
    val scheduledNowPoints: Double = 200.0,
    /** 일정 시각 몇 분 전부터 후보에 올릴지. */
    val scheduledLead: Duration = 10.minutes,
    /** 일정 시각 이후 얼마 동안을 "지금 일정"으로 볼지. */
    val scheduledWindow: Duration = 60.minutes,
    /** 일정 시각이 한참 지났는데 아직 안 한 경우. */
    val missedSchedulePoints: Double = 60.0,
    /** 마감이 지난 경우. */
    val overduePoints: Double = 150.0,
    /** 마감 직전 최대 가산점. 남은 시간이 늘수록 지수적으로 줄어든다. */
    val dueMaxPoints: Double = 120.0,
    /** 마감 가산점 감쇠(시간). 36이면 24시간 전 ≈ 61점, 72시간 전 ≈ 16점. */
    val dueDecayHours: Double = 36.0,
    /** 해야하는데를 안 한 지 하루당 가산점. */
    val stalenessPointsPerDay: Double = 8.0,
    val stalenessMaxPoints: Double = 80.0,
    /** 해야하는데를 완료한 뒤 이 시간 동안은 다시 내보내지 않는다. */
    val shouldDoCooldown: Duration = 16.hours,
)

data class ScoreReason(val label: String, val points: Double) {
    val pointsInt: Int get() = points.roundToInt()
}

data class ScoredItem(val item: Item, val score: Double, val reasons: List<ScoreReason>) {
    val scoreInt: Int get() = score.roundToInt()

    /** "우선순위 최우선 +100 · 마감까지 3시간 +110" */
    fun explain(): String = reasons.joinToString(" · ") { "${it.label} +${it.pointsInt}" }
}

/**
 * 점수 매기기. 순수 함수라 앱(Android)과 봇 웹(JS)이 같은 결과를 낸다.
 * 뽑기는 이 점수로 후보를 정한다([Gacha]).
 */
class Dispenser(
    private val config: DispenserConfig = DispenserConfig(),
    private val zone: TimeZone = SEOUL,
) {
    /** 지금 뽑을 수 있는 항목을 점수순으로. */
    fun rank(items: Collection<Item>, now: Instant): List<ScoredItem> =
        items.mapNotNull { score(it, now) }
            .sortedWith(
                compareByDescending<ScoredItem> { it.score }
                    .thenBy(nullsLast()) { it.item.dueAt }
                    .thenBy { it.item.createdAt }
                    .thenBy { it.item.title },
            )

    /** 아직 시각이 안 된 일정 (다가오는 일정). */
    fun upcoming(items: Collection<Item>, now: Instant, within: Duration = 24.hours): List<Item> =
        items.filter {
            val at = it.scheduledAt
            it.isActive && at != null && at > now + config.scheduledLead && at <= now + within
        }.sortedBy { it.scheduledAt }

    /** 후보가 아니면 null. */
    fun score(item: Item, now: Instant): ScoredItem? {
        if (!item.isActive) return null
        val snoozed = item.snoozedUntil
        if (snoozed != null && snoozed > now) return null

        val scheduledAt = item.scheduledAt
        if (scheduledAt != null && now < scheduledAt - config.scheduledLead) return null // 아직 일정 전

        val lastDone = item.lastDoneAt
        if (item.kind == ItemKind.SHOULD_DO && lastDone != null && now < lastDone + config.shouldDoCooldown) {
            return null // 방금 했으니 잠깐 쉰다
        }

        val reasons = mutableListOf<ScoreReason>()

        // 1) 우선순위
        val base = config.priorityPoints.getValue(item.priority)
        reasons += if (item.kind == ItemKind.SHOULD_DO) {
            ScoreReason("해야하는데 · 우선순위 ${item.priority.label}", base * config.shouldDoPriorityFactor)
        } else {
            ScoreReason("우선순위 ${item.priority.label}", base)
        }

        // 2) 일정 시각
        if (scheduledAt != null) {
            reasons += if (now <= scheduledAt + config.scheduledWindow) {
                ScoreReason("지금 일정 (${HumanFormat.time(scheduledAt, zone)})", config.scheduledNowPoints)
            } else {
                ScoreReason("지난 일정 (${roughSpan(now - scheduledAt)} 전)", config.missedSchedulePoints)
            }
        }

        // 3) 마감
        val dueAt = item.dueAt
        if (dueAt != null) {
            val left = dueAt - now
            reasons += if (left.isNegative()) {
                ScoreReason("마감 지남 (${roughSpan(-left)})", config.overduePoints)
            } else {
                val hoursLeft = left.inWholeMinutes / 60.0
                ScoreReason("마감까지 ${roughSpan(left)}", config.dueMaxPoints * exp(-hoursLeft / config.dueDecayHours))
            }
        }

        // 4) 해야하는데: 오래 묵을수록 떠오른다
        if (item.kind == ItemKind.SHOULD_DO) {
            val since = lastDone ?: item.createdAt
            val days = (now - since).inWholeMinutes / (60.0 * 24)
            if (days > 0) {
                val label = if (lastDone == null) "${days.toInt()}일째 마음만" else "마지막으로 한 지 ${days.toInt()}일"
                reasons += ScoreReason(label, min(days * config.stalenessPointsPerDay, config.stalenessMaxPoints))
            }
        }

        return ScoredItem(item, reasons.sumOf { it.points }, reasons)
    }

    private fun roughSpan(d: Duration): String {
        val minutes = d.inWholeMinutes
        return when {
            minutes < 60 -> "${minutes}분"
            minutes < 48 * 60 -> "${minutes / 60}시간"
            else -> "${minutes / (60 * 24)}일"
        }
    }
}
