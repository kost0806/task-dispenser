package io.github.kost0806.taskdispenser.server

import io.github.kost0806.taskdispenser.core.api.CreateItemRequest
import io.github.kost0806.taskdispenser.core.api.ItemCommands
import io.github.kost0806.taskdispenser.core.api.ItemDto
import io.github.kost0806.taskdispenser.core.api.NextItemDto
import io.github.kost0806.taskdispenser.core.api.NextResponse
import io.github.kost0806.taskdispenser.core.api.SnoozeRequest
import io.github.kost0806.taskdispenser.core.api.SyncPullResponse
import io.github.kost0806.taskdispenser.core.api.SyncPushResponse
import io.github.kost0806.taskdispenser.core.api.UpdateItemRequest
import io.github.kost0806.taskdispenser.core.api.ValidationException
import io.github.kost0806.taskdispenser.core.api.toDto
import io.github.kost0806.taskdispenser.core.api.toItem
import io.github.kost0806.taskdispenser.core.capture.QuickCapture
import io.github.kost0806.taskdispenser.core.dispense.Dispenser
import io.github.kost0806.taskdispenser.core.dispense.ScoredItem
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import io.github.kost0806.taskdispenser.core.time.FlexibleTime
import io.github.kost0806.taskdispenser.server.store.ItemStore
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class NotFoundException(message: String) : RuntimeException(message)

/**
 * REST 라우트와 MCP 도구가 공통으로 쓰는 비즈니스 로직.
 * 1인용이라 전체를 하나의 락으로 직렬화한다.
 */
class DispenserService(
    private val store: ItemStore,
    val zone: ZoneId,
    private val clock: Clock = Clock.systemUTC(),
    private val dispenser: Dispenser = Dispenser(zone = zone),
) {
    private val lock = Any()

    /** 앱(Room)이 밀리초 단위로 저장하므로 서버도 밀리초로 맞춰 LWW 비교가 어긋나지 않게 한다. */
    fun now(): Instant = clock.instant().truncatedTo(ChronoUnit.MILLIS)

    data class CreateResult(val item: Item, val created: Boolean)

    fun create(req: CreateItemRequest, source: String): CreateResult = synchronized(lock) {
        req.id?.let { id -> store.get(id)?.takeIf { !it.deleted }?.let { return CreateResult(it, created = false) } }
        val item = ItemCommands.create(req, now(), zone, source)
        store.put(item)
        CreateResult(item, created = true)
    }

    /** 자연어 한 줄 그대로 받기. 대충 분류해서 needsReview 표시. */
    fun capture(text: String, source: String): Item = synchronized(lock) {
        if (text.isBlank()) throw ValidationException("text는 비어 있을 수 없습니다")
        val r = QuickCapture.classify(text)
        val item = ItemCommands.create(
            CreateItemRequest(title = r.title.take(Item.MAX_TITLE_LENGTH), kind = r.kind, priority = r.priority.level),
            now(), zone, source,
        ).copy(needsReview = true, note = text.trim().takeIf { it != r.title })
        store.put(item)
        item
    }

    fun get(id: String): Item = store.get(id)?.takeIf { !it.deleted } ?: throw NotFoundException("항목을 찾을 수 없어요: $id")

    fun list(kind: ItemKind? = null, status: ItemStatus? = ItemStatus.OPEN, limit: Int = 100): List<Item> =
        store.all().asSequence()
            .filter { !it.deleted }
            .filter { kind == null || it.kind == kind }
            .filter { status == null || it.status == status }
            .sortedWith(
                compareBy<Item, Instant?>(nullsLast<Instant>()) { it.scheduledAt ?: it.dueAt }
                    .thenByDescending { it.priority.level } // 숫자가 클수록 중요
                    .thenByDescending { it.createdAt },
            )
            .take(limit.coerceIn(1, 500))
            .toList()

    fun update(id: String, req: UpdateItemRequest): Item = mutate(id) { ItemCommands.update(it, req, now(), zone) }

    fun complete(id: String, final: Boolean): Item = mutate(id) { it.complete(now(), final) }

    fun snooze(id: String, req: SnoozeRequest): Item = mutate(id) { it.snooze(ItemCommands.snoozeUntil(req, now(), zone), now()) }

    fun delete(id: String): Item = mutate(id) { it.markDeleted(now()) }

    fun drop(id: String): Item = mutate(id) { it.drop(now()) }

    fun reopen(id: String): Item = mutate(id) { it.reopen(now()) }

    /** 끝낸 것(완료 + 그만둔 것), 최근 순. */
    fun listFinished(limit: Int = 100): List<Item> =
        store.all()
            .filter { !it.deleted && it.status != ItemStatus.OPEN }
            .sortedByDescending { it.completedAt ?: it.updatedAt }
            .take(limit.coerceIn(1, 500))

    /** 화면(웹)용 순서 결과. */
    data class Snapshot(
        val now: Instant,
        val ranked: List<ScoredItem>,
        val upcoming: List<Item>,
        val reviewCount: Int,
    )

    fun snapshot(count: Int = 6): Snapshot {
        val now = now()
        val all = store.all()
        return Snapshot(
            now = now,
            ranked = dispenser.rank(all, now).take(count.coerceIn(1, 50)),
            upcoming = dispenser.upcoming(all, now, Duration.ofHours(24)).take(5),
            reviewCount = all.count { it.isActive && it.needsReview },
        )
    }

    fun next(count: Int = 1): NextResponse {
        val snap = snapshot(count.coerceIn(1, 20))
        val now = snap.now
        val ranked = snap.ranked
        val upcoming = snap.upcoming
        val message = when {
            ranked.isNotEmpty() -> "지금 할 일: ${ItemCommands.summarize(ranked.first().item, zone)}"
            upcoming.isNotEmpty() -> "지금 당장 할 일은 없어요. 다음 일정: ${ItemCommands.summarize(upcoming.first(), zone)}"
            else -> "할 일이 없어요. 쉬세요! 🎉"
        }
        return NextResponse(
            items = ranked.map { s ->
                NextItemDto(
                    item = s.item.toDto(zone),
                    score = s.scoreInt,
                    reasons = s.reasons.map { "${it.label} (+${it.points.toInt()})" },
                    explanation = s.explain(),
                )
            },
            upcoming = upcoming.map { it.toDto(zone) },
            generatedAt = FlexibleTime.format(now, zone),
            message = message,
        )
    }

    fun syncPull(since: Long): SyncPullResponse = synchronized(lock) {
        SyncPullResponse(items = store.changesSince(since).map { it.toDto(zone) }, cursor = store.revision)
    }

    /** 앱에서 올라온 변경분. updated_at 이 더 최신인 쪽이 이긴다(Last-Write-Wins). */
    fun syncPush(items: List<ItemDto>): SyncPushResponse = synchronized(lock) {
        var accepted = 0
        var ignored = 0
        items.forEach { dto ->
            val incoming = try {
                dto.toItem()
            } catch (e: IllegalArgumentException) {
                throw ValidationException("동기화 항목 ${dto.id} 형식 오류: ${e.message}")
            }
            val existing = store.get(incoming.id)
            if (existing == null || incoming.updatedAt.isAfter(existing.updatedAt)) {
                store.put(incoming)
                accepted++
            } else {
                ignored++
            }
        }
        SyncPushResponse(accepted = accepted, ignored = ignored, cursor = store.revision)
    }

    private fun mutate(id: String, block: (Item) -> Item): Item = synchronized(lock) {
        val updated = block(get(id))
        store.put(updated)
        updated
    }
}
