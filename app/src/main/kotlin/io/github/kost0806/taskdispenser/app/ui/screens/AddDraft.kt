package io.github.kost0806.taskdispenser.app.ui.screens

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import kotlinx.datetime.Instant

/**
 * 넣기·고치기 화면에 적고 있는 값. 처음 값과 다르면 닫을 때 버릴지 묻는다.
 * 저장하는 값(AddScreen 의 ItemInput)과 같은 기준으로 비교한다: 앞뒤 공백은 보지 않고, 소요 시간은 숫자로 보고,
 * 해야하는데를 골랐을 때 저장되지 않는 할 일 전용 칸(일정·마감·소요 시간)도 보지 않는다.
 */
data class AddDraft(
    val kind: ItemKind,
    val title: String,
    val level: Int,
    val scheduled: Instant?,
    val due: Instant?,
    val minutes: String,
    val note: String,
) {
    fun differsFrom(start: AddDraft): Boolean = comparable() != start.comparable()

    private fun comparable(): AddDraft {
        val isTask = kind == ItemKind.TASK
        return copy(
            title = title.trim(),
            note = note.trim(),
            scheduled = scheduled.takeIf { isTask },
            due = due.takeIf { isTask },
            minutes = if (isTask) minutes.trim().toIntOrNull()?.toString().orEmpty() else "",
        )
    }

    companion object {
        /** 회전·프로세스 재시작 뒤에도 같은 값으로 돌아오게(비교 기준이 바뀌지 않게). 빈 문자열 = 날짜 없음. */
        val Saver: Saver<AddDraft, Any> = listSaver(
            save = { listOf(it.kind.key, it.title, it.level, it.scheduled?.toString().orEmpty(), it.due?.toString().orEmpty(), it.minutes, it.note) },
            restore = {
                AddDraft(
                    kind = ItemKind.fromKey(it[0] as String),
                    title = it[1] as String,
                    level = it[2] as Int,
                    scheduled = (it[3] as String).toInstantOrNull(),
                    due = (it[4] as String).toInstantOrNull(),
                    minutes = it[5] as String,
                    note = it[6] as String,
                )
            },
        )

        private fun String.toInstantOrNull(): Instant? = takeIf { it.isNotEmpty() }?.let(Instant::parse)

        fun from(item: Item?): AddDraft = AddDraft(
            kind = item?.kind ?: ItemKind.TASK,
            title = item?.title.orEmpty(),
            level = (item?.priority ?: Priority.DEFAULT).level,
            scheduled = item?.scheduledAt,
            due = item?.dueAt,
            minutes = item?.estimatedMinutes?.toString().orEmpty(),
            note = item?.note.orEmpty(),
        )
    }
}
