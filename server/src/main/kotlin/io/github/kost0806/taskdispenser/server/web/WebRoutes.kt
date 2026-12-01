package io.github.kost0806.taskdispenser.server.web

import io.github.kost0806.taskdispenser.core.api.CreateItemRequest
import io.github.kost0806.taskdispenser.core.api.ItemCommands
import io.github.kost0806.taskdispenser.core.api.SnoozeRequest
import io.github.kost0806.taskdispenser.core.api.UpdateItemRequest
import io.github.kost0806.taskdispenser.core.api.ValidationException
import io.github.kost0806.taskdispenser.core.dispense.SnoozePreset
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import io.github.kost0806.taskdispenser.core.time.FlexibleTime
import io.github.kost0806.taskdispenser.server.DispenserService
import io.github.kost0806.taskdispenser.server.NotFoundException
import io.github.kost0806.taskdispenser.server.ServerConfig
import io.github.kost0806.taskdispenser.server.auth.AuthService
import io.github.kost0806.taskdispenser.server.auth.DispenserPrincipal
import io.github.kost0806.taskdispenser.server.auth.SESSION_COOKIE
import io.github.kost0806.taskdispenser.server.auth.clearSessionCookie
import io.github.kost0806.taskdispenser.server.auth.clientKey
import io.github.kost0806.taskdispenser.server.auth.setSessionCookie
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.server.application.ApplicationCall
import io.ktor.server.html.respondHtml
import io.ktor.server.request.httpMethod
import io.ktor.server.request.receiveParameters
import io.ktor.server.request.uri
import io.ktor.server.request.userAgent
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import kotlinx.coroutines.delay
import java.net.URLEncoder
import java.security.MessageDigest

/** 리다이렉트 뒤에 보여줄 안내 문구. 쿼리로는 코드만 받아서 임의 문구를 띄울 수 없게 한다. */
private val NOTICES = mapOf(
    "login" to "로그인했어요. 이 브라우저는 계속 로그인돼 있어요.",
    "added" to "넣었어요 ✅",
    "captured" to "받았어요 📥 목록에서 확인하고 고칠 수 있어요.",
    "completed" to "완료했어요 ✅",
    "did" to "기록했어요 💪",
    "snoozed" to "미뤘어요 ⏰",
    "dropped" to "그만뒀어요.",
    "reopened" to "다시 열었어요.",
    "deleted" to "삭제했어요.",
    "saved" to "저장했어요.",
    "revoked" to "그 기기를 로그아웃시켰어요.",
)

/**
 * 사람과 브라우저 에이전트(피클)용 웹 화면.
 *
 * - JS 없이도 폼만으로 모든 동작이 된다(우선순위 슬라이더의 눈금 버튼만 JS 사용).
 * - 로그인 쿠키(SameSite=Lax) + 폼마다 CSRF 토큰.
 */
fun Route.webRoutes(service: DispenserService, auth: AuthService, config: ServerConfig) {
    val web = WebHandlers(service, auth, config)

    get("/login") { web.loginForm(call) }
    post("/login") { web.login(call) }
    post("/logout") { web.logout(call) }

    get("/") { web.home(call) }
    post("/capture") { web.capture(call) }
    get("/add") { web.addForm(call) }
    post("/add") { web.add(call) }
    get("/items") { web.list(call) }
    get("/items/{id}/edit") { web.editForm(call) }
    post("/items/{id}/edit") { web.edit(call) }
    post("/items/{id}/{action}") { web.itemAction(call) }

    get("/settings") { web.settings(call) }
    post("/settings/sessions/{sid}/revoke") { web.revokeSession(call) }
    get("/help") { web.help(call) }
}

