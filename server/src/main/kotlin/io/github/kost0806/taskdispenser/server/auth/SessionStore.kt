package io.github.kost0806.taskdispenser.server.auth

import io.github.kost0806.taskdispenser.core.api.ApiJson
import io.github.kost0806.taskdispenser.server.ServerConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * 로그인 세션. 피클 같은 브라우저 에이전트가 한 번 로그인하면 계속 쓸 수 있도록
 * 서버 재시작 후에도 유지되게 파일에 저장한다.
 *
 * 토큰 원문은 저장하지 않고 SHA-256 해시만 저장한다(파일이 새도 세션을 탈취할 수 없게).
 */
@Serializable
data class SessionRecord(
    /** 목록·로그아웃용 공개 id. 토큰이 아니다. */
    val id: String,
    @SerialName("token_hash") val tokenHash: String,
    /** 기기 이름. 항목의 source 로도 쓰인다. 예: "pickle", "android". */
    val label: String,
    /** "web"(브라우저 쿠키) 또는 "api"(앱 Bearer). */
    val kind: String,
    /** 웹 폼 위조 방지 토큰. */
    val csrf: String,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("last_seen_at") val lastSeenAt: Long,
    @SerialName("expires_at") val expiresAt: Long,
    @SerialName("user_agent") val userAgent: String? = null,
)

class SessionStore(
    private val file: Path?,
    private val clock: Clock = Clock.systemUTC(),
    private val ttl: Duration = Duration.ofDays(90),
    /** 마지막 사용 시각 갱신(=만료 연장)을 이 간격 이상일 때만 해서 파일 쓰기를 줄인다. */
    private val touchInterval: Duration = Duration.ofHours(1),
) {
    data class Resolved(val record: SessionRecord, val renewed: Boolean)

    private val random = SecureRandom()
    private val sessions = LinkedHashMap<String, SessionRecord>() // tokenHash → record

    init {
        if (file != null && Files.exists(file)) {
            ApiJson.decodeFromString(ListSerializer(SessionRecord.serializer()), Files.readString(file))
                .forEach { sessions[it.tokenHash] = it }
        }
    }

    /** @return 토큰 원문(쿠키/응답으로 한 번만 내보냄)과 기록. */
    @Synchronized
    fun create(label: String, kind: String, userAgent: String? = null): Pair<String, SessionRecord> {
        val token = randomToken(32)
        val now = clock.millis()
        val record = SessionRecord(
            id = randomToken(9),
            tokenHash = hash(token),
            label = label,
            kind = kind,
            csrf = randomToken(18),
            createdAt = now,
            lastSeenAt = now,
            expiresAt = now + ttl.toMillis(),
            userAgent = userAgent?.take(160),
        )
        sessions[record.tokenHash] = record
        purgeExpired(now)
        persist()
        return token to record
    }

    /** 토큰으로 세션을 찾는다. 쓸 때마다 만료가 [ttl] 만큼 뒤로 밀린다(슬라이딩). */
    @Synchronized
    fun resolve(token: String): Resolved? {
        if (token.isBlank() || token.length > 200) return null
        val key = hash(token)
        val record = sessions[key] ?: return null
        val now = clock.millis()
        if (record.expiresAt <= now) {
            sessions.remove(key)
            persist()
            return null
        }
        if (now - record.lastSeenAt < touchInterval.toMillis()) return Resolved(record, renewed = false)
        val touched = record.copy(lastSeenAt = now, expiresAt = now + ttl.toMillis())
        sessions[key] = touched
        persist()
        return Resolved(touched, renewed = true)
    }

    @Synchronized
    fun list(): List<SessionRecord> {
        purgeExpired(clock.millis())
        return sessions.values.sortedByDescending { it.lastSeenAt }
    }

    @Synchronized
    fun revoke(id: String): Boolean {
        val key = sessions.values.firstOrNull { it.id == id }?.tokenHash ?: return false
        sessions.remove(key)
        persist()
        return true
    }

    @Synchronized
    fun revokeToken(token: String) {
        if (sessions.remove(hash(token)) != null) persist()
    }

    val ttlSeconds: Long get() = ttl.seconds

    fun expiresAt(record: SessionRecord): Instant = Instant.ofEpochMilli(record.expiresAt)

    private fun purgeExpired(now: Long) {
        sessions.values.removeAll { it.expiresAt <= now }
    }

    private fun persist() {
        if (file == null) return
        file.toAbsolutePath().parent?.let { Files.createDirectories(it) }
        val tmp = file.resolveSibling(file.fileName.toString() + ".tmp")
        Files.writeString(tmp, ApiJson.encodeToString(ListSerializer(SessionRecord.serializer()), sessions.values.toList()))
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    private fun randomToken(bytes: Int): String =
        java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(bytes).also { random.nextBytes(it) })

    companion object {
        fun hash(token: String): String =
            MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString("") { "%02x".format(it) }

        fun forConfig(config: ServerConfig, clock: Clock = Clock.systemUTC()) =
            SessionStore(config.sessionsFile, clock, config.sessionTtl)
    }
}
