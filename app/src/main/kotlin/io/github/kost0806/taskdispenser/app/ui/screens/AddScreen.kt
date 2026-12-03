package io.github.kost0806.taskdispenser.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import io.github.kost0806.taskdispenser.app.ui.components.AppBar
import io.github.kost0806.taskdispenser.app.ui.components.DateTimeField
import io.github.kost0806.taskdispenser.app.ui.components.Hairline
import io.github.kost0806.taskdispenser.app.ui.components.KindSwitch
import io.github.kost0806.taskdispenser.app.ui.components.PrioritySlider
import io.github.kost0806.taskdispenser.app.ui.components.QuickPick
import io.github.kost0806.taskdispenser.app.ui.components.Size
import io.github.kost0806.taskdispenser.app.ui.components.TdButton
import io.github.kost0806.taskdispenser.app.ui.components.TdTextField
import io.github.kost0806.taskdispenser.app.ui.components.Variant
import io.github.kost0806.taskdispenser.app.ui.theme.Td
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemInput
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.time.SEOUL
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** 넣기 화면의 빠른 선택: 오늘 저녁 7시, 내일 오전 9시, 이번 주 금요일 18시 … */
private fun quickPicks(now: Instant, forDue: Boolean): List<QuickPick> {
    val today = now.toLocalDateTime(SEOUL).date
    fun at(days: Int, h: Int) = today.plus(days, DateTimeUnit.DAY).atTime(LocalTime(h, 0)).toInstant(SEOUL)
    val friday = (0..6).first { today.plus(it, DateTimeUnit.DAY).dayOfWeek == DayOfWeek.FRIDAY }
    return if (forDue) {
        listOf(QuickPick("오늘 18:00", at(0, 18)), QuickPick("내일 18:00", at(1, 18)), QuickPick("금요일 18:00", at(friday, 18)))
    } else {
        listOf(QuickPick("오늘 저녁 7시", at(0, 19)), QuickPick("내일 오전 9시", at(1, 9)), QuickPick("토요일 10시", at((friday + 1) % 7, 10)))
    }.filter { it.at > now }
}

/** 회전·프로세스 재시작 때도 고른 일정·마감이 남게. 빈 문자열 = 고르지 않음. */
private val InstantSaver = Saver<Instant?, String>(
    save = { it?.toString().orEmpty() },
    restore = { saved -> saved.takeIf { it.isNotEmpty() }?.let(Instant::parse) },
)

/**
 * 앱 · 캡슐 넣기 / 고치기. 주 버튼 "기계에 넣기"(고칠 때는 "저장")는 화면 아래에 크게.
 * 저장하면 "확인 필요"는 사라진다.
 * 뒤로가기: 키보드가 떠 있으면 키보드만 닫는다. 적은 내용이 있으면 버릴지 묻고, 없으면 바로 닫는다("닫기"도 같다).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddScreen(editing: Item?, onSave: (ItemInput) -> Unit, onDelete: (() -> Unit)?, onClose: () -> Unit) {
    val start = rememberSaveable(saver = AddDraft.Saver) { AddDraft.from(editing) }
    var kind by rememberSaveable { mutableStateOf(start.kind) }
    var title by rememberSaveable { mutableStateOf(start.title) }
    var level by rememberSaveable { mutableIntStateOf(start.level) }
    var scheduled by rememberSaveable(stateSaver = InstantSaver) { mutableStateOf(start.scheduled) }
    var due by rememberSaveable(stateSaver = InstantSaver) { mutableStateOf(start.due) }
    var minutes by rememberSaveable { mutableStateOf(start.minutes) }
    var note by rememberSaveable { mutableStateOf(start.note) }
    val now = remember { Clock.System.now() }

    var askDiscard by rememberSaveable { mutableStateOf(false) }
    val draft = AddDraft(kind, title, level, scheduled, due, minutes, note)
    val requestClose = { if (draft.differsFrom(start)) askDiscard = true else onClose() }
    val imeVisible = WindowInsets.isImeVisible
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    BackHandler {
        if (imeVisible) {
            focus.clearFocus()
            keyboard?.hide()
        } else {
            requestClose()
        }
    }
    if (askDiscard) {
        DiscardDialog(isNew = editing == null, onDiscard = { askDiscard = false; onClose() }, onKeep = { askDiscard = false })
    }

    Column(Modifier.fillMaxSize().background(Td.colors.bg).imePadding()) {
        AppBar(if (editing == null) "캡슐 넣기" else "캡슐 고치기", action = { TdButton("닫기", requestClose, variant = Variant.Ghost) })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            KindSwitch(kind) { kind = it }
            TdTextField("제목", title, { title = it }, placeholder = "예: 분기 보고서 제출 / 운동해야 하는데")
            PrioritySlider(level) { level = it }
            if (kind == ItemKind.TASK) {
                DateTimeField("일정 (이 시각에 시작)", scheduled, { scheduled = it }, quickPicks(now, forDue = false))
                DateTimeField("마감", due, { due = it }, quickPicks(now, forDue = true))
                TdTextField("예상 소요 시간(분)", minutes, { minutes = it.filter(Char::isDigit).take(4) }, optional = true, number = true)
            }
            TdTextField("메모", note, { note = it }, optional = true, multiline = true, placeholder = "필요한 자료, 링크 등")
            if (onDelete != null) TdButton("이 캡슐 지우기", onDelete, variant = Variant.Danger)
        }
        Hairline()
        Box(Modifier.fillMaxWidth().padding(16.dp)) {
            TdButton(
                if (editing == null) "기계에 넣기" else "저장",
                {
                    onSave(
                        ItemInput(
                            kind = kind,
                            title = title,
                            priority = level,
                            scheduledAt = if (kind == ItemKind.TASK) scheduled else null,
                            dueAt = if (kind == ItemKind.TASK) due else null,
                            estimatedMinutes = if (kind == ItemKind.TASK) minutes.toIntOrNull() else null,
                            note = note,
                        ),
                    )
                },
                Modifier.fillMaxWidth(),
                size = Size.Lg,
            )
        }
    }
}

/** 적던 내용을 버릴지 묻는다. 채운 주 버튼은 두지 않고(DESIGN.md 원칙 2), 버리기는 위험 버튼으로 구분한다. */
@Composable
private fun DiscardDialog(isNew: Boolean, onDiscard: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(if (isNew) "넣던 캡슐을 버릴까요?" else "고친 내용을 버릴까요?", style = Td.type.heading) },
        text = { Text("지금 닫으면 적은 내용이 사라져요.", style = Td.type.body, color = Td.colors.inkMuted) },
        confirmButton = { TdButton("버리기", onDiscard, variant = Variant.Danger) },
        dismissButton = { TdButton("계속 쓰기", onKeep, variant = Variant.Ghost) },
    )
}
