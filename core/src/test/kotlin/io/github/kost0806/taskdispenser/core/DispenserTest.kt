package io.github.kost0806.taskdispenser.core

import io.github.kost0806.taskdispenser.core.dispense.Dispenser
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import io.github.kost0806.taskdispenser.core.model.Priority
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DispenserTest {
    private val now: Instant = Instant.parse("2026-12-01T03:00:00Z") // 서울 12:00
    private val dispenser = Dispenser()

    private fun item(
        id: String,
        kind: ItemKind = ItemKind.TASK,
        priority: Priority = Priority.NORMAL,
        dueIn: Duration? = null,
        scheduledIn: Duration? = null,
        createdAgo: Duration = Duration.ofHours(1),
        lastDoneAgo: Duration? = null,
    ) = Item(
        id = id,
        kind = kind,
        title = id,
        priority = priority,
        dueAt = dueIn?.let { now.plus(it) },
        scheduledAt = scheduledIn?.let { now.plus(it) },
        lastDoneAt = lastDoneAgo?.let { now.minus(it) },
        createdAt = now.minus(createdAgo),
        updatedAt = now.minus(createdAgo),
    )

    @Test
    fun `higher priority wins when there are no dates`() {
        val ranked = dispenser.rank(listOf(item("low", priority = Priority.LOW), item("high", priority = Priority.TOP)), now)
        assertEquals(listOf("high", "low"), ranked.map { it.item.id })
    }

    @Test
    fun `imminent deadline beats higher priority far deadline`() {
        val ranked = dispenser.rank(
            listOf(
                item("p1-next-week", priority = Priority.TOP, dueIn = Duration.ofDays(7)),
                item("p3-in-2h", priority = Priority.NORMAL, dueIn = Duration.ofHours(2)),
            ),
            now,
        )
        assertEquals("p3-in-2h", ranked.first().item.id)
    }

    @Test
    fun `overdue task comes before everything except current schedule`() {
        val ranked = dispenser.rank(
            listOf(
                item("p1", priority = Priority.TOP),
                item("overdue", priority = Priority.LOW, dueIn = Duration.ofHours(-3)),
                item("meeting-now", priority = Priority.LOW, scheduledIn = Duration.ofMinutes(5)),
            ),
            now,
        )
        assertEquals(listOf("meeting-now", "overdue", "p1"), ranked.map { it.item.id })
    }

    @Test
    fun `future schedule is not dispensed yet but shows in upcoming`() {
        val later = item("later", scheduledIn = Duration.ofHours(3))
        assertNull(dispenser.score(later, now))
        assertEquals(listOf("later"), dispenser.upcoming(listOf(later), now).map { it.id })
    }

    @Test
    fun `snoozed and finished items are skipped`() {
        val snoozed = item("snoozed").snooze(Duration.ofMinutes(30), now)
        val done = item("done").complete(now)
        val dropped = item("dropped").drop(now)
        val deleted = item("deleted").markDeleted(now)
        assertTrue(dispenser.rank(listOf(snoozed, done, dropped, deleted), now).isEmpty())
        assertEquals("snoozed", dispenser.next(listOf(snoozed), now.plus(Duration.ofMinutes(31)))?.item?.id)
    }

    @Test
    fun `should-do yields to same-priority task but rises as it gets stale`() {
        val task = item("task", priority = Priority.NORMAL)
        val freshShould = item("exercise", kind = ItemKind.SHOULD_DO, priority = Priority.NORMAL, createdAgo = Duration.ofHours(1))
        assertEquals("task", dispenser.next(listOf(task, freshShould), now)?.item?.id)

        val staleShould = item("exercise", kind = ItemKind.SHOULD_DO, priority = Priority.NORMAL, createdAgo = Duration.ofDays(5))
        assertEquals("exercise", dispenser.next(listOf(task, staleShould), now)?.item?.id)
    }

    @Test
    fun `should-do stays open after completion and cools down`() {
        val should = item("exercise", kind = ItemKind.SHOULD_DO, createdAgo = Duration.ofDays(3))
        val did = should.complete(now)
        assertEquals(ItemStatus.OPEN, did.status)
        assertEquals(1, did.doneCount)
        assertNull(dispenser.score(did, now.plus(Duration.ofHours(1))))
        assertTrue(dispenser.score(did, now.plus(Duration.ofHours(17))) != null)

        val finished = should.complete(now, final = true)
        assertEquals(ItemStatus.DONE, finished.status)
    }

    @Test
    fun `skip ids exclude items for the current session`() {
        val items = listOf(item("a", priority = Priority.TOP), item("b", priority = Priority.HIGH))
        assertEquals("b", dispenser.next(items, now, skipIds = setOf("a"))?.item?.id)
    }

    @Test
    fun `reasons explain the score`() {
        val scored = dispenser.score(item("x", priority = Priority.TOP, dueIn = Duration.ofHours(3)), now)!!
        val text = scored.explain()
        assertTrue("우선순위 최우선 (+100)" in text, text)
        assertTrue("마감까지 3시간" in text, text)
    }
}
