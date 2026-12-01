@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.kost0806.taskdispenser.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.kost0806.taskdispenser.app.ui.theme.Td
import io.github.kost0806.taskdispenser.app.ui.theme.TdRadius
import io.github.kost0806.taskdispenser.core.format.HumanFormat
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import io.github.kost0806.taskdispenser.core.time.SEOUL
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** 라벨이 보이는 입력칸. */
@Composable
fun TdTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    optional: Boolean = false,
    multiline: Boolean = false,
    number: Boolean = false,
    error: String? = null,
) {
    val c = Td.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = Td.type.label)
            if (optional) Text("  선택", style = Td.type.caption, color = c.inkMuted)
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().heightIn(min = if (multiline) 96.dp else 48.dp),
            placeholder = { Text(placeholder, color = c.inkSubtle) },
            singleLine = !multiline,
            isError = error != null,
            textStyle = Td.type.body,
            shape = RoundedCornerShape(TdRadius.md),
            keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = c.ink, unfocusedBorderColor = c.lineStrong, cursorColor = c.ink),
        )
        if (error != null) Text(error, style = Td.type.caption, color = c.danger)
    }
}

/** 종류 선택: 할 일 / 해야하는데 (설명 포함, 큰 터치 영역). */
@Composable
fun KindSwitch(value: ItemKind, onChange: (ItemKind) -> Unit) {
    val c = Td.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("종류", style = Td.type.label)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(TdRadius.md)).background(c.surfaceSunken).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(ItemKind.TASK to "일정·마감이 있는 일", ItemKind.SHOULD_DO to "기한 없는 다짐").forEach { (k, desc) ->
                val on = k == value
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(TdRadius.md - 2.dp))
                        .background(if (on) c.bg else c.surfaceSunken)
                        .semantics { selected = on }
                        .clickable(role = Role.RadioButton) { onChange(k) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(k.label, style = Td.type.label, color = if (on) c.ink else c.inkMuted)
                    Text(desc, style = Td.type.caption, color = c.inkMuted)
                }
            }
        }
    }
}

/** 우선순위 슬라이더 1~5 (클수록 중요) + 눈금 글자 버튼(누르는 영역 48). */
@Composable
fun PrioritySlider(level: Int, onChange: (Int) -> Unit) {
    val c = Td.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("우선순위", style = Td.type.label, modifier = Modifier.weight(1f))
            PriorityMark(level)
            Text("  $level/5", style = Td.type.caption, color = c.inkMuted)
        }
        Slider(
            value = level.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(1, 5)) },
            valueRange = 1f..5f,
            steps = 3,
            colors = SliderDefaults.colors(
                thumbColor = c.prio(level), activeTrackColor = c.prio(level), inactiveTrackColor = c.starOff,
                activeTickColor = c.bg, inactiveTickColor = c.lineStrong,
            ),
            modifier = Modifier.semantics { contentDescription = "우선순위 ${Priority.fromLevelOrDefault(level).label}, 1부터 5까지" },
        )
        Row(Modifier.fillMaxWidth()) {
            Priority.entries.forEach { p ->
                val on = p.level == level
                Column(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(TdRadius.sm))
                        .clickable(role = Role.RadioButton) { onChange(p.level) }.semantics { selected = on },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Capsule(p.level, size = if (on) 20.dp else 16.dp)
                    Text(p.label, style = Td.type.caption.copy(fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Normal), color = if (on) c.prioInk(p.level) else c.inkMuted)
                }
            }
        }
    }
}

/** 빠른 선택 한 칸: 보이는 글자 + 시각. */
data class QuickPick(val label: String, val at: Instant)

/**
 * 날짜·시간 칸: 누르면 날짜 → 시간 고르기. "지우기" 글자 버튼, 빠른 선택 칩. 시각은 서울 시간.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DateTimeField(label: String, value: Instant?, onChange: (Instant?) -> Unit, quickPicks: List<QuickPick> = emptyList()) {
    val c = Td.colors
    var pickDate by remember { mutableStateOf(false) }
    var pickedDateMs by remember { mutableStateOf<Long?>(null) }
    val now = remember { Clock.System.now() }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = Td.type.label)
            Text("  선택", style = Td.type.caption, color = c.inkMuted)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(TdRadius.md))
                    .background(c.surface)
                    .clickable(role = Role.Button) { pickDate = true }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(value?.let { HumanFormat.dateTime(it, now) } ?: "고르기", style = Td.type.body, color = if (value == null) c.inkSubtle else c.ink)
            }
            if (value != null) {
                Spacer(Modifier.width(8.dp))
                TdButton("지우기", { onChange(null) }, variant = Variant.Ghost, size = Size.Sm)
            }
        }
        if (quickPicks.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                quickPicks.forEach { q -> AssistChip(onClick = { onChange(q.at) }, label = { Text(q.label, style = Td.type.caption) }) }
            }
        }
    }
    if (pickDate) {
        val initial = value ?: now
        val state = rememberDatePickerState(initialSelectedDateMillis = initial.toLocalDateTime(SEOUL).date.let { LocalDateTime(it.year, it.monthNumber, it.dayOfMonth, 0, 0).toInstant(TimeZone.UTC).toEpochMilliseconds() })
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TdButton("다음: 시간", {
                    pickedDateMs = state.selectedDateMillis
                    pickDate = false
                }, variant = Variant.Ghost)
            },
            dismissButton = { TdButton("취소", { pickDate = false }, variant = Variant.Ghost) },
        ) { DatePicker(state = state) }
    }
    val dateMs = pickedDateMs
    if (dateMs != null) {
        val initial = (value ?: now).toLocalDateTime(SEOUL)
        val time = rememberTimePickerState(initialHour = if (value == null) 18 else initial.hour, initialMinute = if (value == null) 0 else initial.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickedDateMs = null },
            title = { Text("시간", style = Td.type.heading) },
            text = { TimePicker(state = time) },
            confirmButton = {
                TdButton("확인", {
                    val d = Instant.fromEpochMilliseconds(dateMs).toLocalDateTime(TimeZone.UTC).date
                    onChange(LocalDateTime(d.year, d.monthNumber, d.dayOfMonth, time.hour, time.minute).toInstant(SEOUL))
                    pickedDateMs = null
                }, variant = Variant.Ghost)
            },
            dismissButton = { TdButton("취소", { pickedDateMs = null }, variant = Variant.Ghost) },
        )
    }
}
