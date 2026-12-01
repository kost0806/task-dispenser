package io.github.kost0806.taskdispenser.core.model

import io.github.kost0806.taskdispenser.core.capture.QuickCapture
import kotlinx.datetime.Instant

/** 넣기 화면(앱)·넣기 폼(봇 웹)·인텐트에서 받은 값. 시각은 이미 해석된 [Instant]. */
data class ItemInput(
    val kind: ItemKind = ItemKind.TASK,
    val title: String,
    val priority: Int? = null,
    val scheduledAt: Instant? = null,
    val dueAt: Instant? = null,
    val estimatedMinutes: Int? = null,
    val note: String? = null,
)

/** 항목 만들기·고치기와 검증. 앱과 봇 웹이 같은 규칙을 쓴다. 실패하면 [ValidationException](한국어 문구). */
object ItemFactory {
    const val MAX_ESTIMATE_MINUTES = 24 * 60

    fun validTitle(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty()) throw ValidationException("제목을 써 주세요")
        if (t.length > Item.MAX_TITLE_LENGTH) throw ValidationException("제목은 ${Item.MAX_TITLE_LENGTH}자까지예요 (지금 ${t.length}자)")
        return t
    }

    fun validEstimate(minutes: Int?): Int? {
        if (minutes == null) return null
        if (minutes !in 1..MAX_ESTIMATE_MINUTES) throw ValidationException("예상 시간은 1~${MAX_ESTIMATE_MINUTES}분 사이로 써 주세요")
        return minutes
    }

    fun create(id: String, input: ItemInput, now: Instant, source: String = "app", needsReview: Boolean = false): Item = Item(
        id = id,
        kind = input.kind,
        title = validTitle(input.title),
        note = input.note?.trim()?.takeIf { it.isNotEmpty() },
        priority = input.priority?.let(Priority::fromLevel) ?: Priority.DEFAULT,
        dueAt = input.dueAt,
        scheduledAt = input.scheduledAt,
        estimatedMinutes = validEstimate(input.estimatedMinutes),
        source = source,
        needsReview = needsReview,
        createdAt = now,
        updatedAt = now,
    )

    /** 한 줄로 넣기: 자동 분류하고, 원문은 메모에 남기고, "확인 필요"를 붙인다. */
    fun fromCapture(id: String, text: String, now: Instant, source: String): Item {
        val r = QuickCapture.classify(text)
        return Item(
            id = id,
            kind = r.kind,
            title = validTitle(r.title),
            note = text.trim().takeIf { it != r.title },
            priority = r.priority,
            source = source,
            needsReview = true,
            createdAt = now,
            updatedAt = now,
        )
    }

    /** 고치기(앱 넣기 화면에서 저장). 저장하면 "확인 필요"는 사라진다. */
    fun edit(item: Item, input: ItemInput, now: Instant): Item = item.copy(
        kind = input.kind,
        title = validTitle(input.title),
        note = input.note?.trim()?.takeIf { it.isNotEmpty() },
        priority = input.priority?.let(Priority::fromLevel) ?: item.priority,
        dueAt = input.dueAt,
        scheduledAt = input.scheduledAt,
        estimatedMinutes = validEstimate(input.estimatedMinutes),
        needsReview = false,
        updatedAt = now,
    )
}
