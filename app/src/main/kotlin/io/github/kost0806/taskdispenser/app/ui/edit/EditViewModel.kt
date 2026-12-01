package io.github.kost0806.taskdispenser.app.ui.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.kost0806.taskdispenser.app.TaskDispenserApp
import io.github.kost0806.taskdispenser.app.data.ItemRepository
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

data class EditForm(
    val kind: ItemKind = ItemKind.TASK,
    val title: String = "",
    val note: String = "",
    val priority: Priority = Priority.DEFAULT,
    val dueAt: Instant? = null,
    val scheduledAt: Instant? = null,
    val estimatedMinutes: String = "",
) {
    val canSave: Boolean get() = title.isNotBlank()

    companion object {
        fun from(item: Item) = EditForm(
            kind = item.kind,
            title = item.title,
            note = item.note.orEmpty(),
            priority = item.priority,
            dueAt = item.dueAt,
            scheduledAt = item.scheduledAt,
            estimatedMinutes = item.estimatedMinutes?.toString().orEmpty(),
        )
    }
}

class EditViewModel(
    private val repository: ItemRepository,
    val zone: ZoneId,
    private val id: String?,
    initialKind: ItemKind,
) : ViewModel() {
    var form by mutableStateOf(EditForm(kind = initialKind))
        private set

    /** 수정 중인 원본. null 이면 새 항목. */
    var original by mutableStateOf<Item?>(null)
        private set

    val isNew: Boolean get() = id == null

    init {
        if (id != null) {
            viewModelScope.launch {
                repository.get(id)?.let {
                    original = it
                    form = EditForm.from(it)
                }
            }
        }
    }

    fun update(transform: (EditForm) -> EditForm) {
        form = transform(form)
    }

    fun save(onDone: () -> Unit) {
        val f = form
        if (!f.canSave) return
        val minutes = f.estimatedMinutes.toIntOrNull()?.takeIf { it in 1..1440 }
        viewModelScope.launch {
            val base = original
            if (base == null) {
                repository.add(
                    kind = f.kind,
                    title = f.title,
                    priority = f.priority,
                    dueAt = f.dueAt,
                    scheduledAt = f.scheduledAt,
                    note = f.note,
                    estimatedMinutes = minutes,
                )
            } else {
                repository.save(
                    base.copy(
                        kind = f.kind,
                        title = f.title.trim(),
                        note = f.note.trim().takeIf { it.isNotEmpty() },
                        priority = f.priority,
                        dueAt = f.dueAt,
                        scheduledAt = f.scheduledAt,
                        estimatedMinutes = minutes,
                    ),
                )
            }
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        val target = id ?: return onDone()
        viewModelScope.launch {
            repository.delete(target)
            onDone()
        }
    }

    companion object {
        fun factory(id: String?, initialKind: ItemKind) = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as TaskDispenserApp).container
                EditViewModel(container.repository, container.zone, id, initialKind)
            }
        }
    }
}
