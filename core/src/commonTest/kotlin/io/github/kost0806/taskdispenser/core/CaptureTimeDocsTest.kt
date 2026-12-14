package io.github.kost0806.taskdispenser.core

import io.github.kost0806.taskdispenser.core.capture.QuickCapture
import io.github.kost0806.taskdispenser.core.dispense.SnoozePreset
import io.github.kost0806.taskdispenser.core.format.HumanFormat
import io.github.kost0806.taskdispenser.core.model.ItemFactory
import io.github.kost0806.taskdispenser.core.model.ItemInput
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import io.github.kost0806.taskdispenser.core.model.ValidationException
import io.github.kost0806.taskdispenser.core.store.ItemDoc
import io.github.kost0806.taskdispenser.core.store.TdJson
import io.github.kost0806.taskdispenser.core.time.FlexibleTime
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class CaptureTimeDocsTest {
    @Test
    fun shouldDoPhrasesAreDetected() {
        listOf("아 운동해야 하는데", "책 좀 읽어야 되는데ㅠㅠ", "방 청소 해야겠다", "영어 공부 하고 싶다", "치과 가야 할 텐데").forEach {
            assertEquals(ItemKind.SHOULD_DO, QuickCapture.classify(it).kind, it)
        }
        assertEquals(ItemKind.TASK, QuickCapture.classify("보고서 제출").kind)
    }

    @Test
    fun captureCleansAndDetectsUrgency() {
        assertEquals("운동해야 하는데", QuickCapture.classify("아 운동해야 하는데...").title)
        assertEquals(Priority.TOP, QuickCapture.classify("급 세금계산서 발행").priority)
        assertEquals(Priority.NORMAL, QuickCapture.classify("월급 들어왔는지 확인").priority)
        assertEquals(Priority.SOMEDAY, QuickCapture.classify("언젠가 기타 배우고 싶다").priority)
    }

    @Test
    fun flexibleTimeAcceptsCommonFormats() {
        val expected = Instant.parse("2026-12-05T09:00:00Z") // 서울 18:00
        assertEquals(expected, FlexibleTime.parse("2026-12-05T18:00:00+09:00"))
        assertEquals(expected, FlexibleTime.parse("2026-12-05T18:00"))
        assertEquals(expected, FlexibleTime.parse("2026-12-05 18:00"))
        assertEquals(Instant.parse("2026-12-05T14:59:00Z"), FlexibleTime.parse("2026-12-05"))
        assertFailsWith<ValidationException> { FlexibleTime.parse("내일 오후 3시") }
    }

    @Test
    fun factoryValidates() {
        val item = ItemFactory.create("id1", ItemInput(title = "  보고서  "), NOW, source = "pickle")
        assertEquals("보고서", item.title)
        assertEquals(Priority.NORMAL, item.priority)
        assertEquals("pickle", item.source)
        assertFailsWith<ValidationException> { ItemFactory.create("x", ItemInput(title = " "), NOW) }
        assertFailsWith<ValidationException> { ItemFactory.create("x", ItemInput(title = "a", priority = 6), NOW) }
        assertFailsWith<ValidationException> { ItemFactory.create("x", ItemInput(title = "a", estimatedMinutes = 0), NOW) }
        val captured = ItemFactory.fromCapture("c1", "아 운동해야 하는데", NOW, "pickle")
        assertEquals(ItemKind.SHOULD_DO, captured.kind)
        assertTrue(captured.needsReview)
    }

    @Test
    fun docRoundTripsThroughJsonAndMap() {
        val item = ItemFactory.create(
            "r1",
            ItemInput(kind = ItemKind.TASK, title = "회의", priority = 2, dueAt = NOW + 5.hours, scheduledAt = NOW + 1.hours, estimatedMinutes = 30),
            NOW,
            source = "app",
        )
        val doc = ItemDoc.of(item)
        assertEquals(item, TdJson.decodeFromString(ItemDoc.serializer(), TdJson.encodeToString(ItemDoc.serializer(), doc)).toItem())
        assertEquals(item, ItemDoc.fromMap("r1", doc.toMap()).toItem())
    }

    @Test
    fun humanFormatAndSnooze() {
        assertEquals("오늘 18:00", HumanFormat.dateTime(Instant.parse("2026-12-01T09:00:00Z"), NOW))
        assertEquals("내일 09:00", HumanFormat.dateTime(Instant.parse("2026-12-02T00:00:00Z"), NOW))
        assertEquals("12/5(토) 18:00", HumanFormat.dateTime(Instant.parse("2026-12-05T09:00:00Z"), NOW))
        assertEquals("12월 1일 (화) 12:00", HumanFormat.header(NOW))
        assertEquals("13:00", SnoozePreset.HOURS_1.hint(NOW))
        assertEquals("15:00", SnoozePreset.HOURS_3.hint(NOW))
        assertEquals("내일 09:00", SnoozePreset.TOMORROW.hint(NOW))
        assertEquals(Instant.parse("2026-12-01T10:00:00Z"), SnoozePreset.TONIGHT.until(NOW))
    }
}
