package io.github.kost0806.taskdispenser.server.mcp

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** MCP tools/list 에 노출하는 도구 정의(JSON Schema). */
object McpTools {
    private const val TIME_HINT =
        "시간대 포함 ISO-8601 (예: 2026-12-05T18:00:00+09:00). 날짜만(YYYY-MM-DD) 주면 마감은 그날 23:59, 일정은 09:00으로 봅니다."

    private val priority = prop("integer", "우선순위 1~5, 숫자가 클수록 중요: 1=언젠가, 2=낮음, 3=보통(기본), 4=높음, 5=최우선") {
        put("minimum", 1)
        put("maximum", 5)
    }
    private val id = prop("string", "항목 id (get_next / list_items 결과에 있음)")
    private val title = prop("string", "짧은 제목. 예: '분기 보고서 제출', '운동하기'")
    private val note = prop("string", "메모(선택)")

    val definitions: JsonArray = buildJsonArray {
        add(
            tool(
                "add_task",
                "마감이나 일정이 있는 구체적인 할 일을 추가합니다. 예: '금요일 6시까지 보고서 제출', '내일 2시 치과'.",
                listOf("title"),
                "title" to title,
                "priority" to priority,
                "due_at" to prop("string", "마감 시각. $TIME_HINT"),
                "scheduled_at" to prop("string", "이 시각에 할 일(일정 시작). 이 시각 전에는 배출되지 않습니다. $TIME_HINT"),
                "estimated_minutes" to prop("integer", "예상 소요 시간(분)"),
                "note" to note,
                "id" to prop("string", "멱등 키(선택). 같은 id로 다시 보내면 중복 생성되지 않습니다."),
            ),
        )
        add(
            tool(
                "add_should_do",
                "'아 운동해야 하는데'처럼 기한 없는 막연한 다짐(해야하는데)을 추가합니다. 오래 안 하면 점점 우선순위가 올라갑니다.",
                listOf("title"),
                "title" to title,
                "priority" to priority,
                "note" to note,
                "id" to prop("string", "멱등 키(선택)"),
            ),
        )
        add(
            tool(
                "capture",
                "사용자가 한 말을 그대로 던져 넣습니다. 할 일/해야하는데를 대충 자동 분류하고, 사용자가 앱에서 나중에 확인합니다. 구조화가 어려울 때만 쓰세요.",
                listOf("text"),
                "text" to prop("string", "사용자가 한 말 그대로. 예: '아 운동해야 하는데'"),
            ),
        )
        add(
            tool(
                "get_next",
                "지금 해야 할 일을 배출 순서(일정·마감·우선순위·묵은 정도 점수)대로 돌려줍니다. 첫 항목이 지금 할 일입니다.",
                emptyList(),
                "count" to prop("integer", "몇 개까지 볼지 (기본 1, 최대 20)") {
                    put("minimum", 1)
                    put("maximum", 20)
                },
            ),
        )
        add(
            tool(
                "list_items",
                "항목 목록을 봅니다.",
                emptyList(),
                "kind" to enumProp("종류", listOf("task", "should_do")),
                "status" to enumProp("상태 (기본 open)", listOf("open", "done", "dropped", "all")),
                "limit" to prop("integer", "최대 개수 (기본 30)"),
            ),
        )
        add(
            tool(
                "complete_item",
                "항목을 완료 처리합니다. 해야하는데는 '오늘 했다'로 기록만 되고 목록에 남습니다(final=true면 완전히 끝냄).",
                listOf("id"),
                "id" to id,
                "final" to prop("boolean", "해야하는데를 완전히 끝낼 때 true"),
            ),
        )
        add(
            tool(
                "snooze_item",
                "항목을 미룹니다. minutes 또는 until 중 하나를 주세요.",
                listOf("id"),
                "id" to id,
                "minutes" to prop("integer", "몇 분 미룰지"),
                "until" to prop("string", "언제까지 미룰지. $TIME_HINT"),
            ),
        )
        add(
            tool(
                "update_item",
                "항목을 수정합니다. 준 필드만 바뀝니다. 값을 지우려면 clear 에 필드명을 넣으세요.",
                listOf("id"),
                "id" to id,
                "title" to title,
                "kind" to enumProp("종류 변경 (해야하는데→할 일 승격 등)", listOf("task", "should_do")),
                "priority" to priority,
                "due_at" to prop("string", "마감 시각. $TIME_HINT"),
                "scheduled_at" to prop("string", "일정 시각. $TIME_HINT"),
                "estimated_minutes" to prop("integer", "예상 소요 시간(분)"),
                "note" to note,
                "status" to enumProp("상태", listOf("open", "done", "dropped")),
                "clear" to buildJsonObject {
                    put("type", "array")
                    put("description", "지울 필드 이름")
                    putJsonObject("items") {
                        put("type", "string")
                        putJsonArray("enum") { listOf("due_at", "scheduled_at", "note", "estimated_minutes").forEach { add(it) } }
                    }
                },
            ),
        )
        add(
            tool(
                "delete_item",
                "항목을 삭제합니다. 잘못 넣은 항목에만 쓰고, 안 하기로 한 일은 update_item(status=dropped)을 쓰세요.",
                listOf("id"),
                "id" to id,
            ),
        )
    }

    val names: Set<String> = definitions.map { (it as JsonObject).getValue("name").jsonPrimitive.content }.toSet()

    private fun tool(name: String, description: String, required: List<String>, vararg props: Pair<String, JsonObject>) =
        buildJsonObject {
            put("name", name)
            put("description", description)
            putJsonObject("inputSchema") {
                put("type", "object")
                putJsonObject("properties") { props.forEach { (k, v) -> put(k, v) } }
                if (required.isNotEmpty()) putJsonArray("required") { required.forEach { add(it) } }
                put("additionalProperties", false)
            }
        }

    private fun prop(type: String, description: String, extra: JsonObjectBuilder.() -> Unit = {}) =
        buildJsonObject {
            put("type", type)
            put("description", description)
            extra()
        }

    private fun enumProp(description: String, values: List<String>) = buildJsonObject {
        put("type", "string")
        put("description", description)
        putJsonArray("enum") { values.forEach { add(it) } }
    }
}
