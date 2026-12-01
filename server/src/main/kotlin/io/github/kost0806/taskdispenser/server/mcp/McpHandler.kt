package io.github.kost0806.taskdispenser.server.mcp

import io.github.kost0806.taskdispenser.core.api.ApiJson
import io.github.kost0806.taskdispenser.core.api.CreateItemRequest
import io.github.kost0806.taskdispenser.core.api.ItemCommands
import io.github.kost0806.taskdispenser.core.api.ItemDto
import io.github.kost0806.taskdispenser.core.api.NextResponse
import io.github.kost0806.taskdispenser.core.api.SnoozeRequest
import io.github.kost0806.taskdispenser.core.api.UpdateItemRequest
import io.github.kost0806.taskdispenser.core.api.ValidationException
import io.github.kost0806.taskdispenser.core.api.toDto
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import io.github.kost0806.taskdispenser.server.DispenserService
import io.github.kost0806.taskdispenser.server.NotFoundException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * MCP(Model Context Protocol) 서버 — Streamable HTTP 전송의 최소 구현.
 *
 * `POST /mcp` 로 JSON-RPC 2.0 메시지 하나를 받아 JSON 응답 하나를 돌려준다(SSE 스트리밍 없음).
 * 지원 메서드: initialize, ping, tools/list, tools/call (+ "notifications/..." 알림은 202로 무시).
 *
 * Claude, ChatGPT 등 MCP를 지원하는 에이전트는 이 엔드포인트만 등록하면 할 일을 넣고 꺼낼 수 있다.
 */
class McpHandler(private val service: DispenserService) {
    private val pretty = Json(ApiJson) { prettyPrint = true }

    /** @return 응답 JSON 문자열. 알림(notification)이면 null. */
    fun handle(body: String, source: String): String? {
        val msg = try {
            ApiJson.parseToJsonElement(body)
        } catch (e: SerializationException) {
            return error(JsonNull, PARSE_ERROR, "JSON 파싱 실패").toString()
        }
        if (msg !is JsonObject) return error(JsonNull, INVALID_REQUEST, "단일 JSON-RPC 객체만 지원합니다").toString()

        val id = msg["id"]
        val method = (msg["method"] as? JsonPrimitive)?.content
            ?: return error(id ?: JsonNull, INVALID_REQUEST, "method가 없습니다").toString()

        if (id == null) return null // notification (notifications/initialized 등)

        val params = msg["params"] as? JsonObject ?: JsonObject(emptyMap())
        val response = when (method) {
            "initialize" -> result(id, initialize(params))
            "ping" -> result(id, JsonObject(emptyMap()))
            "tools/list" -> result(id, buildJsonObject { put("tools", McpTools.definitions) })
            "tools/call" -> {
                val name = (params["name"] as? JsonPrimitive)?.content
                    ?: return error(id, INVALID_PARAMS, "params.name이 필요합니다").toString()
                if (name !in McpTools.names) return error(id, INVALID_PARAMS, "알 수 없는 도구: $name").toString()
                val args = params["arguments"] as? JsonObject ?: JsonObject(emptyMap())
                result(id, callTool(name, args, source))
            }
            else -> error(id, METHOD_NOT_FOUND, "지원하지 않는 메서드: $method")
        }
        return response.toString()
    }

    private fun initialize(params: JsonObject): JsonObject {
        val requested = (params["protocolVersion"] as? JsonPrimitive)?.content
        val version = if (requested in SUPPORTED_VERSIONS) requested!! else SUPPORTED_VERSIONS.first()
        return buildJsonObject {
            put("protocolVersion", version)
            putJsonObject("capabilities") { putJsonObject("tools") { put("listChanged", false) } }
            putJsonObject("serverInfo") {
                put("name", "task-dispenser")
                put("version", "0.1.0")
            }
            put("instructions", INSTRUCTIONS)
        }
    }

