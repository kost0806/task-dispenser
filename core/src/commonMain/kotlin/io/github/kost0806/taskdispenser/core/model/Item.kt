package io.github.kost0806.taskdispenser.core.model

import kotlinx.datetime.Instant
import kotlin.time.Duration

/** 항목 종류. key 는 Firestore 문서에 저장되는 값. */
enum class ItemKind(val key: String, val label: String) {
    /** 할 일: 일정·마감이 있는 구체적인 일. 끝내면 사라진다. */
    TASK("task", "할 일"),

    /** 해야하는데: "아 운동해야 하는데" 같은 기한 없는 다짐. 완료해도 남아 있고, 오래 안 하면 점점 떠오른다. */
    SHOULD_DO("should_do", "해야하는데"),
    ;

    companion object {
        fun fromKey(key: String?): ItemKind = entries.firstOrNull { it.key == key } ?: TASK
    }
}

enum class ItemStatus(val key: String) {
    OPEN("open"),
    DONE("done"),

    /** 안 하기로 함(그만두기). 기록은 남긴다. */
    DROPPED("dropped"),
    ;

    companion object {
        fun fromKey(key: String?): ItemStatus = entries.firstOrNull { it.key == key } ?: OPEN
    }
}

/** 우선순위 5단계. **숫자가 클수록 중요하다**: 1 언젠가 ~ 5 최우선. 캡슐 색은 등급색(회색·초록·파랑·보라·골드). */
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
                ?: throw ValidationException("우선순위는 1(언젠가)~5(최우선) 사이여야 해요 (받은 값: $level)")

        /** 저장된 값이 이상해도 화면이 깨지지 않게 보통(3)으로 받는다. */
        fun fromLevelOrDefault(level: Int?): Priority = entries.firstOrNull { it.level == level } ?: DEFAULT
    }
}

/** 입력 검증 실패. message 는 사람(또는 봇)에게 그대로 보여 줄 한국어. */
class ValidationException(message: String) : IllegalArgumentException(message)

/**
 * 할 일과 해야하는데를 하나의 모델로 다룬다. 점수·뽑기·저장이 단순해진다.
 * 시각은 모두 [Instant](절대 시각)로 두고, 표시·입력할 때만 서울 시간으로 바꾼다.
 */
data class Item(
    val id: String,
    val kind: ItemKind,
    val title: String,
    val note: String? = null,
    val priority: Priority = Priority.DEFAULT,
    /** 마감. 가까워질수록 점수가 오른다. */
    val dueAt: Instant? = null,
    /** 일정(시작) 시각. 이 시각 10분 전부터 후보에 오르고, 되면 가장 먼저 나온다. */
    val scheduledAt: Instant? = null,
    val estimatedMinutes: Int? = null,
    val status: ItemStatus = ItemStatus.OPEN,
    /** 미루기: 이 시각까지는 뽑지 않는다. */
    val snoozedUntil: Instant? = null,
    /** 해야하는데를 마지막으로 한 시각. */
    val lastDoneAt: Instant? = null,
    val doneCount: Int = 0,
    /** 누가 넣었는지: app, share, intent, 또는 연결된 기기 이름(pickle 등). */
    val source: String = "app",
    /** 봇·공유로 대충 들어와서 사람이 한 번 확인해야 함. */
    val needsReview: Boolean = false,
    val createdAt: Instant,
    val updatedAt: Instant,
    val completedAt: Instant? = null,
) {
    val isActive: Boolean get() = status == ItemStatus.OPEN

    /**
     * 완료.
     * - 할 일: DONE 으로 바뀐다.
     * - 해야하는데: 기록(횟수·마지막 시각)만 남고 목록에 계속 있다. [final] 이면 완전히 끝낸다.
     */
    fun complete(now: Instant, final: Boolean = false): Item =
        if (kind == ItemKind.SHOULD_DO && !final) {
            copy(lastDoneAt = now, doneCount = doneCount + 1, snoozedUntil = null, needsReview = false, updatedAt = now)
        } else {
            copy(
                status = ItemStatus.DONE, completedAt = now, lastDoneAt = now, doneCount = doneCount + 1,
                snoozedUntil = null, needsReview = false, updatedAt = now,
            )
        }

    fun snooze(until: Instant, now: Instant): Item = copy(snoozedUntil = until, updatedAt = now)

    fun snooze(duration: Duration, now: Instant): Item = snooze(now + duration, now)

    fun drop(now: Instant): Item = copy(status = ItemStatus.DROPPED, completedAt = now, updatedAt = now)

    fun reopen(now: Instant): Item = copy(status = ItemStatus.OPEN, completedAt = null, updatedAt = now)

    companion object {
        const val MAX_TITLE_LENGTH = 200
    }
}