private class WebHandlers(
    private val service: DispenserService,
    private val auth: AuthService,
    private val config: ServerConfig,
) {
    private val keepDays: Long get() = config.sessionTtl.toDays()

    // ------------------------------------------------------------ 로그인

    suspend fun loginForm(call: ApplicationCall) {
        val next = safeNext(call.request.queryParameters["next"])
        if (call.webPrincipal() != null) return call.seeOther(next)
        val device = call.request.queryParameters["device"].orEmpty()
        call.respondHtml { loginPage(ctx(call, null), device, next, auth.passwordLoginEnabled, keepDays) }
    }

    suspend fun login(call: ApplicationCall) {
        val params = call.receiveParameters()
        val next = safeNext(params["next"])
        val device = params["device"].orEmpty()
        suspend fun page(status: HttpStatusCode, error: String) =
            call.respondHtml(status) { loginPage(ctx(call, null, error), device, next, auth.passwordLoginEnabled, keepDays) }
        when (val r = auth.login(params["password"].orEmpty(), device, "web", call.clientKey(), call.request.userAgent())) {
            is AuthService.LoginResult.Success -> {
                call.setSessionCookie(r.token, auth.sessions.ttlSeconds, config)
                call.seeOther(withMsg(next, "login"))
            }
            AuthService.LoginResult.WrongPassword -> {
                delay(400) // 대입 공격 속도 늦추기
                page(HttpStatusCode.Unauthorized, "비밀번호가 맞지 않아요.")
            }
            is AuthService.LoginResult.Locked ->
                page(HttpStatusCode.TooManyRequests, "비밀번호를 여러 번 틀렸어요. ${r.retryAfter.toMinutes() + 1}분 뒤에 다시 해주세요.")
            AuthService.LoginResult.Disabled ->
                page(HttpStatusCode.Forbidden, "서버에 비밀번호가 설정되지 않았어요.")
        }
    }

    suspend fun logout(call: ApplicationCall) {
        val (p, _) = call.checkedForm() ?: return
        p.session?.let { auth.sessions.revoke(it.id) }
        call.clearSessionCookie(config)
        call.seeOther("/login")
    }

    // ------------------------------------------------------------ 지금 할 일

    suspend fun home(call: ApplicationCall) {
        val p = call.requireLogin() ?: return
        call.respondHtml { homePage(ctx(call, p), service.snapshot(6)) }
    }

    suspend fun capture(call: ApplicationCall) {
        val (p, params) = call.checkedForm() ?: return
        val text = params["text"].orEmpty()
        if (text.isBlank()) return call.seeOther("/")
        service.capture(text.take(Item.MAX_TITLE_LENGTH * 2), p.name)
        call.seeOther("/?msg=captured")
    }

    // ------------------------------------------------------------ 추가/수정

    suspend fun addForm(call: ApplicationCall) {
        val p = call.requireLogin() ?: return
        val kind = if (call.request.queryParameters["kind"] == "should_do") ItemKind.SHOULD_DO else ItemKind.TASK
        call.respondHtml { itemFormPage(ctx(call, p), ItemForm(kind = kind), null, false) }
    }

    suspend fun add(call: ApplicationCall) {
        val (p, params) = call.checkedForm() ?: return
        val form = formFrom(params)
        try {
            val item = service.create(form.toCreateRequest(), p.name).item
            call.seeOther("/items?tab=${tabOf(item).key}&msg=added")
        } catch (e: ValidationException) {
            call.respondHtml(HttpStatusCode.BadRequest) { itemFormPage(ctx(call, p, e.message), form, null, false) }
        }
    }

    suspend fun editForm(call: ApplicationCall) {
        val p = call.requireLogin() ?: return
        val id = call.parameters["id"].orEmpty()
        call.orNotFound(p) {
            val item = service.get(id)
            call.respondHtml { itemFormPage(ctx(call, p), ItemForm.from(item, service.zone), id, item.needsReview) }
        }
    }

    suspend fun edit(call: ApplicationCall) {
        val (p, params) = call.checkedForm() ?: return
        val id = call.parameters["id"].orEmpty()
        val form = formFrom(params)
        call.orNotFound(p) {
            try {
                val item = service.update(id, form.toUpdateRequest())
                call.seeOther("/items?tab=${tabOf(item).key}&msg=saved")
            } catch (e: ValidationException) {
                call.respondHtml(HttpStatusCode.BadRequest) { itemFormPage(ctx(call, p, e.message), form, id, false) }
            }
        }
    }

    /** POST /items/{id}/complete|snooze|drop|reopen|delete */
    suspend fun itemAction(call: ApplicationCall) {
        val (p, params) = call.checkedForm() ?: return
        val id = call.parameters["id"].orEmpty()
        val back = safeNext(params["back"])
        call.orNotFound(p) {
            val code = when (call.parameters["action"]) {
                "complete" -> {
                    val item = service.complete(id, final = params["final"] == "true")
                    if (item.kind == ItemKind.SHOULD_DO && item.status == ItemStatus.OPEN) "did" else "completed"
                }
                "snooze" -> {
                    val preset = SnoozePreset.fromKey(params["preset"])
                    val req = if (preset != null) {
                        SnoozeRequest(until = FlexibleTime.format(preset.until(service.now(), service.zone), service.zone))
                    } else {
                        SnoozeRequest(minutes = params["minutes"]?.toIntOrNull() ?: 30)
                    }
                    service.snooze(id, req)
                    "snoozed"
                }
                "drop" -> service.drop(id).let { "dropped" }
                "reopen" -> service.reopen(id).let { "reopened" }
                "delete" -> service.delete(id).let { "deleted" }
                else -> return@orNotFound call.respond(HttpStatusCode.NotFound)
            }
            call.seeOther(withMsg(back, code))
        }
    }

    // ------------------------------------------------------------ 목록/설정/도움말

    suspend fun list(call: ApplicationCall) {
        val p = call.requireLogin() ?: return
        val tab = ListTab.fromKey(call.request.queryParameters["tab"])
        val items = when (tab) {
            ListTab.TASKS -> service.list(ItemKind.TASK, ItemStatus.OPEN, 500).sortedByDescending { it.needsReview }
            ListTab.SHOULD_DO -> service.list(ItemKind.SHOULD_DO, ItemStatus.OPEN, 500)
                .sortedWith(compareByDescending<Item> { it.needsReview }.thenBy { it.lastDoneAt ?: it.createdAt })
            ListTab.FINISHED -> service.listFinished(200)
        }
        call.respondHtml { listPage(ctx(call, p), tab, items) }
    }

    suspend fun settings(call: ApplicationCall) {
        val p = call.requireLogin() ?: return
        call.respondHtml { settingsPage(ctx(call, p), auth.sessions.list(), auth.staticTokenNames) }
    }

    suspend fun revokeSession(call: ApplicationCall) {
        val (p, _) = call.checkedForm() ?: return
        val sid = call.parameters["sid"].orEmpty()
        auth.sessions.revoke(sid)
        if (sid == p.session?.id) {
            call.clearSessionCookie(config)
            call.seeOther("/login")
        } else {
            call.seeOther("/settings?msg=revoked")
        }
    }

    suspend fun help(call: ApplicationCall) {
        val p = call.requireLogin() ?: return
        call.respondHtml { helpPage(ctx(call, p), config.publicUrl.orEmpty()) }
    }

    // ------------------------------------------------------------ 공통

    private fun ctx(call: ApplicationCall, p: DispenserPrincipal?, error: String? = null) =
        PageContext(p, service.zone, service.now(), NOTICES[call.request.queryParameters["msg"]], error)

    private fun ApplicationCall.webPrincipal(): DispenserPrincipal? {
        val token = request.cookies[SESSION_COOKIE]?.takeIf { it.isNotEmpty() } ?: return null
        val resolved = auth.resolveCookie(token) ?: return null
        if (resolved.renewed) setSessionCookie(token, auth.sessions.ttlSeconds, config)
        return DispenserPrincipal(resolved.record.label, resolved.record)
    }

    /** 로그인 안 돼 있으면 /login 으로 보내고 null. */
    private suspend fun ApplicationCall.requireLogin(): DispenserPrincipal? {
        val p = webPrincipal()
        if (p == null) {
            // POST 주소로는 돌아갈 수 없으니 GET 일 때만 원래 주소를 기억한다.
            val next = if (request.httpMethod == HttpMethod.Get) request.uri else "/"
            seeOther("/login?next=" + URLEncoder.encode(next, Charsets.UTF_8))
        }
        return p
    }

    /** 로그인 + CSRF 토큰 확인 후 폼 값을 돌려준다. 실패하면 응답을 보내고 null. */
    private suspend fun ApplicationCall.checkedForm(): Pair<DispenserPrincipal, Parameters>? {
        val p = requireLogin() ?: return null
        val params = receiveParameters()
        val given = params["_csrf"].orEmpty().toByteArray()
        val expected = p.session?.csrf.orEmpty().toByteArray()
        if (expected.isEmpty() || !MessageDigest.isEqual(given, expected)) {
            respondHtml(HttpStatusCode.Forbidden) {
                messagePage(ctx(this@checkedForm, p), "처리하지 못했어요", "페이지가 오래됐어요. 새로고침한 뒤 다시 해주세요.")
            }
            return null
        }
        return p to params
    }

    private suspend fun ApplicationCall.orNotFound(p: DispenserPrincipal, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: NotFoundException) {
            respondHtml(HttpStatusCode.NotFound) { messagePage(ctx(this@orNotFound, p), "찾을 수 없어요", e.message.orEmpty()) }
        }
    }

    private fun formFrom(params: Parameters) = ItemForm(
        kind = if (params["kind"] == "should_do") ItemKind.SHOULD_DO else ItemKind.TASK,
        title = params["title"].orEmpty(),
        priority = params["priority"]?.toIntOrNull() ?: 3,
        scheduledAt = params["scheduled_at"].orEmpty().trim(),
        dueAt = params["due_at"].orEmpty().trim(),
        estimatedMinutes = params["estimated_minutes"].orEmpty().trim(),
        note = params["note"].orEmpty(),
    )

    private fun tabOf(item: Item) = if (item.kind == ItemKind.SHOULD_DO) ListTab.SHOULD_DO else ListTab.TASKS
}

