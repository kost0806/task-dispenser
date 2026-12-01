package io.github.kost0806.taskdispenser.server

import io.github.kost0806.taskdispenser.core.api.ApiJson
import io.github.kost0806.taskdispenser.core.api.CompleteRequest
import io.github.kost0806.taskdispenser.core.api.CreateItemRequest
import io.github.kost0806.taskdispenser.core.api.ErrorResponse
import io.github.kost0806.taskdispenser.core.api.InboxRequest
import io.github.kost0806.taskdispenser.core.api.ItemListResponse
import io.github.kost0806.taskdispenser.core.api.LoginRequest
import io.github.kost0806.taskdispenser.core.api.LoginResponse
import io.github.kost0806.taskdispenser.core.api.SnoozeRequest
import io.github.kost0806.taskdispenser.core.api.SyncPushRequest
import io.github.kost0806.taskdispenser.core.api.UpdateItemRequest
import io.github.kost0806.taskdispenser.core.api.ValidationException
import io.github.kost0806.taskdispenser.core.api.toDto
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import io.github.kost0806.taskdispenser.core.time.FlexibleTime
import io.github.kost0806.taskdispenser.server.auth.AuthService
import io.github.kost0806.taskdispenser.server.auth.DispenserPrincipal
import io.github.kost0806.taskdispenser.server.auth.SESSION_COOKIE
import io.github.kost0806.taskdispenser.server.auth.clientKey
import io.github.kost0806.taskdispenser.server.auth.setSessionCookie
import io.github.kost0806.taskdispenser.server.mcp.McpHandler
import io.github.kost0806.taskdispenser.server.web.webRoutes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.auth.HttpAuthHeader
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.bearer
import io.ktor.server.auth.parseAuthorizationHeader
import io.ktor.server.auth.principal
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.server.request.receiveText
import io.ktor.server.request.userAgent
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import org.slf4j.event.Level

/** Bearer 토큰(고정 토큰 또는 앱 로그인 토큰). */
const val AUTH_BEARER = "bearer"

/** 브라우저 로그인 쿠키(피클 등 브라우저 에이전트). */
const val AUTH_COOKIE = "cookie"

