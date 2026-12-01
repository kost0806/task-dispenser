package io.github.kost0806.taskdispenser.server

import io.github.kost0806.taskdispenser.core.api.ApiJson
import io.github.kost0806.taskdispenser.core.api.ItemListResponse
import io.github.kost0806.taskdispenser.core.api.LoginResponse
import io.github.kost0806.taskdispenser.core.api.NextResponse
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.server.auth.AuthService
import io.github.kost0806.taskdispenser.server.auth.SessionStore
import io.github.kost0806.taskdispenser.server.store.FileItemStore
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import java.nio.file.Files
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 비밀번호 로그인, 세션 유지, 웹 화면(피클 같은 브라우저 에이전트 시나리오). */
class WebAuthTest {
    private val zone = ZoneId.of("Asia/Seoul")
    private val now = Instant.parse("2026-12-01T03:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val password = "correct horse battery"

    private fun withServer(block: suspend ApplicationTestBuilder.(HttpClient) -> Unit) = testApplication {
        val config = ServerConfig(password = password, dataFile = null, zone = zone)
        val service = DispenserService(FileItemStore(null), zone, clock)
        val auth = AuthService(config, SessionStore(null, clock), clock)
        application { dispenserModule(config, service, auth) }
        block(createClient { followRedirects = false })
    }

    /** 브라우저처럼 로그인 폼을 제출하고 세션 쿠키를 돌려준다. */
    private suspend fun HttpClient.webLogin(device: String = "pickle"): String {
        val res = post("/login") {
            setBody(FormDataContent(Parameters.build { append("password", password); append("device", device); append("next", "/") }))
        }
        assertEquals(HttpStatusCode.SeeOther, res.status)
        val setCookie = res.headers.getAll(HttpHeaders.SetCookie).orEmpty().first { it.startsWith("td_session=") }
        assertTrue("HttpOnly" in setCookie, setCookie)
        assertTrue("SameSite=Lax" in setCookie, setCookie)
        return "td_session=" + setCookie.removePrefix("td_session=").substringBefore(';')
    }

    private suspend fun HttpClient.page(path: String, cookie: String): HttpResponse = get(path) { header(HttpHeaders.Cookie, cookie) }

    private fun csrfOf(html: String): String =
        Regex("""name="_csrf"[^>]*value="([^"]+)"""").find(html)?.groupValues?.get(1) ?: error("csrf 토큰을 못 찾음")

    private suspend fun HttpClient.submit(path: String, cookie: String, fields: Map<String, String>): HttpResponse =
        post(path) {
            header(HttpHeaders.Cookie, cookie)
            setBody(FormDataContent(Parameters.build { fields.forEach { (k, v) -> append(k, v) } }))
        }

    @Test
    fun `pages redirect to login when there is no session`() = withServer { client ->
        val res = client.get("/")
        assertEquals(HttpStatusCode.SeeOther, res.status)
        assertEquals("/login?next=%2F", res.headers[HttpHeaders.Location])
        val login = client.get("/login?device=pickle")
        assertEquals(HttpStatusCode.OK, login.status)
        assertTrue(login.bodyAsText().contains("""value="pickle""""))
    }

    @Test
    fun `wrong password shows error and too many attempts lock`() = withServer { client ->
        repeat(5) {
            val res = client.post("/login") { setBody(FormDataContent(Parameters.build { append("password", "nope") })) }
            assertEquals(HttpStatusCode.Unauthorized, res.status)
            assertTrue(res.bodyAsText().contains("비밀번호가 맞지 않아요"))
        }
        val locked = client.post("/login") { setBody(FormDataContent(Parameters.build { append("password", password) })) }
        assertEquals(HttpStatusCode.TooManyRequests, locked.status)
    }

    @Test
    fun `browser agent logs in once and keeps using pages and json api`() = withServer { client ->
        val cookie = client.webLogin("pickle")

        val home = client.page("/", cookie)
        assertEquals(HttpStatusCode.OK, home.status)
        assertTrue(home.bodyAsText().contains("지금 할 일이 없어요"))

        // 같은 쿠키로 JSON API 도 된다
        val next = client.page("/v1/next", cookie)
        assertEquals(HttpStatusCode.OK, next.status)
        assertEquals("할 일이 없어요. 쉬세요! 🎉", ApiJson.decodeFromString(NextResponse.serializer(), next.bodyAsText()).message)

        // 기기 목록에 pickle 이 보인다
        assertTrue(client.page("/settings", cookie).bodyAsText().contains("pickle (지금 이 기기)"))
    }

    @Test
    fun `web add form uses slider priority and records the device as source`() = withServer { client ->
        val cookie = client.webLogin("pickle")
        val form = client.page("/add", cookie).bodyAsText()
        assertTrue(form.contains("""type="range""""), "슬라이더가 있어야 함")
        val csrf = csrfOf(form)

        val res = client.submit(
            "/add", cookie,
            mapOf(
                "_csrf" to csrf, "kind" to "task", "title" to "분기 보고서", "priority" to "5",
                "due_at" to "2026-12-01T18:00", "scheduled_at" to "", "estimated_minutes" to "60", "note" to "",
            ),
        )
        assertEquals(HttpStatusCode.SeeOther, res.status)

        val items = ApiJson.decodeFromString(ItemListResponse.serializer(), client.page("/v1/items", cookie).bodyAsText()).items
        val item = items.single()
        assertEquals(5, item.priority)
        assertEquals("pickle", item.source)
        assertEquals("2026-12-01T18:00:00+09:00", item.dueAt)

        val home = client.page("/", cookie).bodyAsText()
        assertTrue(home.contains("분기 보고서") && home.contains("최우선"), home)
    }

    @Test
    fun `forms without csrf token are rejected`() = withServer { client ->
        val cookie = client.webLogin()
        val res = client.submit("/add", cookie, mapOf("kind" to "task", "title" to "x"))
        assertEquals(HttpStatusCode.Forbidden, res.status)
    }

    @Test
    fun `quick capture and complete through the web`() = withServer { client ->
        val cookie = client.webLogin("pickle")
        val csrf = csrfOf(client.page("/", cookie).bodyAsText())
        assertEquals(HttpStatusCode.SeeOther, client.submit("/capture", cookie, mapOf("_csrf" to csrf, "text" to "아 운동해야 하는데")).status)

        val item = ApiJson.decodeFromString(ItemListResponse.serializer(), client.page("/v1/items", cookie).bodyAsText()).items.single()
        assertEquals(ItemKind.SHOULD_DO, item.kind)
        assertTrue(item.needsReview)

        val done = client.submit("/items/${item.id}/complete", cookie, mapOf("_csrf" to csrf, "back" to "/"))
        assertEquals("/?msg=did", done.headers[HttpHeaders.Location])
    }

    @Test
    fun `app logs in with password and uses bearer token`() = withServer { client ->
        val wrong = client.post("/v1/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"password":"nope"}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, wrong.status)

        val ok = client.post("/v1/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"password":"$password","device":"내 폰"}""")
        }
        val login = ApiJson.decodeFromString(LoginResponse.serializer(), ok.bodyAsText())
        assertEquals("내 폰", login.device)

        val created = client.post("/v1/items") {
            bearerAuth(login.token)
            contentType(ContentType.Application.Json)
            setBody("""{"title":"앱에서 넣음"}""")
        }
        assertEquals(HttpStatusCode.Created, created.status)
        assertTrue(created.bodyAsText().contains("\"source\":\"내 폰\""))

        assertEquals(HttpStatusCode.NoContent, client.post("/v1/auth/logout") { bearerAuth(login.token) }.status)
        assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/next") { bearerAuth(login.token) }.status)
    }

    @Test
    fun `sessions survive restart, slide on use and expire when unused`() {
        val file = Files.createTempDirectory("sessions").resolve("sessions.json")
        var t = now
        val movingClock = object : Clock() {
            override fun getZone() = ZoneOffset.UTC
            override fun withZone(zone: ZoneId?) = this
            override fun instant() = t
        }
        val (token, _) = SessionStore(file, movingClock, Duration.ofDays(90)).create("pickle", "web")

        // 재시작(새 인스턴스)해도 유지
        t = now.plus(Duration.ofDays(60))
        val reloaded = SessionStore(file, movingClock, Duration.ofDays(90))
        assertNotNull(reloaded.resolve(token)) // 60일째 사용 → 만료가 150일째로 연장
        t = now.plus(Duration.ofDays(140))
        assertNotNull(SessionStore(file, movingClock, Duration.ofDays(90)).resolve(token))

        // 그 뒤로 90일 넘게 안 쓰면 만료
        t = now.plus(Duration.ofDays(240))
        assertNull(SessionStore(file, movingClock, Duration.ofDays(90)).resolve(token))
        assertTrue(!Files.readString(file).contains(token), "토큰 원문은 파일에 저장하지 않는다")
    }
}