private fun ItemForm.minutesOrNull(): Int? =
    estimatedMinutes.takeIf { it.isNotBlank() }?.let { it.toIntOrNull() ?: throw ValidationException("예상 소요 시간은 숫자(분)로 적어주세요") }

private fun ItemForm.toCreateRequest() = CreateItemRequest(
    title = title,
    kind = kind,
    note = note.takeIf { it.isNotBlank() },
    priority = priority,
    dueAt = dueAt.takeIf { it.isNotBlank() },
    scheduledAt = scheduledAt.takeIf { it.isNotBlank() },
    estimatedMinutes = minutesOrNull(),
)

/** 웹 폼은 항상 모든 필드를 보내므로, 비운 칸은 지우기로 처리한다. */
private fun ItemForm.toUpdateRequest() = UpdateItemRequest(
    title = title,
    kind = kind,
    note = note.takeIf { it.isNotBlank() },
    priority = priority,
    dueAt = dueAt.takeIf { it.isNotBlank() },
    scheduledAt = scheduledAt.takeIf { it.isNotBlank() },
    estimatedMinutes = minutesOrNull(),
    clear = buildList {
        if (dueAt.isBlank()) add(ItemCommands.CLEARABLE_DUE)
        if (scheduledAt.isBlank()) add(ItemCommands.CLEARABLE_SCHEDULED)
        if (note.isBlank()) add(ItemCommands.CLEARABLE_NOTE)
        if (estimatedMinutes.isBlank()) add(ItemCommands.CLEARABLE_ESTIMATE)
    },
)

/** 오픈 리다이렉트 방지: 같은 사이트 경로만 허용. */
internal fun safeNext(next: String?): String =
    next?.takeIf { it.startsWith("/") && !it.startsWith("//") && !it.startsWith("/\\") } ?: "/"

private fun withMsg(path: String, code: String): String {
    val base = path.replace(Regex("""([?&])msg=[^&]*&?"""), "$1").trimEnd('?', '&')
    return base + (if ('?' in base) "&" else "?") + "msg=$code"
}

private suspend fun ApplicationCall.seeOther(location: String) {
    response.header(HttpHeaders.Location, location)
    respond(HttpStatusCode.SeeOther)
}
