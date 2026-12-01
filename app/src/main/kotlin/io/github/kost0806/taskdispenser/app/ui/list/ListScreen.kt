@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.kost0806.taskdispenser.app.ui.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.kost0806.taskdispenser.app.TaskDispenserApp
import io.github.kost0806.taskdispenser.app.data.ItemRepository
import io.github.kost0806.taskdispenser.app.ui.Fmt
import io.github.kost0806.taskdispenser.app.ui.NoInsets
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

enum class ListTab(val label: String) { TASKS("할 일"), SHOULD_DO("해야하는데"), FINISHED("끝난 것") }

data class ListUiState(val tab: ListTab = ListTab.TASKS, val items: List<Item> = emptyList())

class ListViewModel(private val repository: ItemRepository, val zone: ZoneId) : ViewModel() {
    private val tab = MutableStateFlow(ListTab.TASKS)

    val state: StateFlow<ListUiState> = combine(repository.items, tab) { items, tab ->
        val filtered = when (tab) {
            ListTab.TASKS -> items
                .filter { it.kind == ItemKind.TASK && it.status == ItemStatus.OPEN }
                // 확인 필요 → 일정/마감 빠른 순 → 우선순위
                .sortedWith(
                    compareByDescending<Item> { it.needsReview }
                        .thenBy(nullsLast<Instant>()) { it.scheduledAt ?: it.dueAt }
                        .thenByDescending { it.priority.level }, // 클수록 중요
                )
            ListTab.SHOULD_DO -> items
                .filter { it.kind == ItemKind.SHOULD_DO && it.status == ItemStatus.OPEN }
                // 오래 안 한 것부터
                .sortedWith(compareByDescending<Item> { it.needsReview }.thenBy { it.lastDoneAt ?: it.createdAt })
            ListTab.FINISHED -> items
                .filter { it.status != ItemStatus.OPEN }
                .sortedByDescending { it.completedAt ?: it.updatedAt }
        }
        ListUiState(tab, filtered)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListUiState())

    fun selectTab(t: ListTab) {
        tab.value = t
    }

    fun complete(item: Item) {
        viewModelScope.launch { repository.complete(item.id) }
    }

    fun reopen(item: Item) {
        viewModelScope.launch { repository.reopen(item.id) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as TaskDispenserApp).container
                ListViewModel(container.repository, container.zone)
            }
        }
    }
}

@Composable
fun ListScreen(
    onAdd: (ItemKind) -> Unit,
    onOpen: (String) -> Unit,
    vm: ListViewModel = viewModel(factory = ListViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val now = Instant.now()

    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = { TopAppBar(title = { Text("목록") }) },
        floatingActionButton = {
            if (state.tab != ListTab.FINISHED) {
                FloatingActionButton(onClick = { onAdd(if (state.tab == ListTab.SHOULD_DO) ItemKind.SHOULD_DO else ItemKind.TASK) }) {
                    Icon(Icons.Filled.Add, contentDescription = "추가")
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = state.tab.ordinal) {
                ListTab.entries.forEach { t ->
                    Tab(selected = state.tab == t, onClick = { vm.selectTab(t) }, text = { Text(t.label) })
                }
            }
            if (state.items.isEmpty()) {
                Text(
                    text = when (state.tab) {
                        ListTab.TASKS -> "할 일이 없어요"
                        ListTab.SHOULD_DO -> "'아 ○○해야 하는데' 싶은 걸 적어두면, 오래 안 할수록 점점 앞으로 나와요"
                        ListTab.FINISHED -> "아직 끝낸 게 없어요"
                    },
                    modifier = Modifier.padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                items(state.items, key = { it.id }) { item ->
                    ItemRow(
                        item = item,
                        zone = vm.zone,
                        now = now,
                        onClick = { onOpen(item.id) },
                        onCheck = { if (item.status == ItemStatus.OPEN) vm.complete(item) else vm.reopen(item) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun ItemRow(item: Item, zone: ZoneId, now: Instant, onClick: () -> Unit, onCheck: () -> Unit) {
    val finished = item.status != ItemStatus.OPEN
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onCheck) {
            Icon(
                imageVector = if (finished) Icons.Filled.Refresh else Icons.Filled.Check,
                contentDescription = if (finished) "다시 열기" else "완료",
                tint = Fmt.priorityColor(item.priority),
            )
        }
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(
                text = (if (item.needsReview) "🆕 " else "") + item.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (item.status == ItemStatus.DONE) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOf(Fmt.priority(item.priority), Fmt.meta(item, zone, now)).filter { it.isNotEmpty() }.joinToString(" · ")
            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
