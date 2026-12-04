package io.github.kost0806.taskdispenser.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.kost0806.taskdispenser.app.ui.components.AppBar
import io.github.kost0806.taskdispenser.app.ui.components.Ball
import io.github.kost0806.taskdispenser.app.ui.components.Capsule
import io.github.kost0806.taskdispenser.app.ui.components.Hairline
import io.github.kost0806.taskdispenser.app.ui.components.MACHINE_RATIO
import io.github.kost0806.taskdispenser.app.ui.components.Machine
import io.github.kost0806.taskdispenser.app.ui.components.Notice
import io.github.kost0806.taskdispenser.app.ui.components.Pill
import io.github.kost0806.taskdispenser.app.ui.components.PriorityMark
import io.github.kost0806.taskdispenser.app.ui.components.Section
import io.github.kost0806.taskdispenser.app.ui.components.Size
import io.github.kost0806.taskdispenser.app.ui.components.Stars
import io.github.kost0806.taskdispenser.app.ui.components.TdButton
import io.github.kost0806.taskdispenser.app.ui.components.Tone
import io.github.kost0806.taskdispenser.app.ui.components.Variant
import io.github.kost0806.taskdispenser.app.ui.theme.Td
import io.github.kost0806.taskdispenser.app.ui.theme.TdIcons
import io.github.kost0806.taskdispenser.app.ui.theme.TdSize
import io.github.kost0806.taskdispenser.core.dispense.CurrentDraw
import io.github.kost0806.taskdispenser.core.dispense.Dispenser
import io.github.kost0806.taskdispenser.core.dispense.DrawState
import io.github.kost0806.taskdispenser.core.dispense.Gacha
import io.github.kost0806.taskdispenser.core.dispense.SnoozePreset
import io.github.kost0806.taskdispenser.core.dispense.StaleReason
import io.github.kost0806.taskdispenser.core.format.HumanFormat
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.view.DrawView
import io.github.kost0806.taskdispenser.core.view.Views
import kotlinx.datetime.Instant

/** 뽑기 화면에서 하는 일. */
class NowActions(
    val draw: () -> Unit,
    val reroll: () -> Unit,
    val complete: (String) -> Unit,
    val snooze: (String, SnoozePreset) -> Unit,
    val edit: (String) -> Unit,
    val finish: (String) -> Unit,
    val openList: () -> Unit,
)

/**
 * 앱 · 뽑기. 뽑기 전(기계 + 큰 안내 + 아래쪽 "돌려서 뽑기") / 뽑은 뒤(캡슐 + 동작은 탭 막대 바로 위) / 빈 기계.
 * dock: 떠 있는 탭 막대 + 그 위 캡슐 넣기. 본문 아래 여백은 TdSize.dockClearAdd.
 */
