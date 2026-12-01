package io.github.kost0806.taskdispenser.core.api

import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import io.github.kost0806.taskdispenser.core.model.Priority
import io.github.kost0806.taskdispenser.core.time.FlexibleTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.ZoneId

/**
 * 외부(봇·앱 동기화)와 주고받는 JSON 형식. 필드명은 snake_case, 시각은 시간대 포함 ISO-8601 문자열.
 * 자세한 명세는 docs/API.md, server/src/main/resources/openapi.yaml.
 */
@Serializable
data class ItemDto(
    val id: String,
    val kind: ItemKind,
    val title: String,
    val note: String? = null,
    val priority: Int = Priority.DEFAULT.level,
    @SerialName("due_at") val dueAt: String? = null,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    val status: ItemStatus = ItemStatus.OPEN,
    @SerialName("snoozed_until") val snoozedUntil: String? = null,
    @SerialName("last_done_at") val lastDoneAt: String? = null,
    @SerialName("done_count") val doneCount: Int = 0,
    val source: String = "app",
    @SerialName("needs_review") val needsReview: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("completed_at") val completedAt: String? = null,
    val deleted: Boolean = false,
)

fun Item.toDto(zone: ZoneId): ItemDto = ItemDto(
    id = id,
    kind = kind,
    title = title,
    note = note,
    priority = priority.level,
    dueAt = dueAt?.let { FlexibleTime.format(it, zone) },
    scheduledAt = scheduledAt?.let { FlexibleTime.format(it, zone) },
    estimatedMinutes = estimatedMinutes,
    status = status,
    snoozedUntil = snoozedUntil?.let { FlexibleTime.format(it, zone) },
    lastDoneAt = lastDoneAt?.let { FlexibleTime.format(it, zone) },
    doneCount = doneCount,
    source = source,
    needsReview = needsReview,
    createdAt = FlexibleTime.format(createdAt, zone),
    updatedAt = FlexibleTime.format(updatedAt, zone),
    completedAt = completedAt?.let { FlexibleTime.format(it, zone) },
    deleted = deleted,
)

fun ItemDto.toItem(): Item = Item(
    id = id,
    kind = kind,
    title = title,
    note = note,
    priority = Priority.fromLevel(priority),
    dueAt = dueAt?.let(FlexibleTime::parseStrict),
    scheduledAt = scheduledAt?.let(FlexibleTime::parseStrict),
    estimatedMinutes = estimatedMinutes,
    status = status,
    snoozedUntil = snoozedUntil?.let(FlexibleTime::parseStrict),
    lastDoneAt = lastDoneAt?.let(FlexibleTime::parseStrict),
    doneCount = doneCount,
    source = source,
    needsReview = needsReview,
    createdAt = FlexibleTime.parseStrict(createdAt),
    updatedAt = FlexibleTime.parseStrict(updatedAt),
    completedAt = completedAt?.let(FlexibleTime::parseStrict),
    deleted = deleted,
)

/** 항목 생성. [id]를 주면 멱등(같은 id로 재시도해도 중복 생성 안 됨). */
@Serializable
data class CreateItemRequest(
    val title: String,
    val kind: ItemKind = ItemKind.TASK,
    val note: String? = null,
    val priority: Int? = null,
    @SerialName("due_at") val dueAt: String? = null,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    val id: String? = null,
)

/** 부분 수정. 값을 지우려면 [clear]에 필드명을 넣는다 (예: ["due_at"]). */
@Serializable
data class UpdateItemRequest(
    val title: String? = null,
    val kind: ItemKind? = null,
    val note: String? = null,
    val priority: Int? = null,
    @SerialName("due_at") val dueAt: String? = null,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    val status: ItemStatus? = null,
    val clear: List<String> = emptyList(),
)

@Serializable
data class CompleteRequest(
    /** 해야하는데를 "오늘 했다"가 아니라 아예 끝낼 때 true. 테스크에는 의미 없음. */
    val final: Boolean = false,
)

@Serializable
data class SnoozeRequest(
    val minutes: Int? = null,
    val until: String? = null,
)

@Serializable
data class InboxRequest(val text: String)

@Serializable
data class NextItemDto(
    val item: ItemDto,
    val score: Int,
    val reasons: List<String>,
    val explanation: String,
)

@Serializable
data class NextResponse(
    /** 점수순으로 정렬된 "지금 할 일". 첫 번째가 배출 1순위. */
    val items: List<NextItemDto>,
    /** 아직 시각이 안 된 오늘~내일 일정(참고용). */
    val upcoming: List<ItemDto> = emptyList(),
    @SerialName("generated_at") val generatedAt: String,
    /** 사람에게 그대로 보여줘도 되는 한 줄 안내. */
    val message: String,
)

@Serializable
data class ItemListResponse(val items: List<ItemDto>)

@Serializable
data class SyncPullResponse(val items: List<ItemDto>, val cursor: Long)

@Serializable
data class SyncPushRequest(val items: List<ItemDto>)

@Serializable
data class SyncPushResponse(val accepted: Int, val ignored: Int, val cursor: Long)

@Serializable
data class ErrorResponse(val error: String, val message: String)

/** 앱 등 API 클라이언트의 비밀번호 로그인. 받은 token 을 Bearer 로 쓴다. */
@Serializable
data class LoginRequest(
    val password: String,
    /** 기기 이름. 이 기기로 만든 항목의 source 가 된다. */
    val device: String? = null,
)

@Serializable
data class LoginResponse(
    val token: String,
    val device: String,
    @SerialName("session_id") val sessionId: String,
    /** 마지막 사용 후 이 기간 동안 유지되며, 쓸 때마다 연장된다. */
    @SerialName("expires_at") val expiresAt: String,
)

/** 서버·앱이 같은 설정으로 JSON을 다루도록 공유. */
val ApiJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
    prettyPrint = false
}
