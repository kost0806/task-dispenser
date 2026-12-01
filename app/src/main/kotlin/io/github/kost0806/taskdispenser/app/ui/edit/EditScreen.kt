@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.kost0806.taskdispenser.app.ui.edit

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.kost0806.taskdispenser.app.ui.Fmt
import io.github.kost0806.taskdispenser.app.ui.NoInsets
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@Composable
fun EditScreen(
    id: String?,
    initialKind: ItemKind,
    onClose: () -> Unit,
    vm: EditViewModel = viewModel(key = "edit-$id", factory = EditViewModel.factory(id, initialKind)),
) {
    val form = vm.form
    val context = LocalContext.current
    val isShouldDo = form.kind == ItemKind.SHOULD_DO

    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = {
            TopAppBar(
                title = { Text(if (vm.isNew) "새로 적기" else "수정") },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로") }
                },
                actions = {
                    if (!vm.isNew) {
                        IconButton(onClick = { vm.delete(onClose) }) { Icon(Icons.Filled.Delete, contentDescription = "삭제") }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 종류
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isShouldDo,
                    onClick = { vm.update { it.copy(kind = ItemKind.TASK) } },
                    label = { Text("할 일") },
                )
                FilterChip(
                    selected = isShouldDo,
                    onClick = { vm.update { it.copy(kind = ItemKind.SHOULD_DO) } },
                    label = { Text("해야하는데") },
                )
            }

            OutlinedTextField(
                value = form.title,
                onValueChange = { v -> vm.update { it.copy(title = v) } },
                label = { Text(if (isShouldDo) "뭘 해야 하는데?" else "할 일") },
                placeholder = { Text(if (isShouldDo) "예: 운동해야 하는데" else "예: 분기 보고서 제출") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            // 우선순위
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("우선순위", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Priority.entries.forEach { p ->
                        FilterChip(
                            selected = form.priority == p,
                            onClick = { vm.update { it.copy(priority = p) } },
                            label = { Text(Fmt.priority(p)) },
                        )
                    }
                }
            }

            if (isShouldDo) {
                Text(
                    "기한 없이 남겨둬요. 오래 안 할수록 '지금 할 일'에 점점 자주 나와요. 했다고 체크하면 기록만 남고 목록에 계속 있어요.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                vm.original?.takeIf { it.doneCount > 0 }?.let {
                    Text("지금까지 ${it.doneCount}번 했어요", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedButton(onClick = { vm.update { it.copy(kind = ItemKind.TASK) } }) {
                    Text("날 잡아서 '할 일'로 만들기")
                }
            } else {
                DateTimeField(
                    label = "일정 (이 시각에 시작)",
                    value = form.scheduledAt,
                    zone = vm.zone,
                    onPick = { pickDateTime(context, form.scheduledAt, vm.zone) { t -> vm.update { it.copy(scheduledAt = t) } } },
                    onClear = { vm.update { it.copy(scheduledAt = null) } },
                )
                DateTimeField(
                    label = "마감",
                    value = form.dueAt,
                    zone = vm.zone,
                    onPick = { pickDateTime(context, form.dueAt, vm.zone) { t -> vm.update { it.copy(dueAt = t) } } },
                    onClear = { vm.update { it.copy(dueAt = null) } },
                )
                OutlinedTextField(
                    value = form.estimatedMinutes,
                    onValueChange = { v -> vm.update { it.copy(estimatedMinutes = v.filter(Char::isDigit).take(4)) } },
                    label = { Text("예상 소요 시간(분)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = form.note,
                onValueChange = { v -> vm.update { it.copy(note = v) } },
                label = { Text("메모") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(onClick = { vm.save(onClose) }, enabled = form.canSave, modifier = Modifier.fillMaxWidth()) {
                Text("저장")
            }
        }
    }
}

@Composable
private fun DateTimeField(label: String, value: Instant?, zone: ZoneId, onPick: () -> Unit, onClear: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                value?.let { Fmt.dateTime(it, zone) } ?: "없음",
                style = MaterialTheme.typography.bodyLarge,
                color = if (value == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
        }
        TextButton(onClick = onPick) { Text(if (value == null) "설정" else "변경") }
        if (value != null) {
            IconButton(onClick = onClear) { Icon(Icons.Filled.Clear, contentDescription = "$label 지우기") }
        }
    }
}

/** 플랫폼 날짜 → 시간 다이얼로그를 연달아 띄운다. */
private fun pickDateTime(context: Context, initial: Instant?, zone: ZoneId, onPicked: (Instant) -> Unit) {
    val base = (initial ?: Instant.now()).atZone(zone)
    DatePickerDialog(
        context,
        { _, year, month, day ->
            TimePickerDialog(
                context,
                { _, hour, minute -> onPicked(LocalDateTime.of(year, month + 1, day, hour, minute).atZone(zone).toInstant()) },
                base.hour,
                base.minute,
                true,
            ).show()
        },
        base.year,
        base.monthValue - 1,
        base.dayOfMonth,
    ).show()
}