@Composable
fun NowScreen(
    items: List<Item>,
    state: DrawState?,
    now: Instant,
    drawing: Boolean,
    actions: NowActions,
    dock: @Composable () -> Unit,
    /** 홈 화면 위젯의 "미루기"로 열었으면 미루기 메뉴를 펼친 채로. 뽑힌 캡슐이 없으면 그냥 지운다. */
    openSnoozeMenu: Boolean = false,
    onSnoozeMenuOpened: () -> Unit = {},
) {
    val gacha = remember { Gacha() }
    val dispenser = remember { Dispenser() }
    val current = remember(items, state, now) { gacha.current(items, state, now) }
    val ranked = remember(items, now) { dispenser.rank(items, now) }
    val reviewCount = items.count { it.isActive && it.needsReview }
    val balls = remember(items, now) {
        val rankedIds = ranked.map { it.item.id }
        (ranked.map { it.item } + items.filter { it.isActive && it.id !in rankedIds }).map { Ball(it.priority.level, it.kind) }
    }

    Box(Modifier.fillMaxSize().background(Td.colors.bg)) {
        Column(Modifier.fillMaxSize()) {
            AppBar("지금 뭐해?", HumanFormat.header(now))
            when {
                // 기계로 뽑는 중이면 결과가 먼저 와도 캡슐이 다 튈 때까지 기계를 둔다.
                current is CurrentDraw.Valid && !drawing -> {
                    val view = remember(current, now) { Views.draw(current.outcome, now) }
                    Drawn(view, current.outcome.picked.item, items, now, reviewCount, actions, Modifier.weight(1f))
                }
                ranked.isEmpty() -> EmptyMachineContent(dispenser.upcoming(items, now).firstOrNull(), now, Modifier.weight(1f))
                else -> Before(
                    balls = balls,
                    poolSize = gacha.pool(ranked).size,
                    pushedOut = current is CurrentDraw.Stale && current.reason == StaleReason.PUSHED_OUT,
                    drawing = drawing,
                    onDraw = actions.draw,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Column(Modifier.align(Alignment.BottomCenter)) {
            if (current is CurrentDraw.Valid && !drawing) {
                val o = current.outcome
                DrawActionBar(
                    o.picked.item.id, rerollsLeft = o.rerollsLeft, canReroll = !o.fixed, now = now, actions = actions,
                    openMenu = openSnoozeMenu, onMenuOpened = onSnoozeMenuOpened,
                )
            } else if (openSnoozeMenu) {
                LaunchedEffect(Unit) { onSnoozeMenuOpened() }
            }
            dock()
        }
    }
}

/** 뽑기 기계의 가로(넉넉할 때). */
private val MACHINE_MAX_WIDTH = 250.dp

/**
 * 남는 높이에 맞춘 뽑기 기계. 같은 Column 의 다른 것(글·버튼)을 먼저 재고 남는 높이를 받아,
 * 넉넉하면 가로 [MACHINE_MAX_WIDTH], 모자라면(키가 작은 화면·큰 글자) 그만큼만 줄인다.
 */
@Composable
private fun ColumnScope.FitMachine(balls: List<Ball>, turning: Boolean = false, empty: Boolean = false) {
    BoxWithConstraints(Modifier.weight(1f, fill = false).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val width = if (maxHeight == Dp.Infinity) MACHINE_MAX_WIDTH else minOf(MACHINE_MAX_WIDTH, maxHeight / MACHINE_RATIO)
        Machine(balls, width = width, turning = turning, empty = empty)
    }
}

/**
 * 뽑기 전: 기계 + 큰 안내는 위에, "돌려서 뽑기"는 캡슐 넣기 위 아래쪽에.
 * 글과 버튼을 먼저 재고 남는 높이를 기계가 쓴다. 키가 작은 화면이나 큰 글자에서는 기계만 작아지고 주 버튼은 잘리지 않는다.
 */
@Composable
private fun Before(balls: List<Ball>, poolSize: Int, pushedOut: Boolean, drawing: Boolean, onDraw: () -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = TdSize.dockClearAdd - 8.dp)) {
        Column(Modifier.weight(1f)) {
            FitMachine(balls, turning = drawing)
            Spacer(Modifier.height(16.dp))
            if (pushedOut) Notice("더 급한 일이 생겨서 뽑힌 캡슐이 밀려났어요. 다시 뽑아 주세요.", Tone.Info)
            Text("뭐 할지\n뽑아 볼까요?", style = Td.type.display)
            Spacer(Modifier.height(8.dp))
            Text("점수가 비슷한 할 일 ${poolSize}개 중에서 하나가 나와요.", style = Td.type.body, color = Td.colors.inkMuted)
        }
        Spacer(Modifier.height(16.dp))
        TdButton("돌려서 뽑기", onDraw, Modifier.fillMaxWidth(), size = Size.Lg, icon = TdIcons.Gacha, enabled = !drawing)
    }
}

/** 빈 기계: 안내 글이 캡슐 넣기에 가리지 않게 그만큼 아래를 비우고, 모자라면 기계를 줄인다. */
@Composable
private fun EmptyMachineContent(next: Item?, now: Instant, modifier: Modifier) {
    Column(modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = TdSize.dockClearAdd)) {
        FitMachine(emptyList(), empty = true)
        Spacer(Modifier.height(16.dp))
        Text("뽑을 캡슐이 없어요", style = Td.type.display)
        Spacer(Modifier.height(8.dp))
        val nextText = next?.scheduledAt?.let { "다음 일정은 ${HumanFormat.dateTime(it, now)} ${next.title}이에요. " } ?: "들어온 할 일을 다 끝냈어요. "
        Text(nextText + "새 할 일은 아래 캡슐 넣기로 넣어요.", style = Td.type.body, color = Td.colors.inkMuted)
    }
}