fun Application.dispenserModule(config: ServerConfig, service: DispenserService, auth: AuthService) {
    val mcp = McpHandler(service)

    install(ContentNegotiation) { json(ApiJson) }

    install(CallLogging) {
        level = Level.INFO
        // 쿼리스트링(토큰이 있을 수 있음)은 로그에 남기지 않는다.
        format { call -> "${call.response.status()?.value} ${call.request.httpMethod.value} ${call.request.path()}" }
    }

    install(StatusPages) {
        exception<ValidationException> { call, e -> call.respond(HttpStatusCode.BadRequest, ErrorResponse("validation_error", e.message ?: "")) }
        exception<NotFoundException> { call, e -> call.respond(HttpStatusCode.NotFound, ErrorResponse("not_found", e.message ?: "")) }
        exception<SerializationException> { call, e -> call.respond(HttpStatusCode.BadRequest, ErrorResponse("bad_json", e.message ?: "")) }
        exception<BadRequestException> { call, e ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse("bad_request", e.cause?.message ?: e.message ?: ""))
        }
        exception<IllegalArgumentException> { call, e -> call.respond(HttpStatusCode.BadRequest, ErrorResponse("bad_request", e.message ?: "")) }
        exception<Throwable> { call, e ->
            call.application.environment.log.error("Unhandled error", e)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse("internal_error", "서버 오류가 발생했어요"))
        }
    }

    install(Authentication) {
        bearer(AUTH_BEARER) {
            realm = "task-dispenser"
            if (config.allowQueryToken) {
                authHeader { call ->
                    call.request.queryParameters["token"]?.let { HttpAuthHeader.Single("Bearer", it) }
                        ?: call.request.parseAuthorizationHeader()
                }
            }
            authenticate { credential -> auth.resolveBearer(credential.token) }
        }
        // 로그인 쿠키가 있으면 JSON API 도 그대로 쓸 수 있다 (브라우저에서 /v1/next 를 열면 JSON).
        provider(AUTH_COOKIE) {
            authenticate { context ->
                val call = context.call
                val token = call.request.cookies[SESSION_COOKIE] ?: return@authenticate
                val resolved = auth.resolveCookie(token) ?: return@authenticate
                if (resolved.renewed) call.setSessionCookie(token, auth.sessions.ttlSeconds, config)
                context.principal(DispenserPrincipal(resolved.record.label, resolved.record))
            }
        }
    }

    routing {
        get("/v1/health") { call.respond(mapOf("status" to "ok")) }
        get("/openapi.yaml") {
            val spec = this::class.java.classLoader.getResource("openapi.yaml")?.readText()
            if (spec == null) call.respond(HttpStatusCode.NotFound) else call.respondText(spec, ContentType.parse("application/yaml"))
        }

        // 앱 등 API 클라이언트용 비밀번호 로그인 → Bearer 토큰 발급
        post("/v1/auth/login") {
            val req = call.receiveJson(LoginRequest.serializer())
            when (val r = auth.login(req.password, req.device, "api", call.clientKey(), call.request.userAgent())) {
                is AuthService.LoginResult.Success -> call.respond(
                    LoginResponse(
                        token = r.token,
                        device = r.record.label,
                        sessionId = r.record.id,
                        expiresAt = FlexibleTime.format(auth.sessions.expiresAt(r.record), service.zone),
                    ),
                )
                AuthService.LoginResult.WrongPassword ->
                    call.respond(HttpStatusCode.Unauthorized, ErrorResponse("invalid_password", "비밀번호가 맞지 않아요"))
                is AuthService.LoginResult.Locked -> {
                    call.response.header(HttpHeaders.RetryAfter, r.retryAfter.seconds.toString())
                    call.respond(
                        HttpStatusCode.TooManyRequests,
                        ErrorResponse("too_many_attempts", "비밀번호를 여러 번 틀렸어요. ${r.retryAfter.toMinutes() + 1}분 뒤에 다시 해주세요"),
                    )
                }
                AuthService.LoginResult.Disabled ->
                    call.respond(HttpStatusCode.Forbidden, ErrorResponse("login_disabled", "서버에 DISPENSER_PASSWORD 가 설정되지 않았어요"))
            }
        }

        authenticate(AUTH_BEARER, AUTH_COOKIE) {
            route("/v1") {
                post("/auth/logout") {
                    call.principal<DispenserPrincipal>()?.session?.let { auth.sessions.revoke(it.id) }
                    call.respond(HttpStatusCode.NoContent)
                }

                get("/next") {
                    val count = call.request.queryParameters["count"]?.toIntOrNull() ?: 1
                    call.respond(service.next(count))
                }

                post("/inbox") {
                    val req = call.receiveJson(InboxRequest.serializer())
                    call.respond(HttpStatusCode.Created, service.capture(req.text, call.sourceName()).toDto(service.zone))
                }

                route("/items") {
                    get {
                        val q = call.request.queryParameters
                        val kind = q["kind"]?.let(::parseKind)
                        val status = when (val s = q["status"]) {
                            null -> ItemStatus.OPEN
                            "all" -> null
                            else -> parseStatus(s)
                        }
                        val limit = q["limit"]?.toIntOrNull() ?: 100
                        call.respond(ItemListResponse(service.list(kind, status, limit).map { it.toDto(service.zone) }))
                    }
                    post {
                        val req = call.receiveJson(CreateItemRequest.serializer())
                        val result = service.create(req, call.sourceName())
                        call.respond(if (result.created) HttpStatusCode.Created else HttpStatusCode.OK, result.item.toDto(service.zone))
                    }
                    get("/{id}") { call.respond(service.get(call.idParam()).toDto(service.zone)) }
                    patch("/{id}") {
                        val req = call.receiveJson(UpdateItemRequest.serializer())
                        call.respond(service.update(call.idParam(), req).toDto(service.zone))
                    }
                    delete("/{id}") { call.respond(service.delete(call.idParam()).toDto(service.zone)) }
                    post("/{id}/complete") {
                        val req = call.receiveJsonOrNull(CompleteRequest.serializer()) ?: CompleteRequest()
                        call.respond(service.complete(call.idParam(), req.final).toDto(service.zone))
                    }
                    post("/{id}/snooze") {
                        val req = call.receiveJson(SnoozeRequest.serializer())
                        call.respond(service.snooze(call.idParam(), req).toDto(service.zone))
                    }
                }

                get("/sync") {
                    val since = call.request.queryParameters["since"]?.toLongOrNull() ?: 0L
                    call.respond(service.syncPull(since))
                }
                post("/sync") {
                    val req = call.receiveJson(SyncPushRequest.serializer())
                    call.respond(service.syncPush(req.items))
                }
            }

            post("/mcp") {
                val body = call.receiveText()
                val response = mcp.handle(body, call.sourceName())
                if (response == null) {
                    call.respond(HttpStatusCode.Accepted, "")
                } else {
                    call.respondText(response, ContentType.Application.Json)
                }
            }
            // 서버 → 클라이언트 SSE 스트림은 제공하지 않는다 (Streamable HTTP 스펙상 405 허용).
            get("/mcp") { call.respond(HttpStatusCode.MethodNotAllowed) }
        }

        // 사람과 브라우저 에이전트(피클)용 웹 화면: /, /login, /add, /items, /settings, /help
        webRoutes(service, auth, config)
    }
}

private fun ApplicationCall.sourceName(): String = principal<DispenserPrincipal>()?.name ?: "api"

private fun ApplicationCall.idParam(): String = parameters["id"] ?: throw ValidationException("id가 필요합니다")

private suspend fun <T> ApplicationCall.receiveJson(deserializer: DeserializationStrategy<T>): T =
    receiveJsonOrNull(deserializer) ?: throw ValidationException("요청 본문(JSON)이 비어 있습니다")

private suspend fun <T> ApplicationCall.receiveJsonOrNull(deserializer: DeserializationStrategy<T>): T? {
    val text = receiveText()
    if (text.isBlank()) return null
    return ApiJson.decodeFromString(deserializer, text)
}

private fun parseKind(s: String): ItemKind = when (s.lowercase()) {
    "task" -> ItemKind.TASK
    "should_do", "shoulddo" -> ItemKind.SHOULD_DO
    else -> throw ValidationException("kind는 task 또는 should_do 입니다")
}

private fun parseStatus(s: String): ItemStatus = when (s.lowercase()) {
    "open" -> ItemStatus.OPEN
    "done" -> ItemStatus.DONE
    "dropped" -> ItemStatus.DROPPED
    else -> throw ValidationException("status는 open, done, dropped, all 중 하나입니다")
}
