package io.github.kost0806.taskdispenser.core.model

import io.github.kost0806.taskdispenser.core.time.FlexibleTime
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/**
 * AI 비서가 JSON 한 번으로 여러 항목을 넣는 입력(봇 웹 /add 의 JSON 칸).
 * 칸을 하나씩 채우면 비서가 화면을 여러 번 읽고 눌러야 해서 느리고 사용량도 많이 든다.
 *
 * 받는 모양: `[{...}, {...}]`, `{...}`(하나), `{"items": [...]}`.
 * 항목 칸: title(필수), kind, priority, scheduled_at, due_at, estimated_minutes, note. 칸 이름은 넣기 폼과 같다.
 * 하나라도 틀리면 아무것도 넣지 않도록 전부 먼저 검사하고, 오류에는 몇 번째 항목인지 붙인다.
 */
object BulkInput {
    const val MAX_ITEMS = 50
    val FIELDS = listOf("title", "kind", "priority", "scheduled_at", "due_at", "estimated_minutes", "note")
    const val EXAMPLE = """[{"title":"치과 예약","kind":"task","priority":5,"due_at":"2026-12-05T18:00","estimated_minutes":30},{"title":"운동","kind":"should_do"}]"""

    private val json = Json { isLenient = false }
    private val KINDS = mapOf(
        "task" to ItemKind.TASK, "할 일" to ItemKind.TASK, "할일" to ItemKind.TASK,
        "should_do" to ItemKind.SHOULD_DO, "해야하는데" to ItemKind.SHOULD_DO,
    )

    fun parse(text: String): List<ItemInput> {
        if (text.isBlank()) throw ValidationException("JSON 칸이 비어 있어요. 예: $EXAMPLE")
        val root = try {
            json.parseToJsonElement(text.trim())
        } catch (e: SerializationException) {
            val why = e.message?.lineSequence()?.firstOrNull()?.take(120).orEmpty()
            throw ValidationException("JSON 형식이 틀렸어요. 따옴표·쉼표·괄호를 확인해 주세요. ($why)")
        }
        val list = items(root)
        if (list.isEmpty()) throw ValidationException("넣을 항목이 없어요. 예: $EXAMPLE")
        if (list.size > MAX_ITEMS) throw ValidationException("한 번에 ${MAX_ITEMS}개까지 넣을 수 있어요 (지금 ${list.size}개)")
        return list.mapIndexed { i, e -> one(i + 1, e) }
    }

    private fun items(root: JsonElement): List<JsonElement> = when {
        root is JsonArray -> root
        root is JsonObject && root.keys == setOf("items") ->
            root["items"] as? JsonArray ?: throw ValidationException("items 는 [ ] 목록이어야 해요")
        root is JsonObject -> listOf(root)
        else -> throw ValidationException("항목 목록 [{...}] 이나 항목 하나 {...} 를 넣어 주세요. 예: $EXAMPLE")
    }

    private fun one(n: Int, e: JsonElement): ItemInput {
        val o = e as? JsonObject ?: throw ValidationException("${n}번째 항목: { } 로 감싼 항목이어야 해요")
        val label = (o["title"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.take(20)
        val prefix = if (label.isNullOrEmpty()) "${n}번째 항목" else "${n}번째 항목($label)"
        try {
            val unknown = o.keys - FIELDS.toSet() - "id"
            if (unknown.isNotEmpty()) {
                throw ValidationException("모르는 칸이에요: ${unknown.joinToString()}. 쓸 수 있는 칸: ${FIELDS.joinToString()}")
            }
            val minutes = int(o["estimated_minutes"], "예상 시간은 숫자(분)로 써 주세요")
            val priority = int(o["priority"], "우선순위는 1~5 숫자로 써 주세요")
            return ItemInput(
                kind = kind(o["kind"]),
                title = ItemFactory.validTitle(string(o["title"], "title") ?: ""),
                priority = priority?.let { Priority.fromLevel(it).level },
                scheduledAt = FlexibleTime.parseOrNull(string(o["scheduled_at"], "scheduled_at"), dateOnlyTime = FlexibleTime.MORNING, field = "일정"),
                dueAt = FlexibleTime.parseOrNull(string(o["due_at"], "due_at"), field = "마감"),
                estimatedMinutes = ItemFactory.validEstimate(minutes),
                note = string(o["note"], "note"),
            )
        } catch (err: ValidationException) {
            throw ValidationException("$prefix: ${err.message}")
        }
    }

    private fun kind(e: JsonElement?): ItemKind {
        val key = string(e, "kind")?.trim()?.takeIf { it.isNotEmpty() } ?: return ItemKind.TASK
        return KINDS[key] ?: throw ValidationException("kind 는 \"task\"(할 일) 또는 \"should_do\"(해야하는데)예요 (받은 값: $key)")
    }

    private fun string(e: JsonElement?, field: String): String? = when {
        e == null || e is JsonNull -> null
        e is JsonPrimitive && e.isString -> e.content
        else -> throw ValidationException("$field 는 \"따옴표\"로 감싼 글자여야 해요")
    }

    private fun int(e: JsonElement?, message: String): Int? {
        if (e == null || e is JsonNull) return null
        val p = e as? JsonPrimitive ?: throw ValidationException(message)
        if (p.isString && p.content.isBlank()) return null
        return (if (p.isString) p.content.trim().toIntOrNull() else p.intOrNull) ?: throw ValidationException(message)
    }
}