@Composable
private fun Drawn(view: DrawView, item: Item, items: List<Item>, now: Instant, reviewCount: Int, actions: NowActions, modifier: Modifier) {
    val c = Td.colors
    var why by remember { mutableStateOf(false) }
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = TdSize.dockClearAdd + 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (reviewCount > 0) Notice("봇·공유로 들어온 캡슐 ${reviewCount}개를 확인해 주세요.", Tone.Review, link = "목록에서 보기", onLink = actions.openList)
        // 머리: 열린 캡슐 + 별·중요도 (캡슐 뒤에만 캡슐 색 빛)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(104.dp).background(Brush.radialGradient(listOf(c.prio(view.level).copy(alpha = 0.28f), c.bg))),
                contentAlignment = Alignment.Center,
            ) { Capsule(view.level, kind = item.kind, size = 84.dp, open = true) }
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${if (view.fixed) "확정 캡슐" else "뽑은 캡슐"} · ${view.drawnAtLabel}", style = Td.type.overline, color = c.inkMuted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Stars(view.level, size = 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(view.levelLabel, style = Td.type.heading.copy(fontWeight = FontWeight.ExtraBold), color = c.prioInk(view.level))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(view.kindLabel, style = Td.type.caption, color = c.inkMuted)
                    when {
                        view.reasons.any { it.label.startsWith("지금 일정") } -> Pill("지금 일정", TdIcons.Calendar)
                        view.reasons.any { it.label.startsWith("마감 지남") } -> Pill("마감 지남", TdIcons.Alert, danger = true)
                    }
                    if (view.needsReview) Pill("확인 필요", TdIcons.Bot)
                }
            }
        }
        Text(view.title, style = Td.type.display)
        view.note?.let { Text(it, style = Td.type.body, color = c.inkMuted) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            view.facts.forEach { f ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        when (f.label) {
                            "일정" -> TdIcons.Calendar
                            "마감" -> TdIcons.Flag
                            "예상 시간" -> TdIcons.Timer
                            else -> TdIcons.Clock
                        },
                        null, Modifier.size(16.dp), tint = c.inkMuted,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("${f.label} ${f.value}", style = Td.type.caption, color = c.inkMuted)
                }
            }
            if (item.source != "app") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(TdIcons.Bot, null, Modifier.size(16.dp), tint = c.inkMuted)
                    Spacer(Modifier.width(6.dp))
                    Text("${item.source}에서 넣음", style = Td.type.caption, color = c.inkMuted)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TdButton("왜 이렇게 나왔나요?", { why = true }, variant = Variant.Link, size = Size.Sm, icon = TdIcons.Help)
            TdButton("수정", { actions.edit(item.id) }, variant = Variant.Link, size = Size.Sm)
            if (item.kind == ItemKind.SHOULD_DO) TdButton("이제 안 해도 돼", { actions.finish(item.id) }, variant = Variant.Link, size = Size.Sm)
        }
        Hairline()
        // 기계 안에 남은 캡슐
        val rest = items.filter { it.isActive && it.id != item.id }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(TdIcons.Gacha, null, Modifier.size(20.dp), tint = c.inkMuted)
            Spacer(Modifier.width(8.dp))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                rest.take(8).forEach { Capsule(it.priority.level, kind = it.kind, size = 22.dp) }
            }
            Text("남은 캡슐 ${rest.size}개", style = Td.type.caption, color = c.inkMuted)
        }
        val upcoming = remember(items, now) { Dispenser().upcoming(items, now) }
        if (upcoming.isNotEmpty()) {
            Section("다가오는 일정") {
                upcoming.take(5).forEach { u ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(u.title, style = Td.type.heading.copy(fontWeight = FontWeight.SemiBold))
                            PriorityMark(u.priority.level, u.kind)
                        }
                        Text(u.scheduledAt?.let { HumanFormat.dateTime(it, now) } ?: "", style = Td.type.caption, color = c.inkMuted)
                    }
                }
            }
        }
    }
    if (why) WhyDialog(view) { why = false }
}

