package io.github.kost0806.taskdispenser.server.auth

import io.github.kost0806.taskdispenser.server.ServerConfig
import io.ktor.http.Cookie
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.origin

/** 브라우저 로그인 쿠키 이름. */
const val SESSION_COOKIE = "td_session"

/**
 * 로그인 쿠키를 굽는다.
 * - HttpOnly: 페이지 스크립트가 못 읽게
 * - SameSite=Lax: 다른 사이트에서 보낸 POST 에는 쿠키가 안 붙음(CSRF 1차 방어)
 * - Secure: https 로 접속했을 때만 (Tailscale serve/funnel 은 https)
 */
fun ApplicationCall.setSessionCookie(token: String, maxAgeSeconds: Long, config: ServerConfig) {
    response.cookies.append(
        Cookie(
            name = SESSION_COOKIE,
            value = token,
            maxAge = maxAgeSeconds.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            path = "/",
            httpOnly = true,
            secure = config.secureCookies || isHttps(),
            extensions = mapOf("SameSite" to "Lax"),
        ),
    )
}

fun ApplicationCall.clearSessionCookie(config: ServerConfig) = setSessionCookie("", 0, config)

fun ApplicationCall.isHttps(): Boolean =
    request.headers["X-Forwarded-Proto"]?.equals("https", ignoreCase = true) == true || request.origin.scheme == "https"

/** 로그인 시도 제한에 쓰는 출처 키. 프록시(Tailscale) 뒤라면 X-Forwarded-For 첫 값을 쓴다. */
fun ApplicationCall.clientKey(): String =
    request.headers["X-Forwarded-For"]?.substringBefore(',')?.trim()?.takeIf { it.isNotEmpty() }
        ?: request.origin.remoteHost
