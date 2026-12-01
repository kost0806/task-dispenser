package io.github.kost0806.taskdispenser.core.dispense

import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 배출 점수 설정값. 숫자를 바꿔가며 체감에 맞게 조정한다 (docs/PLANNING.md "배출 알고리즘" 참고).
 */
data class DispenserConfig(
    val priorityPoints: Map<Priority, Double> = mapOf(
        Priority.TOP to 100.0,
        Priority.HIGH to 75.0,
        Priority.NORMAL to 50.0,
        Priority.LOW to 30.0,
        Priority.SOMEDAY to 10.0,
    ),
    /** 해야하는데는 같은 우선순위의 테스크보다 한 발 양보한다. */
    val shouldDoPriorityFactor: Double = 0.5,
    /** 일정 시각이 되었을 때(지금 해야 하는 일정) 가산점. */
    val scheduledNowPoints: Double = 200.0,
    /** 일정 시각 몇 분 전부터 배출 대상에 올릴지. */
    val scheduledLeadMinutes: Long = 10,
    /** 일정 시각 이후 몇 분 동안을 "지금 일정"으로 볼지. */
    val scheduledWindowMinutes: Long = 60,
    /** 일정 시각이 한참 지났는데 아직 안 한 경우 가산점. */
    val missedSchedulePoints: Double = 60.0,
    /** 마감이 지난 경우 가산점. */
    val overduePoints: Double = 150.0,
    /** 마감 직전 최대 가산점. 남은 시간이 늘수록 지수적으로 줄어든다. */
    val dueMaxPoints: Double = 120.0,
    /** 마감 가산점 감쇠 상수(시간). 36이면 24h 전 ≈ 61점, 72h 전 ≈ 16점. */
    val dueDecayHours: Double = 36.0,
    /** 해야하는데를 안 한 지 하루당 가산점. */
    val stalenessPointsPerDay: Double = 8.0,
    val stalenessMaxPoints: Double = 80.0,
    /** 해야하는데를 했다고 체크한 뒤 이 시간 동안은 다시 내보내지 않는다. */
    val shouldDoCooldownHours: Long = 16,
)

data class ScoreReason(val label: String, val points: Double)

data class ScoredItem(val item: Item, val score: Double, val reasons: List<ScoreReason>) {
    val scoreInt: Int get() = score.roundToInt()

    /** "우선순위 최우선 (+100) · 마감까지 3시간 (+110)" 형태의 설명. */
    fun explain(): String = reasons.joinToString(" · ") { r ->
        val sign = if (r.points >= 0) "+" else ""
        "${r.label} ($sign${r.points.roundToInt()})"
    }
}

/**
 * "다음 할 일"을 하나씩 뽑아주는 배출기.
 *
 * 순수 함수로만 구성되어 있어서 앱(로컬)과 서버(봇용 API)가 같은 결과를 낸다.
 */
class Dispenser(
    private val config: DispenserConfig = DispenserConfig(),
    private val zone: ZoneId = ZoneId.of("Asia/Seoul"),
) {
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    /** 지금 배출 가능한 항목을 점수순으로 정렬. [skipIds]는 이번 세션에서 "다음 거"로 넘긴 항목. */
    fun rank(items: Collection<Item>, now: Instant, skipIds: Set<String> = emptySet()): List<ScoredItem> =
        items.asSequence()
            .filter { it.id !in skipIds }
            .mapNotNull { score(it, now) }
            .sortedWith(
                compareByDescending<ScoredItem> { it.score }
                    .thenBy(nullsLast()) { it.item.dueAt }
                    .thenBy { it.item.createdAt }
                    .thenBy { it.item.title },
            )
            .toList()

    fun next(items: Collection<Item>, now: Instant, skipIds: Set<String> = emptySet()): ScoredItem? =
        rank(items, now, skipIds).firstOrNull()

    /** 아직 시각이 안 된 일정(미리보기용). */
    fun upcoming(items: Collection<Item>, now: Instant, within: Duration = Duration.ofHours(24)): List<Item> =
        items.filter {
            it.isActive && it.scheduledAt != null &&
                it.scheduledAt.isAfter(now.plus(Duration.ofMinutes(config.scheduledLeadMinutes))) &&
                !it.scheduledAt.isAfter(now.plus(within))
        }.sortedBy { it.scheduledAt }

    /** 배출 대상이 아니면 null. */
    fun score(item: Item, now: Instant): ScoredItem? {
        if (!item.isActive) return null
        if (item.snoozedUntil != null && item.snoozedUntil.isAfter(now)) return null

        val scheduledAt = item.scheduledAt
        if (scheduledAt != null && now.isBefore(scheduledAt.minus(Duration.ofMinutes(config.scheduledLeadMinutes)))) {
            return null // 아직 일정 시각 전
        }

        if (item.kind == ItemKind.SHOULD_DO && item.lastDoneAt != null &&
            now.isBefore(item.lastDoneAt.plus(Duration.ofHours(config.shouldDoCooldownHours)))
        ) {
            return null // 방금 했으니 잠깐 쉬자
        }

        val reasons = mutableListOf<ScoreReason>()

        // 1) 우선순위
        val base = config.priorityPoints.getValue(item.priority)
        if (item.kind == ItemKind.SHOULD_DO) {
            reasons += ScoreReason("해야하는데 · 우선순위 ${item.priority.label}", base * config.shouldDoPriorityFactor)
        } else {
            reasons += ScoreReason("우선순위 ${item.priority.label}", base)
        }

        // 2) 일정 시각
        if (scheduledAt != null) {
            val windowEnd = scheduledAt.plus(Duration.ofMinutes(config.scheduledWindowMinutes))
            if (!now.isAfter(windowEnd)) {
                reasons += ScoreReason("지금 일정 (${timeFmt.format(scheduledAt.atZone(zone))})", config.scheduledNowPoints)
            } else {
                reasons += ScoreReason("지난 일정 (${formatSpan(Duration.between(scheduledAt, now))} 전)", config.missedSchedulePoints)
            }
        }

        // 3) 마감
        val dueAt = item.dueAt
        if (dueAt != null) {
            val left = Duration.between(now, dueAt)
            if (left.isNegative) {
                reasons += ScoreReason("마감 지남 (${formatSpan(left.negated())})", config.overduePoints)
            } else {
                val hoursLeft = left.toMinutes() / 60.0
                val pts = config.dueMaxPoints * exp(-hoursLeft / config.dueDecayHours)
                reasons += ScoreReason("마감까지 ${formatSpan(left)}", pts)
            }
        }

        // 4) 해야하는데: 오래 묵을수록 떠오른다
        if (item.kind == ItemKind.SHOULD_DO) {
            val since = item.lastDoneAt ?: item.createdAt
            val days = Duration.between(since, now).toMinutes() / (60.0 * 24)
            if (days > 0) {
                val pts = min(days * config.stalenessPointsPerDay, config.stalenessMaxPoints)
                val label = if (item.lastDoneAt == null) "${days.toInt()}일째 마음만" else "마지막으로 한 지 ${days.toInt()}일"
                reasons += ScoreReason(label, pts)
            }
        }

        return ScoredItem(item, reasons.sumOf { it.points }, reasons)
    }

    private fun formatSpan(d: Duration): String {
        val minutes = d.toMinutes()
        return when {
            minutes < 60 -> "${minutes}분"
            minutes < 48 * 60 -> "${minutes / 60}시간"
            else -> "${minutes / (60 * 24)}일"
        }
    }
}
