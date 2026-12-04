package io.github.kost0806.taskdispenser.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.kost0806.taskdispenser.app.ui.theme.Td
import io.github.kost0806.taskdispenser.app.ui.theme.TdIcons
import io.github.kost0806.taskdispenser.app.ui.theme.TdSize

enum class AppTab(val label: String, val icon: ImageVector) {
    Now("뽑기", TdIcons.Gacha),
    List("목록", TdIcons.List),
    Settings("설정", TdIcons.Settings),
}

/** 앱 바: 제목 + 작은 글(날짜) + 오른쪽 글자 버튼. */
@Composable
fun AppBar(title: String, sub: String? = null, action: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Td.type.title)
            if (sub != null) Text(sub, style = Td.type.caption, color = Td.colors.inkMuted)
        }
        action?.invoke()
    }
}

/**
 * 화면 아래 떠 있는 것: 탭 막대(탭마다 글자) + 그 바로 위 오른쪽의 캡슐 넣기(색 채우지 않은 테두리 버튼). DESIGN.md 원칙 1·2·7.
 * 탭 막대는 늘 화면 폭을 다 쓴다. 캡슐 넣기가 없는 화면(설정)에서도 탭 자리와 크기가 그대로다.
 * 캡슐 넣기가 뜨면 본문 아래 여백은 [TdSize.dockClearAdd], 없으면 [TdSize.dockClear].
 */
@Composable
fun Dock(active: AppTab, onTab: (AppTab) -> Unit, onAdd: (() -> Unit)?, modifier: Modifier = Modifier) {
    val c = Td.colors
    Column(
        modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onAdd != null) {
            Surface(shape = CircleShape, color = c.bg, border = BorderStroke(1.dp, c.line), shadowElevation = 8.dp, onClick = onAdd) {
                Row(Modifier.heightIn(min = TdSize.controlLg).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(TdIcons.Plus, null, Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("캡슐 넣기", style = Td.type.label.copy(fontWeight = FontWeight.ExtraBold))
                }
            }
        }
        Surface(
            shape = CircleShape, color = c.bg, border = BorderStroke(1.dp, c.line), shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AppTab.entries.forEach { t ->
                    val on = t == active
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(CircleShape)
                            .background(if (on) c.surfaceSunken else c.bg)
                            .semantics { selected = on }
                            .clickable(role = Role.Tab) { onTab(t) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(t.icon, null, Modifier.size(22.dp), tint = if (on) c.ink else c.inkMuted)
                        Text(t.label, style = Td.type.caption.copy(fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold), color = if (on) c.ink else c.inkMuted)
                    }
                }
            }
        }
    }
}

enum class Tone { Info, Success, Danger, Review }

/** 안내: 상자 없이 아이콘 + 한 줄. 무슨 일이 있었는지와 다음에 할 일. */
@Composable
fun Notice(text: String, tone: Tone = Tone.Info, link: String? = null, onLink: (() -> Unit)? = null) {
    val c = Td.colors
    val icon = when (tone) {
        Tone.Info -> TdIcons.Info
        Tone.Success -> TdIcons.Check
        Tone.Danger -> TdIcons.Alert
        Tone.Review -> TdIcons.Bot
    }
    val color = if (tone == Tone.Danger) c.danger else c.ink
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(18.dp), tint = color)
        Spacer(Modifier.width(8.dp))
        Text(text, style = Td.type.body, color = color, modifier = Modifier.weight(1f, fill = false))
        if (link != null && onLink != null) TdButton(link, onLink, variant = Variant.Link, size = Size.Sm)
    }
}

/** 구역 제목 (작은 회색 글자) + 내용. */
@Composable
fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = Td.type.label, color = Td.colors.inkMuted, modifier = Modifier.padding(bottom = 4.dp))
        content()
    }
}

/** 가는 선. */
@Composable
fun Hairline() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Td.colors.line))
}

/** 작은 표시(알약): 확인 필요, 마감 지남, 지금 일정. 누르는 곳이 아니다. */
@Composable
fun Pill(text: String, icon: ImageVector? = null, danger: Boolean = false) {
    val c = Td.colors
    val color = if (danger) c.danger else c.ink
    Row(
        Modifier.border(1.dp, if (danger) c.danger else c.line, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(13.dp), tint = color)
            Spacer(Modifier.width(3.dp))
        }
        Text(text, style = Td.type.caption.copy(fontWeight = FontWeight.SemiBold), color = color)
    }
}
