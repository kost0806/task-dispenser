package io.github.kost0806.taskdispenser.app.ui.screens

import androidx.compose.runtime.saveable.SaverScope
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AddDraftTest {
    private val t0 = Instant.parse("2026-12-03T05:00:00Z")
    private val due = Instant.parse("2026-12-04T09:00:00Z")

    private val saved = Item(
        id = "a",
        kind = ItemKind.TASK,
        title = "보고서 쓰기",
        note = "링크",
        priority = Priority.HIGH,
        dueAt = due,
        estimatedMinutes = 30,
        createdAt = t0,
        updatedAt = t0,
    )

    @Test
    fun `a new capsule left untouched has nothing to lose`() {
        val start = AddDraft.from(null)

        assertFalse(start.differsFrom(start))
    }

    @Test
    fun `typing a title into a new capsule counts as a change`() {
        val start = AddDraft.from(null)

        assertTrue(start.copy(title = "우유 사기").differsFrom(start))
    }

    @Test
    fun `only spaces in a new capsule are not worth asking about`() {
        val start = AddDraft.from(null)

        assertFalse(start.copy(title = "   ", note = " ").differsFrom(start))
    }

    @Test
    fun `opening a saved capsule without edits has nothing to lose`() {
        val start = AddDraft.from(saved)

        assertFalse(AddDraft.from(saved).differsFrom(start))
    }

    @Test
    fun `changing priority or clearing the deadline of a saved capsule counts as a change`() {
        val start = AddDraft.from(saved)

        assertTrue(start.copy(level = 5).differsFrom(start))
        assertTrue(start.copy(due = null).differsFrom(start))
    }

    @Test
    fun `task-only fields hidden by switching to should-do still count through the kind change`() {
        val start = AddDraft.from(saved)
        val switched = start.copy(kind = ItemKind.SHOULD_DO)

        assertTrue(switched.differsFrom(start))
    }

    @Test
    fun `task-only fields typed while should-do is chosen are not saved, so they are not a change`() {
        val start = AddDraft.from(null).copy(kind = ItemKind.SHOULD_DO)

        assertFalse(start.copy(minutes = "30", due = due).differsFrom(start))
    }

    @Test
    fun `minutes are compared as the number that gets saved`() {
        val start = AddDraft.from(saved)

        assertFalse(start.copy(minutes = "030").differsFrom(start))
        assertTrue(start.copy(minutes = "45").differsFrom(start))
    }

    @Test
    fun `a draft survives being saved and restored, including empty dates`() {
        val scope = SaverScope { true }
        val drafts = listOf(AddDraft.from(saved), AddDraft.from(null), AddDraft.from(saved).copy(due = null, kind = ItemKind.SHOULD_DO))

        drafts.forEach { draft ->
            val stored = with(AddDraft.Saver) { scope.save(draft) }
            assertEquals(draft, AddDraft.Saver.restore(requireNotNull(stored)))
        }
    }
}