/** 탭 막대 바로 위: 완료(주 버튼, 크게) + 미루기 + 다시 뽑기. */
@Composable
private fun DrawActionBar(
    itemId: String,
    rerollsLeft: Int,
    canReroll: Boolean,
    now: Instant,
    actions: NowActions,
    openMenu: Boolean = false,
    onMenuOpened: () -> Unit = {},
) {
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(openMenu) {
        if (openMenu) {
            menu = true
            onMenuOpened()
        }
    }
    Column(
        Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Td.colors.bg.copy(alpha = 0f), Td.colors.bg, Td.colors.bg)))
            .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TdButton("완료", { actions.complete(itemId) }, Modifier.fillMaxWidth(), size = Size.Lg, icon = TdIcons.Check)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                TdButton("미루기", { menu = true }, Modifier.fillMaxWidth(), variant = Variant.Secondary, icon = TdIcons.Clock)
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    SnoozePreset.entries.forEach { p ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(p.label, style = Td.type.label, modifier = Modifier.weight(1f))
                                    Text(p.hint(now), style = Td.type.caption, color = Td.colors.inkMuted)
                                }
                            },
                            onClick = {
                                menu = false
                                actions.snooze(itemId, p)
                            },
                        )
                    }
                }
            }
            TdButton(
                "다시 뽑기", actions.reroll, Modifier.weight(1f), variant = Variant.Secondary, icon = TdIcons.Reroll,
                enabled = canReroll && rerollsLeft > 0, badge = "$rerollsLeft", badgeDescription = "오늘 ${rerollsLeft}번 남음",
            )
        }
    }
}

/** "왜 이렇게 나왔나요?" 다이얼로그: 후보·확률·점수·오늘 남은 다시 뽑기. */
@Composable
private fun WhyDialog(view: DrawView, onClose: () -> Unit) {
    val c = Td.colors
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("왜 이렇게 나왔나요?", style = Td.type.heading) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(view.why, style = Td.type.body, color = c.inkMuted)
                if (!view.fixed) {
                    Text("이번 후보", style = Td.type.overline, color = c.inkMuted)
                    view.pool.forEach { p ->
                        val chosen = p.id == view.itemId
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Capsule(p.level, kind = ItemKind.fromKey(p.kind), size = 14.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(p.title, style = Td.type.body.copy(fontWeight = if (chosen) FontWeight.ExtraBold else FontWeight.Normal), modifier = Modifier.weight(1f))
                            Text("${p.score}점", style = Td.type.caption, color = c.inkMuted)
                            Spacer(Modifier.width(12.dp))
                            Text(if (p.odds == 0) "나옴" else "${p.odds}%", style = Td.type.label.copy(fontWeight = FontWeight.ExtraBold))
                        }
                    }
                }
                Text("\"${view.title}\" 점수 ${view.score}", style = Td.type.overline, color = c.inkMuted)
                view.reasons.forEach { r ->
                    Row {
                        Text("+${r.points}", style = Td.type.label.copy(fontWeight = FontWeight.ExtraBold), modifier = Modifier.width(48.dp))
                        Text(r.label, style = Td.type.body)
                    }
                }
                Text("다시 뽑기는 하루 2번까지예요. 오늘 ${view.rerollsLeft}번 남았어요. 다시 뽑으면 이미 나온 건 빼고 뽑아요.", style = Td.type.caption, color = c.inkMuted)
            }
        },
        confirmButton = { TdButton("닫기", onClose, variant = Variant.Secondary) },
    )
}
