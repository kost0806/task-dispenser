package io.github.kost0806.taskdispenser.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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

/**
 * 앱 · 캡슐 넣기 / 고치기. 주 버튼 "기계에 넣기"(고칠 때는 "저장")는 화면 아래에 크게.
 * 저장하면 "확인 필요"는 사라진다.
 */
@Composable
fun AddScreen(editing: Item?, onSave: (ItemInput) -> Unit, onDelete: (() -> Unit)?, onClose: () -> Unit) {
    var kind by rememberSaveable { mutableStateOf(editing?.kind ?: ItemKind.TASK) }
    var title by rememberSaveable { mutableStateOf(editing?.title ?: "") }
    var level by rememberSaveable { mutableIntStateOf(editing?.priority?.level ?: 3) }
    var scheduled by remember { mutableStateOf(editing?.scheduledAt) }
    var due by remember { mutableStateOf(editing?.dueAt) }
    var minutes by rememberSaveable { mutableStateOf(editing?.estimatedMinutes?.toString() ?: "") }
    var note by rememberSaveable { mutableStateOf(editing?.note ?: "") }
    val now = remember { Clock.System.now() }

    Column(Modifier.fillMaxSize().background(Td.colors.bg).imePadding()) {
        AppBar(if (editing == null) "캡슐 넣기" else "캡슐 고치기", action = { TdButton("닫기", onClose, variant = Variant.Ghost) })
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
