package io.github.kost0806.taskdispenser.core.store

import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import io.github.kost0806.taskdispenser.core.model.Priority
import kotlinx.datetime.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Firestore 경로. 앱·봇 웹·보안 규칙(firestore.rules)이 같은 이름을 쓴다.
 * - users/{owner}/items/{id}      할 일·해야하는데 ([ItemDoc])
 * - users/{owner}/state/draw      지금 뽑힌 캡슐 ([io.github.kost0806.taskdispenser.core.dispense.DrawState])
 * - users/{owner}/devices/{uid}   연결된 기기 ([DeviceDoc])
 * - pairCodes/{8자리}              연결 코드 ([PairCodeDoc])
 */
object Paths {
    fun items(owner: String) = "users/$owner/items"
    fun item(owner: String, id: String) = "users/$owner/items/$id"
    fun draw(owner: String) = "users/$owner/state/draw"
    fun devices(owner: String) = "users/$owner/devices"
    fun device(owner: String, uid: String) = "users/$owner/devices/$uid"
    fun pairCode(code: String) = "pairCodes/$code"
}

/** 문서 JSON: 모르는 필드는 무시하고, null 은 쓰지 않는다. */
val TdJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
}

/**
 * Firestore 에 저장되는 항목 문서. 필드는 snake_case, 시각은 epoch 밀리초(숫자).
 * 숫자로 두면 앱(Kotlin)·웹(JS)·규칙이 같은 값을 그대로 다룰 수 있다.
 */
@Serializable
data class ItemDoc(
    val id: String = "",
    val kind: String = ItemKind.TASK.key,
    val title: String = "",
    val note: String? = null,
    val priority: Int = Priority.DEFAULT.level,
    @SerialName("due_at") val dueAt: Long? = null,
    @SerialName("scheduled_at") val scheduledAt: Long? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    val status: String = ItemStatus.OPEN.key,
    @SerialName("snoozed_until") val snoozedUntil: Long? = null,
    @SerialName("last_done_at") val lastDoneAt: Long? = null,
    @SerialName("done_count") val doneCount: Int = 0,
    val source: String = "app",
    @SerialName("needs_review") val needsReview: Boolean = false,
    @SerialName("created_at") val createdAt: Long = 0,
    @SerialName("updated_at") val updatedAt: Long = 0,
    @SerialName("completed_at") val completedAt: Long? = null,
) {
    fun toItem(): Item = Item(
        id = id,
        kind = ItemKind.fromKey(kind),
        title = title,
        note = note,
        priority = Priority.fromLevelOrDefault(priority),
        dueAt = dueAt?.let(Instant::fromEpochMilliseconds),
        scheduledAt = scheduledAt?.let(Instant::fromEpochMilliseconds),
        estimatedMinutes = estimatedMinutes,
        status = ItemStatus.fromKey(status),
        snoozedUntil = snoozedUntil?.let(Instant::fromEpochMilliseconds),
        lastDoneAt = lastDoneAt?.let(Instant::fromEpochMilliseconds),
        doneCount = doneCount,
        source = source,
        needsReview = needsReview,
        createdAt = Instant.fromEpochMilliseconds(createdAt),
        updatedAt = Instant.fromEpochMilliseconds(updatedAt),
        completedAt = completedAt?.let(Instant::fromEpochMilliseconds),
    )

    /** Firestore(Android) 에 그대로 넣는 지도. null 필드는 빼지 않고 null 로 둬서 지우기도 된다. */
    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id, "kind" to kind, "title" to title, "note" to note, "priority" to priority,
        "due_at" to dueAt, "scheduled_at" to scheduledAt, "estimated_minutes" to estimatedMinutes,
        "status" to status, "snoozed_until" to snoozedUntil, "last_done_at" to lastDoneAt,
        "done_count" to doneCount, "source" to source, "needs_review" to needsReview,
        "created_at" to createdAt, "updated_at" to updatedAt, "completed_at" to completedAt,
    )

    companion object {
        fun of(item: Item) = ItemDoc(
            id = item.id,
            kind = item.kind.key,
            title = item.title,
            note = item.note,
            priority = item.priority.level,
            dueAt = item.dueAt?.toEpochMilliseconds(),
            scheduledAt = item.scheduledAt?.toEpochMilliseconds(),
            estimatedMinutes = item.estimatedMinutes,
            status = item.status.key,
            snoozedUntil = item.snoozedUntil?.toEpochMilliseconds(),
            lastDoneAt = item.lastDoneAt?.toEpochMilliseconds(),
            doneCount = item.doneCount,
            source = item.source,
            needsReview = item.needsReview,
            createdAt = item.createdAt.toEpochMilliseconds(),
            updatedAt = item.updatedAt.toEpochMilliseconds(),
            completedAt = item.completedAt?.toEpochMilliseconds(),
        )

        /** Firestore(Android) 문서 → 문서 객체. 숫자는 Long/Double 어느 쪽으로 와도 받는다. */
        fun fromMap(id: String, m: Map<String, Any?>) = ItemDoc(
            id = id,
            kind = m["kind"] as? String ?: ItemKind.TASK.key,
            title = m["title"] as? String ?: "",
            note = m["note"] as? String,
            priority = m.int("priority") ?: Priority.DEFAULT.level,
            dueAt = m.long("due_at"),
            scheduledAt = m.long("scheduled_at"),
            estimatedMinutes = m.int("estimated_minutes"),
            status = m["status"] as? String ?: ItemStatus.OPEN.key,
            snoozedUntil = m.long("snoozed_until"),
            lastDoneAt = m.long("last_done_at"),
            doneCount = m.int("done_count") ?: 0,
            source = m["source"] as? String ?: "app",
            needsReview = m["needs_review"] as? Boolean ?: false,
            createdAt = m.long("created_at") ?: 0,
            updatedAt = m.long("updated_at") ?: 0,
            completedAt = m.long("completed_at"),
        )
    }
}

/** 연결된 기기 (users/{owner}/devices/{uid}). 연결 코드로만 만들어진다. */
@Serializable
data class DeviceDoc(
    val name: String = "",
    /** 이 기기를 만든 연결 코드. 보안 규칙이 코드 문서와 맞춰 본다. */
    val code: String = "",
    @SerialName("created_at") val createdAt: Long = 0,
    @SerialName("last_used_at") val lastUsedAt: Long? = null,
)

/** 연결 코드 (pairCodes/{8자리}). 앱(주인)이 만들고, 5분 안에 한 번만 쓸 수 있다. */
@Serializable
data class PairCodeDoc(
    val owner: String = "",
    /** 붙일 기기 이름(예: pickle). 비어 있으면 기기 쪽에서 정한다. */
    val device: String = "",
    /** 만료 시각(epoch 밀리초). 보안 규칙은 request.time.toMillis() 와 비교한다. */
    @SerialName("expires_at") val expiresAt: Long = 0,
    @SerialName("claimed_by") val claimedBy: String? = null,
)

internal fun Map<String, Any?>.long(key: String): Long? = (this[key] as? Number)?.toLong()
internal fun Map<String, Any?>.int(key: String): Int? = (this[key] as? Number)?.toInt()
