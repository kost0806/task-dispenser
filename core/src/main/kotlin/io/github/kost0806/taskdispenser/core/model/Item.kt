package io.github.kost0806.taskdispenser.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant

/** 항목 종류. */
@Serializable
enum class ItemKind {
    /** 테스크: 일정·마감이 있는 구체적인 일. 끝내면 사라진다. */
    @SerialName("task")
    TASK,

    /** 해야하는데: "아 운동해야 하는데" 같은 막연한 다짐. 했다고 체크해도 남아 있고, 오래 안 하면 점점 떠오른다. */
    @SerialName("should_do")
    SHOULD_DO,
}

@Serializable
enum class ItemStatus {
    @SerialName("open")
    OPEN,

    @SerialName("done")
    DONE,

    /** 안 하기로 함(포기/보류). 기록은 남긴다. */
    @SerialName("dropped")
    DROPPED,
}

/**
 * 우선순위 5단계. **숫자가 클수록 중요하다** — 슬라이더 왼쪽(1, 언젠가)에서 오른쪽(5, 최우선)으로.
 */
enum class Priority(val level: Int, val label: String) {
    SOMEDAY(1, "언젠가"),
    LOW(2, "낮음"),
    NORMAL(3, "보통"),
    HIGH(4, "높음"),
    TOP(5, "최우선"),
    ;

    companion object {
        val DEFAULT = NORMAL
        const val MIN_LEVEL = 1
        const val MAX_LEVEL = 5

        fun fromLevel(level: Int): Priority =
            entries.firstOrNull { it.level == level }
                ?: throw IllegalArgumentException("priority는 1(언젠가)~5(최우선) 사이여야 합니다 (받은 값: $level)")
    }
}

/**
 * 테스크와 해야하는데를 하나의 모델로 다룬다. 배출기·동기화·API를 단순하게 유지하기 위해서다.
 *
 * 시간은 모두 [Instant](UTC 기준 절대 시각)로 저장하고, 표시·입력할 때만 시간대를 적용한다.
 */
data class Item(
    val id: String,
    val kind: ItemKind,
    val title: String,
    val note: String? = null,
    val priority: Priority = Priority.DEFAULT,
    /** 마감 시각. 가까워질수록 배출 점수가 올라간다. */
    val dueAt: Instant? = null,
    /** 일정(시작) 시각. 이 시각 전에는 배출하지 않고, 이 시각이 되면 최우선으로 배출한다. */
    val scheduledAt: Instant? = null,
    val estimatedMinutes: Int? = null,
    val status: ItemStatus = ItemStatus.OPEN,
    /** 미루기: 이 시각까지는 배출하지 않는다. */
    val snoozedUntil: Instant? = null,
    /** 해야하는데를 마지막으로 실천한 시각. */
    val lastDoneAt: Instant? = null,
    /** 해야하는데를 실천한 횟수. */
    val doneCount: Int = 0,
    /** 누가 만들었는지: "app", "pickle", "mcp" 등. API 토큰 이름이 들어간다. */
    val source: String = "app",
    /** 봇이 대충 던져 넣은 항목이라 사람이 한번 확인해야 함. */
    val needsReview: Boolean = false,
    val createdAt: Instant,
    val updatedAt: Instant,
    val completedAt: Instant? = null,
    /** 동기화를 위한 삭제 표시(tombstone). */
    val deleted: Boolean = false,
) {
    val isActive: Boolean get() = !deleted && status == ItemStatus.OPEN

    /**
     * 완료 처리.
     * - 테스크: DONE으로 바뀐다.
     * - 해야하는데: 기본적으로 "오늘 했다"만 기록하고 계속 남는다. [final]이 true면 완전히 끝낸다.
     */
    fun complete(now: Instant, final: Boolean = false): Item =
        if (kind == ItemKind.SHOULD_DO && !final) {
            copy(
                lastDoneAt = now,
                doneCount = doneCount + 1,
                snoozedUntil = null,
                needsReview = false,
                updatedAt = now,
            )
        } else {
            copy(
                status = ItemStatus.DONE,
                completedAt = now,
                lastDoneAt = now,
                doneCount = doneCount + 1,
                snoozedUntil = null,
                needsReview = false,
                updatedAt = now,
            )
        }

    fun snooze(until: Instant, now: Instant): Item = copy(snoozedUntil = until, updatedAt = now)

    fun snooze(duration: Duration, now: Instant): Item = snooze(now.plus(duration), now)

    fun drop(now: Instant): Item = copy(status = ItemStatus.DROPPED, completedAt = now, updatedAt = now)

    fun reopen(now: Instant): Item = copy(status = ItemStatus.OPEN, completedAt = null, updatedAt = now)

    fun markDeleted(now: Instant): Item = copy(deleted = true, updatedAt = now)

    /** 해야하는데 → 테스크로 승격 ("이번 주 토요일 10시에 헬스장 가기"). */
    fun promoteToTask(now: Instant, dueAt: Instant? = this.dueAt, scheduledAt: Instant? = this.scheduledAt): Item =
        copy(kind = ItemKind.TASK, dueAt = dueAt, scheduledAt = scheduledAt, needsReview = false, updatedAt = now)

    companion object {
        const val MAX_TITLE_LENGTH = 200
    }
}
