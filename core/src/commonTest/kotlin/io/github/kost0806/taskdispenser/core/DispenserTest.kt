package io.github.kost0806.taskdispenser.core

import io.github.kost0806.taskdispenser.core.dispense.Dispenser
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import io.github.kost0806.taskdispenser.core.model.Priority
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class DispenserTest {
    private val dispenser = Dispenser()

    @Test
    fun higherPriorityWinsWithoutDates() {
        val ranked = dispenser.rank(listOf(item("low", priority = Priority.LOW), item("high", priority = Priority.TOP)), NOW)
        assertEquals(listOf("high", "low"), ranked.map { it.item.id })
    }

    @Test
    fun imminentDeadlineBeatsHigherPriorityFarDeadline() {
        val ranked = dispenser.rank(
            listOf(item("p5-next-week", priority = Priority.TOP, dueIn = 7.days), item("p3-in-2h", dueIn = 2.hours)),
            NOW,
        )
        assertEquals("p3-in-2h", ranked.first().item.id)
    }

    @Test
    fun overdueComesBeforeEverythingButCurrentSchedule() {
        val ranked = dispenser.rank(
            listOf(
                item("p5", priority = Priority.TOP),
                item("overdue", priority = Priority.LOW, dueIn = (-3).hours),
                item("meeting-now", priority = Priority.LOW, scheduledIn = 5.minutes),
            ),
            NOW,
        )
        assertEquals(listOf("meeting-now", "overdue", "p5"), ranked.map { it.item.id })
    }

    @Test
    fun futureScheduleWaitsButShowsAsUpcoming() {
        val later = item("later", scheduledIn = 3.hours)
        assertNull(dispenser.score(later, NOW))
        assertEquals(listOf("later"), dispenser.upcoming(listOf(later), NOW).map { it.id })
    }

    @Test
    fun snoozedAndFinishedAreSkipped() {
        val snoozed = item("snoozed").snooze(30.minutes, NOW)
        val done = item("done").complete(NOW)
        val dropped = item("dropped").drop(NOW)
        assertTrue(dispenser.rank(listOf(snoozed, done, dropped), NOW).isEmpty())
        assertEquals("snoozed", dispenser.rank(listOf(snoozed), NOW + 31.minutes).first().item.id)
    }

    @Test
    fun shouldDoYieldsThenRisesWhenStale() {
        val task = item("task")
        val fresh = item("exercise", kind = ItemKind.SHOULD_DO, createdAgo = 1.hours)
        assertEquals("task", dispenser.rank(listOf(task, fresh), NOW).first().item.id)
        val stale = item("exercise", kind = ItemKind.SHOULD_DO, createdAgo = 5.days)
        assertEquals("exercise", dispenser.rank(listOf(task, stale), NOW).first().item.id)
    }

    @Test
    fun shouldDoStaysOpenAfterCompletionAndCoolsDown() {
        val should = item("exercise", kind = ItemKind.SHOULD_DO, createdAgo = 3.days)
        val did = should.complete(NOW)
        assertEquals(ItemStatus.OPEN, did.status)
        assertEquals(1, did.doneCount)
        assertNull(dispenser.score(did, NOW + 1.hours))
        assertNotNull(dispenser.score(did, NOW + 17.hours))
        assertEquals(ItemStatus.DONE, should.complete(NOW, final = true).status)
    }

    @Test
    fun reasonsExplainTheScore() {
        val text = dispenser.score(item("x", priority = Priority.TOP, dueIn = 3.hours), NOW)!!.explain()
        assertTrue("우선순위 최우선 +100" in text, text)
        assertTrue("마감까지 3시간" in text, text)
    }
}
