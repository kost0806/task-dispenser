@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.kost0806.taskdispenser.app.ui.next

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.kost0806.taskdispenser.app.ui.Fmt
import io.github.kost0806.taskdispenser.app.ui.NoInsets
import io.github.kost0806.taskdispenser.core.dispense.ScoredItem
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import java.time.Instant
import java.time.ZoneId

/**
 * 메인 화면 = 배출기. 목록 대신 "지금 할 일" 하나만 크게 보여준다.
 */
@Composable
fun NextScreen(
    onAdd: (ItemKind) -> Unit,
    onOpen: (String) -> Unit,
    onOpenList: () -> Unit,
    vm: NextViewModel = viewModel(factory = NextViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = { TopAppBar(title = { Text("지금 할 일") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { onAdd(ItemKind.TASK) }) { Icon(Icons.Filled.Add, contentDescription = "추가") }
        },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.reviewCount > 0) {
                AssistChip(
                    onClick = onOpenList,
                    label = { Text("🤖 봇/공유로 들어온 항목 ${state.reviewCount}개 확인하기") },
                )
            }

            val current = state.current
            if (current == null) {
                EmptyCard(skippedCount = state.skippedCount, onResetSkips = vm::resetSkips, onAddShouldDo = { onAdd(ItemKind.SHOULD_DO) })
            } else {
                DispensedCard(
                    scored = current,
                    zone = vm.zone,
                    now = state.now,
                    onComplete = { vm.complete(current.item) },
                    onSnooze = { vm.snooze(current.item, it) },
                    onSkip = { vm.skip(current.item) },
                    onDrop = { vm.drop(current.item) },
                    onOpen = { onOpen(current.item.id) },
                )
            }

            if (state.queue.isNotEmpty()) {
                SectionTitle("그 다음")
                state.queue.forEach { s -> QueueRow(s.item, "${s.scoreInt}점", vm.zone, state.now) { onOpen(s.item.id) } }
            }
            if (state.upcoming.isNotEmpty()) {
                SectionTitle("다가오는 일정")
                state.upcoming.forEach { item ->
                    QueueRow(item, item.scheduledAt?.let { Fmt.dateTime(it, vm.zone, state.now) }.orEmpty(), vm.zone, state.now) { onOpen(item.id) }
                }
            }
            Spacer(Modifier.height(72.dp)) // FAB 공간
        }
    }
}

@Composable
private fun DispensedCard(
    scored: ScoredItem,
    zone: ZoneId,
    now: Instant,
    onComplete: () -> Unit,
    onSnooze: (SnoozeOption) -> Unit,
    onSkip: () -> Unit,
    onDrop: () -> Unit,
    onOpen: () -> Unit,
) {
    val item = scored.item
    val isShouldDo = item.kind == ItemKind.SHOULD_DO
    var snoozeMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "${Fmt.kind(item.kind)} · ${Fmt.priority(item.priority)}",
                style = MaterialTheme.typography.labelLarge,
                color = Fmt.priorityColor(item.priority),
            )
            Text(item.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            val meta = Fmt.meta(item, zone, now)
            if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.bodyMedium)
            item.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis) }
            Text(
                "왜 지금? ${scored.explain()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onComplete) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Text(if (isShouldDo) " 했다!" else " 완료")
                }
                Box {
                    OutlinedButton(onClick = { snoozeMenu = true }) { Text("미루기") }
                    DropdownMenu(expanded = snoozeMenu, onDismissRequest = { snoozeMenu = false }) {
                        SnoozeOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    snoozeMenu = false
                                    onSnooze(option)
                                },
                            )
                        }
                    }
                }
                TextButton(onClick = onSkip) { Text("다음 거") }
            }
            if (isShouldDo) {
                TextButton(onClick = onDrop) { Text("이제 안 해도 돼 (그만두기)") }
            }
        }
    }
}

@Composable
private fun EmptyCard(skippedCount: Int, onResetSkips: () -> Unit, onAddShouldDo: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("지금 할 일이 없어요 🎉", style = MaterialTheme.typography.headlineSmall)
            if (skippedCount > 0) {
                TextButton(onClick = onResetSkips) { Text("넘긴 것 ${skippedCount}개 다시 보기") }
            }
            TextButton(onClick = onAddShouldDo) { Text("'해야하는데' 하나 적어두기") }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Column {
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QueueRow(item: Item, trailing: String, zone: ZoneId, now: Instant, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val meta = Fmt.meta(item, zone, now)
            if (meta.isNotEmpty()) {
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        Text(trailing, style = MaterialTheme.typography.labelMedium, color = Fmt.priorityColor(item.priority))
    }
}
