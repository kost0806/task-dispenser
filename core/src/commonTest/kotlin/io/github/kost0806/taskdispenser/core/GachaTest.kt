package io.github.kost0806.taskdispenser.core

import io.github.kost0806.taskdispenser.core.dispense.CurrentDraw
import io.github.kost0806.taskdispenser.core.dispense.Dispenser
import io.github.kost0806.taskdispenser.core.dispense.Gacha
import io.github.kost0806.taskdispenser.core.dispense.StaleReason
import io.github.kost0806.taskdispenser.core.model.Priority
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class GachaTest {
    private val dispenser = Dispenser()
    private val gacha = Gacha(dispenser)

    // 점수: a 100, b 95(최우선 +100 아님: 높음 75 + 마감 약 20), c 75, d 50
    private val items = listOf(
        item("a", priority = Priority.TOP),
        item("b", priority = Priority.TOP, createdAgo = 2.hours),
        item("c", priority = Priority.HIGH),
        item("d", priority = Priority.NORMAL),
    )

    @Test
    fun poolKeepsOnlyCloseScores() {
        val pool = gacha.pool(dispenser.rank(items, NOW))
        assertEquals(setOf("a", "b"), pool.map { it.item.id }.toSet()) // 100, 100 → 폭 15 안. 75 는 밖
    }

    @Test
    fun oddsSumTo100() {
        val pool = gacha.pool(dispenser.rank(items, NOW))
        assertEquals(100, gacha.odds(pool).sum())
        val three = gacha.odds(dispenser.rank(listOf(item("x", dueIn = (-1).hours), item("y", dueIn = (-2).hours), item("z", dueIn = (-3).hours)), NOW))
        assertEquals(100, three.sum())
    }

    @Test
    fun pickIsProportionalToScore() {
        val pool = gacha.pool(dispenser.rank(items, NOW))
        assertEquals(pool.first().item.id, gacha.pick(pool, 0.0).item.id)
        assertEquals(pool.last().item.id, gacha.pick(pool, 0.999).item.id)
    }

    @Test
    fun singleCandidateIsFixed() {
        val o = gacha.draw(listOf(item("only", priority = Priority.TOP), item("low", priority = Priority.SOMEDAY)), NOW, 0.5)!!
        assertTrue(o.fixed)
        assertEquals("only", o.picked.item.id)
    }

    @Test
    fun nothingToDrawGivesNull() {
        assertNull(gacha.draw(emptyList(), NOW, 0.5))
    }

    @Test
    fun rerollExcludesDrawnAndIsLimitedPerDay() {
        val three = listOf(item("x", dueIn = (-1).hours), item("y", dueIn = (-2).hours), item("z", dueIn = (-3).hours))
        val first = gacha.draw(three, NOW, 0.0)!!
        assertEquals(2, first.rerollsLeft)
        val second = gacha.reroll(three, first.state, NOW, 0.0)!!
        assertNotEquals(first.picked.item.id, second.picked.item.id)
        assertEquals(1, second.rerollsLeft)
        val third = gacha.reroll(three, second.state, NOW, 0.0)!!
        assertEquals(0, third.rerollsLeft)
        assertEquals(3, setOf(first.picked.item.id, second.picked.item.id, third.picked.item.id).size)
        assertNull(gacha.reroll(three, third.state, NOW, 0.0)) // 오늘은 다 썼다

        // 같은 날 새로 뽑아도 횟수는 이어지고, 다음 날이면 다시 2번
        val again = gacha.draw(three, NOW + 1.hours, 0.0, previous = third.state)!!
        assertEquals(0, again.rerollsLeft)
        val tomorrow = gacha.draw(three, NOW + 1.days, 0.0, previous = third.state)!!
        assertEquals(2, tomorrow.rerollsLeft)
    }

    @Test
    fun excludedShowZeroOddsAfterReroll() {
        val three = listOf(item("x", dueIn = (-1).hours), item("y", dueIn = (-2).hours), item("z", dueIn = (-3).hours))
        val first = gacha.draw(three, NOW, 0.0)!!
        val second = gacha.reroll(three, first.state, NOW, 0.0)!!
        assertEquals(0, second.pool.first { it.id == first.picked.item.id }.odds)
        assertEquals(100, second.pool.sumOf { it.odds })
    }

    @Test
    fun currentDetectsFinishedAndPushedOut() {
        val base = listOf(item("a", priority = Priority.NORMAL), item("b", priority = Priority.NORMAL))
        val o = gacha.draw(base, NOW, 0.0)!!
        assertIs<CurrentDraw.Valid>(gacha.current(base, o.state, NOW))

        val finished = base.map { if (it.id == o.picked.item.id) it.complete(NOW) else it }
        assertEquals(CurrentDraw.Stale(StaleReason.FINISHED), gacha.current(finished, o.state, NOW))

        val urgent = base + item("meeting", scheduledIn = 1.minutes)
        assertEquals(CurrentDraw.Stale(StaleReason.PUSHED_OUT), gacha.current(urgent, o.state, NOW))
        assertEquals(CurrentDraw.None, gacha.current(base, null, NOW))
    }
}
