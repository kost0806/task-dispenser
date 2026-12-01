package io.github.kost0806.taskdispenser.server

import java.nio.file.Path
import java.nio.file.Paths
import java.security.SecureRandom
import java.time.Duration
import java.time.ZoneId
import java.util.Base64

/**
 * 환경변수로 설정한다. 예시는 저장소의 `.env.example`.
 *
 * | 변수 | 기본값 | 설명 |
 * |---|---|---|
 * | `DISPENSER_PASSWORD` | (없으면 로그인 꺼짐) | 웹 로그인/앱 로그인 비밀번호. 12자 이상 권장 |
 * | `DISPENSER_TOKENS` | (없음) | 고정 API 토큰. `이름:토큰` 쉼표 구분. 예: `tasker:xxx` |
 * | `DISPENSER_DATA_FILE` | `./data/items.json` | 저장 파일. 세션은 같은 폴더의 `sessions.json`. `:memory:` 면 저장 안 함 |
 * | `DISPENSER_PUBLIC_URL` | (없음) | 외부 주소. 예: `https://home-pc.tailxxxx.ts.net`. https 면 쿠키에 Secure 를 붙인다 |
 * | `DISPENSER_SESSION_DAYS` | 90 | 마지막 사용 후 며칠 동안 로그인을 유지할지 |
 * | `DISPENSER_TIMEZONE` | `Asia/Seoul` | 시간대 없는 시각을 해석할 기본 시간대 |
 * | `DISPENSER_ALLOW_QUERY_TOKEN` | `false` | 헤더를 못 넣는 봇을 위해 `?token=` 인증 허용 |
 * | `PORT` | 8080 | |
 */
data class ServerConfig(
    val port: Int = 8080,
    /** 고정 토큰 → 이름(source). */
    val tokens: Map<String, String> = emptyMap(),
    val password: String? = null,
    val dataFile: Path?,
    val publicUrl: String? = null,
    val sessionTtl: Duration = Duration.ofDays(90),
    val zone: ZoneId = ZoneId.of("Asia/Seoul"),
    val allowQueryToken: Boolean = false,
) {
    val sessionsFile: Path? get() = dataFile?.let { it.toAbsolutePath().resolveSibling("sessions.json") }

    /** 외부 주소가 https 면 쿠키를 Secure 로 굽는다. */
    val secureCookies: Boolean get() = publicUrl?.startsWith("https://") == true

    companion object {
        const val MIN_PASSWORD_LENGTH = 8

        fun fromEnv(env: Map<String, String> = System.getenv()): ServerConfig {
            val tokens = parseTokens(env["DISPENSER_TOKENS"].orEmpty())
            val password = env["DISPENSER_PASSWORD"]?.takeIf { it.isNotEmpty() }
            if (password != null) {
                require(password.length >= MIN_PASSWORD_LENGTH) { "DISPENSER_PASSWORD 는 ${MIN_PASSWORD_LENGTH}자 이상이어야 합니다" }
                if (password.length < 12) println("⚠️  DISPENSER_PASSWORD 가 짧아요. 인터넷(Funnel)에 열 거라면 12자 이상을 권장합니다.")
            }
            if (password == null && tokens.isEmpty()) {
                println("⚠️  DISPENSER_PASSWORD 도 DISPENSER_TOKENS 도 없어서 아무도 로그인할 수 없습니다. .env.example 을 참고하세요.")
            }
            val dataFile = when (val f = env["DISPENSER_DATA_FILE"]) {
                null, "" -> Paths.get("data", "items.json")
                ":memory:" -> null
                else -> Paths.get(f)
            }
            return ServerConfig(
                port = env["PORT"]?.toIntOrNull() ?: 8080,
                tokens = tokens,
                password = password,
                dataFile = dataFile,
                publicUrl = env["DISPENSER_PUBLIC_URL"]?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() },
                sessionTtl = Duration.ofDays(env["DISPENSER_SESSION_DAYS"]?.toLongOrNull() ?: 90),
                zone = env["DISPENSER_TIMEZONE"]?.takeIf { it.isNotBlank() }?.let(ZoneId::of) ?: ZoneId.of("Asia/Seoul"),
                allowQueryToken = env["DISPENSER_ALLOW_QUERY_TOKEN"].toBoolean(),
            )
        }

        fun parseTokens(spec: String): Map<String, String> =
            spec.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .associate { entry ->
                    val idx = entry.indexOf(':')
                    require(idx > 0 && idx < entry.length - 1) { "DISPENSER_TOKENS 형식 오류: '$entry' (이름:토큰)" }
                    val name = entry.substring(0, idx).trim()
                    val token = entry.substring(idx + 1).trim()
                    require(token.length >= 16) { "토큰 '$name' 이 너무 짧습니다 (16자 이상)" }
                    token to name
                }

        fun generateToken(): String {
            val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }
    }
}