    private fun callTool(name: String, args: JsonObject, source: String): JsonObject = try {
        val text = when (name) {
            "add_task" -> {
                val req = decode(CreateItemRequest.serializer(), args).copy(kind = ItemKind.TASK)
                created(service.create(req, source))
            }
            "add_should_do" -> {
                val req = decode(CreateItemRequest.serializer(), args).copy(kind = ItemKind.SHOULD_DO)
                created(service.create(req, source))
            }
            "capture" -> {
                val text = args.string("text") ?: throw ValidationException("text가 필요합니다")
                val item = service.capture(text, source)
                "받았어요 📥 (앱에서 한 번 확인 필요) ${ItemCommands.summarize(item, service.zone)}\n${json(item)}"
            }
            "get_next" -> {
                val count = args["count"]?.jsonPrimitive?.intOrNull ?: 1
                val next = service.next(count)
                buildString {
                    appendLine(next.message)
                    next.items.forEachIndexed { i, n ->
                        appendLine("${i + 1}. ${n.item.title} [id=${n.item.id}] — ${n.explanation}")
                    }
                    if (next.upcoming.isNotEmpty()) {
                        appendLine("이후 일정: " + next.upcoming.joinToString(", ") { "${it.title}(${it.scheduledAt})" })
                    }
                    append(pretty.encodeToString(NextResponse.serializer(), next))
                }
            }
            "list_items" -> {
                val kind = args.string("kind")?.let {
                    when (it) {
                        "task" -> ItemKind.TASK
                        "should_do" -> ItemKind.SHOULD_DO
                        else -> throw ValidationException("kind는 task 또는 should_do")
                    }
                }
                val status = when (val s = args.string("status") ?: "open") {
                    "open" -> ItemStatus.OPEN
                    "done" -> ItemStatus.DONE
                    "dropped" -> ItemStatus.DROPPED
                    "all" -> null
                    else -> throw ValidationException("status는 open/done/dropped/all")
                }
                val limit = args["limit"]?.jsonPrimitive?.intOrNull ?: 30
                val items = service.list(kind, status, limit)
                if (items.isEmpty()) {
                    "해당하는 항목이 없어요."
                } else {
                    items.joinToString("\n") { "- ${ItemCommands.summarize(it, service.zone)} [id=${it.id}]" } +
                        "\n" + pretty.encodeToString(ListSerializer(ItemDto.serializer()), items.map { it.toDto(service.zone) })
                }
            }
            "complete_item" -> {
                val final = args["final"]?.jsonPrimitive?.booleanOrNull ?: false
                val item = service.complete(args.requireId(), final)
                val msg = if (item.kind == ItemKind.SHOULD_DO && item.status == ItemStatus.OPEN) {
                    "기록했어요 💪 (${item.doneCount}번째) ${item.title}"
                } else {
                    "완료 ✅ ${item.title}"
                }
                "$msg\n${json(item)}"
            }
            "snooze_item" -> {
                val req = SnoozeRequest(minutes = args["minutes"]?.jsonPrimitive?.intOrNull, until = args.string("until"))
                val item = service.snooze(args.requireId(), req)
                "미뤘어요 ⏰ ${item.title} → ${item.snoozedUntil?.let { ItemCommands.shortTime(it, service.zone) }}\n${json(item)}"
            }
            "update_item" -> {
                val req = decode(UpdateItemRequest.serializer(), args)
                val item = service.update(args.requireId(), req)
                "수정했어요 ✏️ ${ItemCommands.summarize(item, service.zone)}\n${json(item)}"
            }
            "delete_item" -> {
                val item = service.delete(args.requireId())
                "삭제했어요 🗑️ ${item.title}"
            }
            else -> throw ValidationException("알 수 없는 도구: $name")
        }
        toolResult(text, isError = false)
    } catch (e: ValidationException) {
        toolResult("입력 오류: ${e.message}", isError = true)
    } catch (e: NotFoundException) {
        toolResult(e.message ?: "찾을 수 없음", isError = true)
    } catch (e: SerializationException) {
        toolResult("인자 형식 오류: ${e.message}", isError = true)
    } catch (e: IllegalArgumentException) {
        toolResult("입력 오류: ${e.message}", isError = true)
    }

    private fun created(r: DispenserService.CreateResult): String {
        val head = if (r.created) "추가했어요 ✅" else "이미 있는 항목이에요 (같은 id)"
        return "$head ${ItemCommands.summarize(r.item, service.zone)}\n${json(r.item)}"
    }

    private fun json(item: Item): String = pretty.encodeToString(ItemDto.serializer(), item.toDto(service.zone))

    private fun <T> decode(serializer: KSerializer<T>, args: JsonObject): T = ApiJson.decodeFromJsonElement(serializer, args)

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject.requireId(): String = string("id") ?: throw ValidationException("id가 필요합니다")

    private fun toolResult(text: String, isError: Boolean) = buildJsonObject {
        putJsonArray("content") {
            add(
                buildJsonObject {
                    put("type", "text")
                    put("text", text)
                },
            )
        }
        put("isError", isError)
    }

    private fun result(id: JsonElement, result: JsonElement) = buildJsonObject {
        put("jsonrpc", "2.0")
        put("id", id)
        put("result", result)
    }

    private fun error(id: JsonElement, code: Int, message: String) = buildJsonObject {
        put("jsonrpc", "2.0")
        put("id", id)
        putJsonObject("error") {
            put("code", code)
            put("message", message)
        }
    }

    companion object {
        const val PARSE_ERROR = -32700
        const val INVALID_REQUEST = -32600
        const val METHOD_NOT_FOUND = -32601
        const val INVALID_PARAMS = -32602

        /** 앞쪽이 최신. 클라이언트가 요청한 버전을 지원하면 그대로, 아니면 최신으로 응답. */
        val SUPPORTED_VERSIONS = listOf("2025-11-25", "2025-06-18", "2025-03-26", "2024-11-05")

        val INSTRUCTIONS = """
            사용자의 할 일 앱 '지금 뭐해?'(task-dispenser)입니다.
            - 마감/일정이 있는 구체적인 일은 add_task, "운동해야 하는데" 같은 막연한 다짐은 add_should_do 로 넣으세요.
            - 분류가 애매하면 capture 에 사용자가 한 말을 그대로 넣으세요.
            - 우선순위(priority)는 1~5이고 숫자가 클수록 중요합니다(5=최우선, 3=보통). 사용자가 "급해/중요해"라고 하면 4~5.
            - 시각은 반드시 시간대 포함 ISO-8601(예: 2026-12-05T18:00:00+09:00)로 바꿔서 넣으세요. "내일 오후 3시" 같은 표현은 직접 계산하세요.
            - "다음에 뭐 해?"에는 get_next 결과의 첫 항목을 알려주세요.
        """.trimIndent()
    }
}

