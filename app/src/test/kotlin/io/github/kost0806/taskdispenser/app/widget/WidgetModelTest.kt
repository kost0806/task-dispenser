package io.github.kost0806.taskdispenser.app.widget

import io.github.kost0806.taskdispenser.core.dispense.DrawState
import io.github.kost0806.taskdispenser.core.dispense.Gacha
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class WidgetModelTest {
    /** 12월 1일 (화) 14:32 서울 */
    private val now = Instant.parse("2026-12-01T05:32:00Z")
    private val created = now - 3.days

    private fun task(id: String, title: String, priority: Priority = Priority.NORMAL, due: Instant? = null, scheduled: Instant? = null) =
        Item(id = id, kind = ItemKind.TASK, title = title, priority = priority, dueAt = due, scheduledAt = scheduled, createdAt = created, updatedAt = created)

    private val report = task("report", "분기 보고서 제출", Priority.HIGH, due = Instant.parse("2026-12-01T09:00:00Z"))
    private val mail = task("mail", "메일 답장", Priority.HIGH)
    private val items = listOf(report, mail)

    private fun drawn(items: List<Item>, at: Instant = now): DrawState = Gacha().draw(items, at, rand = 0.0)!!.state

    private fun build(items: List<Item>, state: DrawState? = null, memo: WidgetMemo = WidgetMemo(), at: Instant = now) =
        WidgetModels.build(items, state, memo, at)

    @Test
    fun `nothing drawn yet shows the machine and how many candidates there are`() {
        val m = build(items)

        assertEquals(Phase.BEFORE, m.phase)
        assertEquals(2, m.machine.size)
        assertEquals(m.pool.size, WidgetCopies.of(m, WidgetSize.M, big = false).caption.filter { it.isDigit() }.toInt())
    }

    @Test
    fun `a valid draw shows the capsule with its deadline as a clock time`() {
        val state = drawn(items)
        val m = build(items, state, at = now + 10.minutes)

        assertEquals(Phase.DRAWN, m.phase)
        val card = assertNotNull(m.drawn)
        assertEquals(state.itemId, card.itemId)
        assertEquals("14:32", card.drawnAt)
        assertEquals(2, card.rerollsLeft)
        if (card.itemId == report.id) assertEquals(Meta(MetaIcon.FLAG, "마감 오늘 18:00"), card.meta)
    }

    @Test
    fun `drawing shows for a minute at most so a crash cannot leave it spinning`() {
        val start = now.toEpochMilliseconds()

        assertEquals(Phase.DRAWING, build(items, memo = WidgetMemo(drawingSince = start), at = now + 10.seconds).phase)
        assertEquals(now + 1.minutes, build(items, memo = WidgetMemo(drawingSince = start), at = now + 10.seconds).until)
        assertEquals(Phase.BEFORE, build(items, memo = WidgetMemo(drawingSince = start), at = now + 2.minutes).phase)
    }

    @Test
    fun `finishing from the widget shows done with undo until the next draw or fifteen seconds`() {
        val state = drawn(items)
        val left = items.filter { it.id != state.itemId }
        val doneAt = now + 5.minutes
        val done = WidgetMemo(done = DoneMemo(state.itemId, "끝낸 것", doneAt.toEpochMilliseconds()))

        val m = build(left, state, done, at = doneAt + 10.seconds)
        assertEquals(Phase.DONE, m.phase)
        assertEquals("끝낸 것", m.doneTitle)
        assertEquals(CopyIcon.CHECK, WidgetCopies.of(m, WidgetSize.M, big = false).titleIcon)
        // 15초 뒤에 다시 그린다
        assertEquals(doneAt + 15.seconds, m.until)

        // 15초가 지나면 뽑기 전으로
        assertEquals(Phase.DONE, build(left, state, done, at = doneAt + 14.seconds).phase)
        val after = build(left, state, done, at = doneAt + 15.seconds)
        assertEquals(Phase.BEFORE, after.phase)
        assertNull(after.until)
        // 그 사이에 (앱·피클에서) 새로 뽑았으면 뽑힌 캡슐
        val next = drawn(left, doneAt + 5.seconds)
        assertEquals(Phase.DRAWN, build(left, next, done, at = doneAt + 10.seconds).phase)
    }

    @Test
    fun `a failed draw says so until a later draw succeeds`() {
        val failed = WidgetMemo(failedAt = now.toEpochMilliseconds())

        val m = build(items, memo = failed, at = now + 1.minutes)
        assertEquals(Phase.OFFLINE, m.phase)
        assertEquals(true, WidgetCopies.of(m, WidgetSize.ROW, big = false).danger)

        val later = drawn(items, now + 2.minutes)
        assertEquals(Phase.DRAWN, build(items, later, failed, at = now + 3.minutes).phase)
    }

    @Test
    fun `an empty machine names the next appointment`() {
        val dentist = task("dentist", "치과", scheduled = Instant.parse("2026-12-02T05:00:00Z"))
        val m = build(listOf(dentist))

        assertEquals(Phase.EMPTY, m.phase)
        assertEquals("다음 일정은 내일 14:00 치과예요.", WidgetCopies.of(m, WidgetSize.M, big = false).caption)
        assertEquals("다음 일정 내일 14:00", WidgetCopies.of(m, WidgetSize.ROW, big = false).caption)
        assertEquals("캡슐이 없어요", WidgetCopies.of(m, WidgetSize.S, big = false).title)
    }

    @Test
    fun `an empty machine with nothing coming up just says everything is done`() {
        val m = build(emptyList())

        assertEquals(Phase.EMPTY, m.phase)
        assertNull(m.nextAt)
        assertEquals("들어온 할 일을 다 끝냈어요.", WidgetCopies.of(m, WidgetSize.M, big = false).caption)
    }

    @Test
    fun `a capsule pushed out by something urgent asks to draw again`() {
        val low = task("low", "책상 정리", Priority.SOMEDAY)
        val state = drawn(listOf(low))
        val urgent = task("urgent", "세금 내기", Priority.TOP, due = now - 2.hours)

        val m = build(listOf(low, urgent), state)

        assertEquals(Phase.STALE, m.phase)
        assertEquals("밀려났어요", WidgetCopies.of(m, WidgetSize.S, big = false).title)
        assertEquals(CopyIcon.INFO, WidgetCopies.of(m, WidgetSize.S, big = false).titleIcon)
    }

    @Test
    fun `large text makes the default size use the short one-line copy but keeps its icons`() {
        val stale = WidgetModel(Phase.STALE)

        val c = WidgetCopies.of(stale, WidgetSize.M, big = true)

        assertEquals("밀려났어요", c.title)
        assertEquals("급한 일이 생겼어요", c.caption)
        assertEquals(CopyIcon.INFO, c.captionIcon)
    }

    @Test
    fun `a should-do capsule shows how long it has waited`() {
        val run = Item(
            id = "run", kind = ItemKind.SHOULD_DO, title = "운동", lastDoneAt = now - 6.days, doneCount = 3,
            createdAt = created - 30.days, updatedAt = now - 6.days,
        )

        assertEquals(Meta(MetaIcon.CLOCK, "마지막으로 한 지 6일"), WidgetModels.meta(run, now))
        assertEquals(Meta(MetaIcon.CLOCK, "아직 안 해봄"), WidgetModels.meta(run.copy(lastDoneAt = null, doneCount = 0), now))
    }

    @Test
    fun `sizes follow the design thresholds`() {
        assertEquals(WidgetSize.M, WidgetSize.of(358f, 192f))
        assertEquals(WidgetSize.S, WidgetSize.of(175f, 192f))
        assertEquals(WidgetSize.ROW, WidgetSize.of(358f, 92f))
        // 폭도 높이도 모자라면 한 줄
        assertEquals(WidgetSize.ROW, WidgetSize.of(175f, 92f))
    }

    @Test
    fun `the copula follows the last sound`() {
        assertEquals("예요", WidgetCopies.eyo("치과"))
        assertEquals("이에요", WidgetCopies.eyo("회의실"))
        assertEquals("이에요", WidgetCopies.eyo("14:01"))
        assertEquals("예요", WidgetCopies.eyo("14:02"))
    }
}
