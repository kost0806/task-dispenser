package io.github.kost0806.taskdispenser.server

import java.nio.file.Path
import java.nio.file.Paths
import java.security.SecureRandom
import java.time.ZoneId
import java.util.Base64

/**
 * 환경변수로 설정한다.
 *
 * | 변수 | 기본값 | 설명 |
 * |---|---|---|
 * | `PORT` | 8080 | |
 * | `DISPENSER_TOKENS` | (없으면 임시 토큰 생성) | `이름:토큰` 쉼표 구분. 예: `app:xxx,pickle:yyy`. 이름이 항목의 `source`가 된다. |
 * | `DISPENSER_DATA_FILE` | `./data/items.json` | 저장 파일. `:memory:` 면 메모리에만 저장. |
 * | `DISPENSER_TIMEZONE` | `Asia/Seoul` | 시간대 없는 시각을 해석할 기본 시간대. |
 * | `DISPENSER_ALLOW_QUERY_TOKEN` | `false` | 헤더를 못 넣는 봇을 위해 `?token=` 인증 허용. |
 */
data class ServerConfig(
    val port: Int = 8080,
    /** token → 이름(source). */
    val tokens: Map<String, String>,
    val dataFile: Path?,
    val zone: ZoneId = ZoneId.of("Asia/Seoul"),
    val allowQueryToken: Boolean = false,
) {
    companion object {
        fun fromEnv(env: Map<String, String> = System.getenv()): ServerConfig {
            val tokens = parseTokens(env["DISPENSER_TOKENS"].orEmpty()).ifEmpty {
                val generated = generateToken()
                println(
                    """
                    |⚠️  DISPENSER_TOKENS 가 설정되지 않아 임시 토큰을 만들었습니다 (재시작하면 바뀜):
                    |    dev:$generated
                    |    운영에서는 DISPENSER_TOKENS="app:<랜덤>,pickle:<랜덤>" 처럼 설정하세요.
                    """.trimMargin(),
                )
                mapOf(generated to "dev")
            }
            val dataFile = when (val f = env["DISPENSER_DATA_FILE"]) {
                null, "" -> Paths.get("data", "items.json")
                ":memory:" -> null
                else -> Paths.get(f)
            }
            return ServerConfig(
                port = env["PORT"]?.toIntOrNull() ?: 8080,
                tokens = tokens,
                dataFile = dataFile,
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
            val bytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }
    }
}
