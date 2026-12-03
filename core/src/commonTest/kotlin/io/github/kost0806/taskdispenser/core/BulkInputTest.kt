package io.github.kost0806.taskdispenser.core

import io.github.kost0806.taskdispenser.core.model.BulkInput
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ValidationException
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BulkInputTest {
    private fun fails(text: String): String = assertFailsWith<ValidationException> { BulkInput.parse(text) }.message.orEmpty()

    @Test
    fun arrayOfItemsIsParsedWithEveryField() {
        val list = BulkInput.parse(
            """[{"title":"치과 예약","kind":"task","priority":5,"due_at":"2026-12-05T18:00","scheduled_at":"2026-12-05","estimated_minutes":30,"note":"오후"},
               {"title":"운동","kind":"should_do"}]""",
        )
        assertEquals(2, list.size)
        val a = list[0]
        assertEquals("치과 예약", a.title)
        assertEquals(ItemKind.TASK, a.kind)
        assertEquals(5, a.priority)
        assertEquals(Instant.parse("2026-12-05T09:00:00Z"), a.dueAt)
        assertEquals(Instant.parse("2026-12-05T00:00:00Z"), a.scheduledAt) // 날짜만 → 서울 오전 9시
        assertEquals(30, a.estimatedMinutes)
        assertEquals("오후", a.note)
        assertEquals(ItemKind.SHOULD_DO, list[1].kind)
        assertNull(list[1].priority)
    }

    @Test
    fun singleObjectAndItemsWrapperAreAccepted() {
        assertEquals("하나", BulkInput.parse("""{"title":"하나"}""").single().title)
        assertEquals(2, BulkInput.parse("""{"items":[{"title":"a"},{"title":"b"}]}""").size)
    }

    @Test
    fun numbersAsStringsAndKoreanKindsAreAccepted() {
        val a = BulkInput.parse("""[{"title":"a","priority":"4","estimated_minutes":"15","kind":"해야하는데","due_at":null}]""").single()
        assertEquals(4, a.priority)
        assertEquals(15, a.estimatedMinutes)
        assertEquals(ItemKind.SHOULD_DO, a.kind)
        assertNull(a.dueAt)
    }

    @Test
    fun errorsNameTheItemAndTheProblem() {
        assertTrue(fails("""[{"title":"a"},{"title":""}]""").startsWith("2번째 항목: 제목을 써 주세요"))
        assertTrue(fails("""[{"title":"a","priority":7}]""").startsWith("1번째 항목(a): 우선순위는"))
        assertTrue(fails("""[{"title":"a","deadline":"2026-12-05"}]""").contains("모르는 칸이에요: deadline"))
        assertTrue(fails("""[{"title":"a","due_at":"내일"}]""").contains("마감 형식을 이해하지 못했어요"))
        assertTrue(fails("""[{"title":"a","kind":"todo"}]""").contains("kind 는"))
        assertTrue(fails("""[{"title":"a","estimated_minutes":"30분"}]""").contains("예상 시간은 숫자"))
        assertTrue(fails("""[{"title":"a","estimated_minutes":0}]""").contains("예상 시간은 1~"))
        assertTrue(fails("""["그냥 글자"]""").startsWith("1번째 항목: { }"))
    }

    @Test
    fun brokenEmptyOrOversizedInputIsRefused() {
        assertTrue(fails("").startsWith("JSON 칸이 비어 있어요"))
        assertTrue(fails("""[{"title":"a",}""").startsWith("JSON 형식이 틀렸어요"))
        assertTrue(fails("[]").startsWith("넣을 항목이 없어요"))
        assertTrue(fails("\"글자\"").startsWith("항목 목록"))
        val many = (1..BulkInput.MAX_ITEMS + 1).joinToString(",", "[", "]") { """{"title":"t$it"}""" }
        assertTrue(fails(many).startsWith("한 번에 ${BulkInput.MAX_ITEMS}개까지"))
    }

    @Test
    fun exampleInTheHintIsValid() {
        assertEquals(2, BulkInput.parse(BulkInput.EXAMPLE).size)
    }
}
