package io.github.kost0806.taskdispenser.server

import io.github.kost0806.taskdispenser.core.api.ApiJson
import io.github.kost0806.taskdispenser.core.api.ItemDto
import io.github.kost0806.taskdispenser.core.api.ItemListResponse
import io.github.kost0806.taskdispenser.core.api.NextResponse
import io.github.kost0806.taskdispenser.core.api.SyncPullResponse
import io.github.kost0806.taskdispenser.core.api.SyncPushRequest
import io.github.kost0806.taskdispenser.core.api.SyncPushResponse
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import io.github.kost0806.taskdispenser.server.auth.AuthService
import io.github.kost0806.taskdispenser.server.auth.SessionStore
import io.github.kost0806.taskdispenser.server.store.FileItemStore
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ServerTest {
    private val pickleToken = "pickle-token-0123456789"
    private val appToken = "app-token-0123456789ab"
    private val zone = ZoneId.of("Asia/Seoul")
    private val fixedNow = Instant.parse("2026-12-01T03:00:00Z") // 서울 12:00

    private val password = "correct horse battery"

    private fun withServer(
        clock: Clock = Clock.fixed(fixedNow, ZoneOffset.UTC),
        block: suspend ApplicationTestBuilder.(HttpClient) -> Unit,
    ) = testApplication {
        val config = ServerConfig(
            tokens = mapOf(pickleToken to "pickle", appToken to "app"),
            password = password,
            dataFile = null,
            zone = zone,
        )
        val service = DispenserService(FileItemStore(null), zone, clock)
        val auth = AuthService(config, SessionStore(null, clock), clock)
        application { dispenserModule(config, service, auth) }
        // 리다이렉트/쿠키를 직접 확인하려고 자동 따라가기를 끈다.
        block(createClient { followRedirects = false })
    }

    private suspend fun HttpClient.postJson(path: String, body: String, token: String = pickleToken): HttpResponse =
        post(path) {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(body)
        }

    private inline fun <reified T> decode(text: String): T = ApiJson.decodeFromString(text)

    @Test
    fun `rejects requests without a valid token`() = withServer { client ->
        assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/next").status)
        assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/next") { bearerAuth("wrong") }.status)
        assertEquals(HttpStatusCode.OK, client.get("/v1/health").status)
    }

    @Test
    fun `bot adds tasks and gets them dispensed in order`() = withServer { client ->
        val created = client.postJson("/v1/items", """{"title":"보고서 제출","priority":4,"due_at":"2026-12-01T15:00:00+09:00"}""")
        assertEquals(HttpStatusCode.Created, created.status)
        val dto = decode<ItemDto>(created.bodyAsText())
        assertEquals("pickle", dto.source)
        assertEquals(ItemKind.TASK, dto.kind)

        client.postJson("/v1/items", """{"title":"아무 때나 할 일","priority":1}""")
        client.postJson("/v1/items", """{"title":"운동하기","kind":"should_do"}""")

        val next = decode<NextResponse>(client.get("/v1/next?count=3") { bearerAuth(appToken) }.bodyAsText())
        assertEquals("보고서 제출", next.items.first().item.title)
        assertTrue(next.message.contains("보고서 제출"))
        assertEquals(3, next.items.size)
    }

    @Test
    fun `create is idempotent with client id`() = withServer { client ->
        val body = """{"id":"abc-1","title":"한 번만"}"""
        assertEquals(HttpStatusCode.Created, client.postJson("/v1/items", body).status)
        assertEquals(HttpStatusCode.OK, client.postJson("/v1/items", body).status)
        val list = decode<ItemListResponse>(client.get("/v1/items") { bearerAuth(appToken) }.bodyAsText())
        assertEquals(1, list.items.size)
    }

    @Test
    fun `validation errors are 400 with a message`() = withServer { client ->
        val res = client.postJson("/v1/items", """{"title":"x","due_at":"내일 오후"}""")
        assertEquals(HttpStatusCode.BadRequest, res.status)
        assertTrue(res.bodyAsText().contains("due_at"))
        assertEquals(HttpStatusCode.BadRequest, client.postJson("/v1/items", """{"title":""}""").status)
        assertEquals(HttpStatusCode.NotFound, client.postJson("/v1/items/nope/complete", "").status)
    }

    @Test
    fun `inbox captures natural language as should-do`() = withServer { client ->
        val res = client.postJson("/v1/inbox", """{"text":"아 운동해야 하는데"}""")
        assertEquals(HttpStatusCode.Created, res.status)
        val dto = decode<ItemDto>(res.bodyAsText())
        assertEquals(ItemKind.SHOULD_DO, dto.kind)
        assertTrue(dto.needsReview)
    }

    @Test
    fun `complete, snooze and update`() = withServer { client ->
        val id = decode<ItemDto>(client.postJson("/v1/items", """{"title":"A"}""").bodyAsText()).id
        val snoozed = decode<ItemDto>(client.postJson("/v1/items/$id/snooze", """{"minutes":30}""").bodyAsText())
        assertEquals("2026-12-01T12:30:00+09:00", snoozed.snoozedUntil)
        val next = decode<NextResponse>(client.get("/v1/next") { bearerAuth(appToken) }.bodyAsText())
        assertTrue(next.items.isEmpty())

        val patched = client.patch("/v1/items/$id") {
            bearerAuth(appToken)
            contentType(ContentType.Application.Json)
            setBody("""{"priority":5,"title":"A!"}""")
        }
        assertEquals("A!", decode<ItemDto>(patched.bodyAsText()).title)

        val done = decode<ItemDto>(client.postJson("/v1/items/$id/complete", "").bodyAsText())
        assertEquals(ItemStatus.DONE, done.status)
    }

    @Test
    fun `sync push and pull with last write wins`() = withServer { client ->
        val created = decode<ItemDto>(client.postJson("/v1/items", """{"title":"서버에서 만듦"}""").bodyAsText())
        val pull1 = decode<SyncPullResponse>(client.get("/v1/sync?since=0") { bearerAuth(appToken) }.bodyAsText())
        assertEquals(1, pull1.items.size)

        val newer = created.copy(title = "앱에서 고침", updatedAt = "2026-12-01T12:05:00+09:00")
        val older = created.copy(title = "옛날 값", updatedAt = "2026-12-01T11:00:00+09:00")
        val push = decode<SyncPushResponse>(
            client.postJson(
                "/v1/sync",
                ApiJson.encodeToString(SyncPushRequest.serializer(), SyncPushRequest(listOf(newer, older))),
                appToken,
            ).bodyAsText(),
        )
        assertEquals(1, push.accepted)
        assertEquals(1, push.ignored)

        val pull2 = decode<SyncPullResponse>(client.get("/v1/sync?since=${pull1.cursor}") { bearerAuth(appToken) }.bodyAsText())
        assertEquals(listOf("앱에서 고침"), pull2.items.map { it.title })
    }

    @Test
    fun `mcp initialize, list tools and call them`() = withServer { client ->
        val init = ApiJson.parseToJsonElement(
            client.postJson("/mcp", """{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"t","version":"1"}}}""").bodyAsText(),
        ).jsonObject
        assertEquals("2025-06-18", init["result"]!!.jsonObject["protocolVersion"]!!.jsonPrimitive.content)

        assertEquals(HttpStatusCode.Accepted, client.postJson("/mcp", """{"jsonrpc":"2.0","method":"notifications/initialized"}""").status)

        val tools = ApiJson.parseToJsonElement(client.postJson("/mcp", """{"jsonrpc":"2.0","id":2,"method":"tools/list"}""").bodyAsText())
            .jsonObject["result"]!!.jsonObject["tools"]!!.jsonArray.map { it.jsonObject["name"]!!.jsonPrimitive.content }
        assertTrue(listOf("add_task", "add_should_do", "capture", "get_next", "complete_item").all { it in tools }, tools.toString())

        val add = callTool(client, "add_task", """{"title":"치과","scheduled_at":"2026-12-01T12:05:00+09:00","priority":4}""")
        assertEquals(false, add["isError"]!!.jsonPrimitive.boolean)
        callTool(client, "add_should_do", """{"title":"운동하기"}""")

        val next = callTool(client, "get_next", """{"count":2}""")
        val text = next["content"]!!.jsonArray[0].jsonObject["text"]!!.jsonPrimitive.content
        assertTrue(text.startsWith("지금 할 일: [할 일·높음] 치과"), text)

        val bad = callTool(client, "add_task", """{"title":"x","due_at":"모레"}""")
        assertEquals(true, bad["isError"]!!.jsonPrimitive.boolean)

        val unknown = ApiJson.parseToJsonElement(
            client.postJson("/mcp", """{"jsonrpc":"2.0","id":9,"method":"resources/list"}""").bodyAsText(),
        ).jsonObject
        assertEquals(-32601, unknown["error"]!!.jsonObject["code"]!!.jsonPrimitive.content.toInt())
    }

    private suspend fun callTool(client: HttpClient, name: String, args: String): JsonObject {
        val body = """{"jsonrpc":"2.0","id":"c-$name","method":"tools/call","params":{"name":"$name","arguments":$args}}"""
        return ApiJson.parseToJsonElement(client.postJson("/mcp", body).bodyAsText()).jsonObject["result"]!!.jsonObject
    }

    @Test
    fun `file store survives restart`() {
        val dir = Files.createTempDirectory("dispenser")
        val file = dir.resolve("items.json")
        val service = DispenserService(FileItemStore(file), zone, Clock.fixed(fixedNow, ZoneOffset.UTC))
        service.capture("아 운동해야 하는데", "test")
        val reloaded = FileItemStore(file)
        assertEquals(1, reloaded.all().size)
        assertEquals(1, reloaded.revision)
        assertEquals(ItemKind.SHOULD_DO, reloaded.all().first().kind)
    }
}
