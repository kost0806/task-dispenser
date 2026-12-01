package io.github.kost0806.taskdispenser.core

import io.github.kost0806.taskdispenser.core.api.ApiJson
import io.github.kost0806.taskdispenser.core.api.CreateItemRequest
import io.github.kost0806.taskdispenser.core.api.ItemCommands
import io.github.kost0806.taskdispenser.core.api.ItemDto
import io.github.kost0806.taskdispenser.core.api.UpdateItemRequest
import io.github.kost0806.taskdispenser.core.api.ValidationException
import io.github.kost0806.taskdispenser.core.api.toDto
import io.github.kost0806.taskdispenser.core.api.toItem
import io.github.kost0806.taskdispenser.core.capture.QuickCapture
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import io.github.kost0806.taskdispenser.core.time.FlexibleTime
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CaptureAndTimeTest {
    private val seoul = ZoneId.of("Asia/Seoul")
    private val now = Instant.parse("2026-12-01T03:00:00Z")

    @Test
    fun `should-do phrases are detected`() {
        listOf("아 운동해야 하는데", "책 좀 읽어야 되는데ㅠㅠ", "방 청소 해야겠다", "영어 공부 하고 싶다", "치과 가야 할 텐데").forEach {
            assertEquals(ItemKind.SHOULD_DO, QuickCapture.classify(it).kind, it)
        }
        assertEquals(ItemKind.TASK, QuickCapture.classify("보고서 제출").kind)
    }

    @Test
    fun `capture cleans interjections and detects urgency`() {
        val r = QuickCapture.classify("아 운동해야 하는데...")
        assertEquals("운동해야 하는데", r.title)
        assertEquals(Priority.TOP, QuickCapture.classify("급 세금계산서 발행").priority)
        assertEquals(Priority.NORMAL, QuickCapture.classify("월급 들어왔는지 확인").priority)
        val someday = QuickCapture.classify("언젠가 기타 배우고 싶다")
        assertEquals(Priority.SOMEDAY, someday.priority)
        assertEquals(ItemKind.SHOULD_DO, someday.kind)
    }

    @Test
    fun `flexible time accepts common formats`() {
        assertEquals(Instant.parse("2026-12-05T09:00:00Z"), FlexibleTime.parse("2026-12-05T18:00:00+09:00", seoul))
        assertEquals(Instant.parse("2026-12-05T09:00:00Z"), FlexibleTime.parse("2026-12-05 18:00", seoul))
        assertEquals(Instant.parse("2026-12-05T14:59:00Z"), FlexibleTime.parse("2026-12-05", seoul))
        assertFailsWith<IllegalArgumentException> { FlexibleTime.parse("내일 오후 3시", seoul) }
    }

    @Test
    fun `create validates and applies defaults`() {
        val item = ItemCommands.create(CreateItemRequest(title = "  보고서  "), now, seoul, "pickle")
        assertEquals("보고서", item.title)
        assertEquals(Priority.NORMAL, item.priority)
        assertEquals("pickle", item.source)
        assertFailsWith<ValidationException> { ItemCommands.create(CreateItemRequest(title = " "), now, seoul, "x") }
        assertFailsWith<ValidationException> { ItemCommands.create(CreateItemRequest(title = "a", priority = 6), now, seoul, "x") }
        assertFailsWith<ValidationException> { ItemCommands.create(CreateItemRequest(title = "a", dueAt = "언젠가"), now, seoul, "x") }
    }

    @Test
    fun `update can clear fields`() {
        val item = ItemCommands.create(CreateItemRequest(title = "a", dueAt = "2026-12-05"), now, seoul, "app")
        val updated = ItemCommands.update(item, UpdateItemRequest(priority = 5, clear = listOf("due_at")), now, seoul)
        assertEquals(Priority.TOP, updated.priority)
        assertNull(updated.dueAt)
    }

    @Test
    fun `dto round trip keeps everything`() {
        val item = ItemCommands.create(
            CreateItemRequest(title = "회의", kind = ItemKind.TASK, priority = 2, dueAt = "2026-12-05", scheduledAt = "2026-12-04T14:00"),
            now, seoul, "mcp",
        )
        val json = ApiJson.encodeToString(ItemDto.serializer(), item.toDto(seoul))
        val back = ApiJson.decodeFromString(ItemDto.serializer(), json).toItem()
        assertEquals(item, back)
    }
}
