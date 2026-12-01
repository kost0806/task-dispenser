package io.github.kost0806.taskdispenser.server.auth

import io.github.kost0806.taskdispenser.server.ServerConfig
import java.security.MessageDigest
import java.time.Clock
import java.time.Duration

/** 인증된 호출자. [name]이 항목의 source 로 기록된다. */
data class DispenserPrincipal(
    val name: String,
    /** 로그인 세션으로 들어왔으면 세션 기록, 고정 토큰이면 null. */
    val session: SessionRecord? = null,
)

/**
 * 인증 정책을 한곳에 모은다.
 *
 * - **비밀번호 로그인 → 세션**: 웹(쿠키)과 앱(Bearer) 모두. 피클은 브라우저로 /login 을 띄워 사용자가 로그인하고 쿠키를 유지한다.
 * - **고정 토큰**(DISPENSER_TOKENS): 로그인 화면을 못 쓰는 자동화/봇용.
 */
class AuthService(
    private val config: ServerConfig,
    val sessions: SessionStore,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val guard = LoginGuard(clock)

    val passwordLoginEnabled: Boolean get() = config.password != null
    val staticTokenNames: Collection<String> get() = config.tokens.values

    sealed interface LoginResult {
        data class Success(val token: String, val record: SessionRecord) : LoginResult
        data object WrongPassword : LoginResult
        data class Locked(val retryAfter: Duration) : LoginResult
        data object Disabled : LoginResult
    }

    fun login(password: String, label: String?, kind: String, clientKey: String, userAgent: String?): LoginResult {
        val expected = config.password ?: return LoginResult.Disabled
        guard.lockedFor(clientKey)?.let { return LoginResult.Locked(it) }
        if (!constantTimeEquals(password, expected)) {
            guard.recordFailure(clientKey)
            return LoginResult.WrongPassword
        }
        guard.recordSuccess(clientKey)
        val (token, record) = sessions.create(cleanLabel(label, kind), kind, userAgent)
        return LoginResult.Success(token, record)
    }

    /** Bearer 토큰: 고정 토큰 또는 로그인 세션 토큰. */
    fun resolveBearer(token: String): DispenserPrincipal? {
        val given = token.toByteArray()
        config.tokens.entries
            .firstOrNull { (t, _) -> MessageDigest.isEqual(t.toByteArray(), given) }
            ?.let { return DispenserPrincipal(it.value) }
        return sessions.resolve(token)?.let { DispenserPrincipal(it.record.label, it.record) }
    }

    fun resolveCookie(token: String): SessionStore.Resolved? = sessions.resolve(token)

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
        return MessageDigest.isEqual(digest.digest(a.toByteArray()), MessageDigest.getInstance("SHA-256").digest(b.toByteArray()))
    }

    companion object {
        /** 기기 이름 정리: 앞뒤 공백 제거, 30자 제한, 비면 기본값. */
        fun cleanLabel(label: String?, kind: String): String =
            label?.trim()?.replace(Regex("""[\s]+"""), " ")?.take(30)?.takeIf { it.isNotEmpty() }
                ?: if (kind == "api") "android" else "web"
    }
}

/**
 * 비밀번호 대입 방지. 같은 출처에서 15분 안에 5번 틀리면 15분 잠근다.
 * 출처를 알 수 없을 때(프록시 뒤)도 버티도록 전체 실패도 30번/15분으로 제한한다.
 */
class LoginGuard(
    private val clock: Clock,
    private val maxFailures: Int = 5,
    private val maxGlobalFailures: Int = 30,
    private val window: Duration = Duration.ofMinutes(15),
) {
    private val failures = HashMap<String, MutableList<Long>>()

    @Synchronized
    fun lockedFor(key: String): Duration? {
        val now = clock.millis()
        prune(now)
        listOf(key to maxFailures, GLOBAL to maxGlobalFailures).forEach { (k, limit) ->
            val list = failures[k] ?: return@forEach
            if (list.size >= limit) return Duration.ofMillis(list.first() + window.toMillis() - now).coerceAtLeast(Duration.ofSeconds(1))
        }
        return null
    }

    @Synchronized
    fun recordFailure(key: String) {
        val now = clock.millis()
        failures.getOrPut(key) { mutableListOf() } += now
        failures.getOrPut(GLOBAL) { mutableListOf() } += now
    }

    @Synchronized
    fun recordSuccess(key: String) {
        failures.remove(key)
    }

    private fun prune(now: Long) {
        val cutoff = now - window.toMillis()
        failures.values.forEach { list -> list.removeAll { it < cutoff } }
        failures.entries.removeAll { it.value.isEmpty() }
    }

    private companion object {
        const val GLOBAL = "*"
    }
}
