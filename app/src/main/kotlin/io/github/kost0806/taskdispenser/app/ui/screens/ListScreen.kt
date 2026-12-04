@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.kost0806.taskdispenser.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.kost0806.taskdispenser.app.ui.components.AppBar
import io.github.kost0806.taskdispenser.app.ui.components.Hairline
import io.github.kost0806.taskdispenser.app.ui.components.Pill
import io.github.kost0806.taskdispenser.app.ui.components.PriorityMark
import io.github.kost0806.taskdispenser.app.ui.components.Size
import io.github.kost0806.taskdispenser.app.ui.components.TdButton
import io.github.kost0806.taskdispenser.app.ui.components.Variant
import io.github.kost0806.taskdispenser.app.ui.theme.Td
import io.github.kost0806.taskdispenser.app.ui.theme.TdIcons
import io.github.kost0806.taskdispenser.app.ui.theme.TdSize
import io.github.kost0806.taskdispenser.core.dispense.Dispenser
import io.github.kost0806.taskdispenser.core.format.HumanFormat
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ItemStatus
import kotlinx.datetime.Instant

/** 앱 · 목록: 할 일 / 해야하는데 / 끝낸 것. 줄마다 글자 버튼 "완료"(끝낸 것은 "다시 열기"). */
@Composable
fun ListScreen(
    items: List<Item>,
    now: Instant,
    onOpen: (String) -> Unit,
    onComplete: (String) -> Unit,
    onReopen: (String) -> Unit,
    dock: @Composable () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val dispenser = remember { Dispenser() }
    val order = remember(items, now) { dispenser.rank(items, now).map { it.item.id } }
    fun sorted(list: List<Item>) = list.sortedWith(compareBy({ order.indexOf(it.id).let { i -> if (i < 0) Int.MAX_VALUE else i } }, { -it.priority.level }, { it.title }))
    val tasks = sorted(items.filter { it.isActive && it.kind == ItemKind.TASK })
    val shoulds = sorted(items.filter { it.isActive && it.kind == ItemKind.SHOULD_DO })
    val finished = items.filter { !it.isActive }.sortedByDescending { it.completedAt ?: it.updatedAt }
    val tabs = listOf("할 일" to tasks, "해야하는데" to shoulds, "끝낸 것" to finished)

    Box(Modifier.fillMaxSize().background(Td.colors.bg)) {
        Column(Modifier.fillMaxSize()) {
            AppBar("목록")
            PrimaryTabRow(selectedTabIndex = tab, containerColor = Td.colors.bg, contentColor = Td.colors.ink) {
                tabs.forEachIndexed { i, (label, list) ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text("$label ${list.size}", style = Td.type.label) })
                }
            }
            val rows = tabs[tab].second
            if (rows.isEmpty()) {
                Text(
                    if (tab == 2) "아직 끝낸 게 없어요." else "비어 있어요. 아래 캡슐 넣기로 넣어요.",
                    style = Td.type.body, color = Td.colors.inkMuted, modifier = Modifier.padding(16.dp),
                )
            }
            LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = TdSize.dockClearAdd)) {
                items(rows, key = { it.id }) { item ->
                    Row(item, now, onOpen, onComplete, onReopen)
                    Hairline()
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter)) { dock() }
    }
}

@Composable
private fun Row(item: Item, now: Instant, onOpen: (String) -> Unit, onComplete: (String) -> Unit, onReopen: (String) -> Unit) {
    val c = Td.colors
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = "고치기") { onOpen(item.id) }, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                item.title,
                style = Td.type.heading.copy(
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (item.status == ItemStatus.DONE) TextDecoration.LineThrough else null,
                ),
                color = if (item.isActive) c.ink else c.inkMuted,
            )
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriorityMark(item.priority.level, item.kind)
                Text(
                    listOfNotNull(
                        HumanFormat.meta(item, now),
                        if (item.source != "app") "${item.source}에서 넣음" else null,
                        if (item.status == ItemStatus.DROPPED) "그만둠" else null,
                    ).joinToString(" · "),
                    style = Td.type.caption, color = c.inkMuted,
                )
            }
        }
        if (item.needsReview) {
            Pill("확인 필요", TdIcons.Bot)
            Spacer(Modifier.width(8.dp))
        }
        if (item.isActive) {
            TdButton("완료", { onComplete(item.id) }, variant = Variant.Secondary, size = Size.Sm, icon = TdIcons.Check)
        } else {
            TdButton("다시 열기", { onReopen(item.id) }, variant = Variant.Ghost, size = Size.Sm)
        }
    }
}
