package io.github.kost0806.taskdispenser.core

import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import kotlinx.datetime.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/** 기준 시각: 2026-12-01(화) 서울 12:00. */
val NOW: Instant = Instant.parse("2026-12-01T03:00:00Z")

fun item(
    id: String,
    kind: ItemKind = ItemKind.TASK,
    priority: Priority = Priority.NORMAL,
    dueIn: Duration? = null,
    scheduledIn: Duration? = null,
    createdAgo: Duration = 1.hours,
    lastDoneAgo: Duration? = null,
) = Item(
    id = id,
    kind = kind,
    title = id,
    priority = priority,
    dueAt = dueIn?.let { NOW + it },
    scheduledAt = scheduledIn?.let { NOW + it },
    lastDoneAt = lastDoneAgo?.let { NOW - it },
    createdAt = NOW - createdAgo,
    updatedAt = NOW - createdAgo,
)
