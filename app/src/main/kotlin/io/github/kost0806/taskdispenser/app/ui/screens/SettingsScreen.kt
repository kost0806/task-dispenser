package io.github.kost0806.taskdispenser.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.kost0806.taskdispenser.app.data.Device
import io.github.kost0806.taskdispenser.app.ui.PairUi
import io.github.kost0806.taskdispenser.app.ui.components.AppBar
import io.github.kost0806.taskdispenser.app.ui.components.Hairline
import io.github.kost0806.taskdispenser.app.ui.components.Notice
import io.github.kost0806.taskdispenser.app.ui.components.Section
import io.github.kost0806.taskdispenser.app.ui.components.Size
import io.github.kost0806.taskdispenser.app.ui.components.TdButton
import io.github.kost0806.taskdispenser.app.ui.components.Tone
import io.github.kost0806.taskdispenser.app.ui.components.Variant
import io.github.kost0806.taskdispenser.app.ui.theme.Td
import io.github.kost0806.taskdispenser.app.ui.theme.TdIcons
import io.github.kost0806.taskdispenser.app.ui.theme.TdSize
import io.github.kost0806.taskdispenser.core.format.HumanFormat
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant

class SettingsActions(
    val createCode: () -> Unit,
    val resetPair: () -> Unit,
    val removeDevice: (Device) -> Unit,
    val signOut: () -> Unit,
)

/** 앱 · 설정: 기기 연결(코드 만들기) → 연결된 기기 → 계정. */
@Composable
fun SettingsScreen(
    pair: PairUi,
    devices: List<Device>,
    email: String?,
    connectUrl: String,
    now: Instant,
    actions: SettingsActions,
    dock: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Td.colors.bg)) {
        Column(Modifier.fillMaxSize()) {
            AppBar("설정")
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                Section("기기 연결") { PairingPanel(pair, connectUrl, actions) }
                Section("연결된 기기") {
                    if (devices.isEmpty()) {
                        Text("아직 연결된 기기가 없어요.", style = Td.type.body, color = Td.colors.inkMuted, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    devices.forEach { d ->
                        DeviceRow(d, now) { actions.removeDevice(d) }
                        Hairline()
                    }
                }
                Section("계정") {
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(email ?: "구글 계정", style = Td.type.body.copy(fontWeight = FontWeight.SemiBold))
                            Text("이 계정이 주인이에요. 할 일은 이 계정의 Firebase 저장소에 있어요.", style = Td.type.caption, color = Td.colors.inkMuted)
                        }
                        Spacer(Modifier.width(8.dp))
                        TdButton("로그아웃", actions.signOut, variant = Variant.Secondary, size = Size.Sm, icon = TdIcons.Logout)
                    }
                }
                Text(
                    "글꼴: Pretendard (SIL Open Font License 1.1)",
                    style = Td.type.caption, color = Td.colors.inkMuted,
                )
                Spacer(Modifier.height(TdSize.dockClear))
            }
        }
        Box(Modifier.align(Alignment.BottomCenter)) { dock() }
    }
}

private fun spaced(code: String) = if (code.length == 8) code.substring(0, 4) + " " + code.substring(4) else code

private fun remainingLabel(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "${s / 60}:${HumanFormat.two((s % 60).toInt())} 남음"
}

private const val COPIED_FEEDBACK_MS = 2_000L

/** 무엇을 복사했는지(버튼 문구를 잠깐 "복사했어요"로 바꾼다). */
private enum class Copied { Prompt, Code }

/** 코드 만들기 → 코드(가운데, 크게) + 남은 시간 + 새 코드 + 복사 버튼 → 연결됨. */
@Composable
private fun PairingPanel(pair: PairUi, connectUrl: String, actions: SettingsActions) {
    val c = Td.colors
    when (pair) {
        PairUi.Idle, PairUi.Creating -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("피클 같은 다른 기기를 비밀번호 없이 연결해요. 코드를 만들어서 그 기기에 넣으면 끝이에요.", style = Td.type.body, color = c.inkMuted)
            TdButton(
                if (pair == PairUi.Creating) "만드는 중…" else "연결 코드 만들기",
                actions.createCode,
                Modifier.fillMaxWidth(),
                icon = TdIcons.Plus,
                enabled = pair != PairUi.Creating,
            )
        }
        is PairUi.Done -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Notice("${pair.deviceName} 기기가 연결됐어요. 아래 목록에서 언제든 연결을 끊을 수 있어요.", Tone.Success)
            TdButton("다른 기기 연결하기", actions.resetPair, Modifier.fillMaxWidth(), variant = Variant.Secondary, icon = TdIcons.Plus)
        }
        is PairUi.Showing -> {
            var left by remember(pair.code.code) { mutableLongStateOf(pair.code.expiresAt - Clock.System.now().toEpochMilliseconds()) }
            LaunchedEffect(pair.code.code) {
                while (left > 0) {
                    delay(1_000)
                    left = pair.code.expiresAt - Clock.System.now().toEpochMilliseconds()
                }
            }
            val expired = left <= 0
            val clipboard = LocalClipboardManager.current
            var copied by remember(pair.code.code) { mutableStateOf<Copied?>(null) }
            LaunchedEffect(copied) {
                if (copied != null) {
                    delay(COPIED_FEEDBACK_MS)
                    copied = null
                }
            }
            val copy = { what: Copied, text: String ->
                clipboard.setText(AnnotatedString(text))
                copied = what
            }
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("연결 코드", style = Td.type.label, color = c.inkMuted)
                    Text(
                        spaced(pair.code.code),
                        style = Td.type.display.copy(fontSize = 44.sp, lineHeight = 52.sp, letterSpacing = 0.12.em),
                        color = if (expired) c.inkSubtle else c.ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { contentDescription = "연결 코드 " + pair.code.code.toList().joinToString(" ") },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (expired) "시간이 지나서 이 코드는 못 써요." else remainingLabel(left),
                            style = Td.type.caption, color = if (expired) c.danger else c.inkMuted,
                        )
                        if (!expired) {
                            Spacer(Modifier.width(4.dp))
                            TdButton("새 코드", actions.createCode, variant = Variant.Ghost, size = Size.Sm, icon = TdIcons.Reroll)
                        }
                    }
                }
                if (expired) {
                    TdButton("새 코드 만들기", actions.createCode, Modifier.fillMaxWidth(), icon = TdIcons.Reroll)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TdButton(
                            if (copied == Copied.Prompt) "복사했어요. 비서에게 붙여 넣어요" else "AI 비서에게 보낼 말 복사",
                            { copy(Copied.Prompt, PairingPrompt.build(connectUrl, pair.code.code)) },
                            Modifier.fillMaxWidth(),
                            icon = TdIcons.Bot,
                        )
                        TdButton(
                            if (copied == Copied.Code) "코드를 복사했어요" else "코드만 복사",
                            { copy(Copied.Code, pair.code.code) },
                            Modifier.fillMaxWidth(),
                            variant = Variant.Secondary,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Step(1, "AI 비서에게 보낼 말을 복사해서 비서 대화창에 붙여 넣어요. 연결 주소·코드·사용법이 다 들어 있어요.")
                    Step(2, "직접 연결하려면 연결할 기기에서 $connectUrl/connect 를 열고 위 코드를 넣어요.")
                }
            }
        }
    }
}

@Composable
private fun Step(n: Int, text: String) {
    Row {
        Text("$n.", style = Td.type.body.copy(fontWeight = FontWeight.Bold), modifier = Modifier.width(20.dp))
        Text(text, style = Td.type.body)
    }
}

@Composable
private fun DeviceRow(d: Device, now: Instant, onRemove: () -> Unit) {
    val c = Td.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(TdIcons.Globe, null, Modifier.size(22.dp), tint = c.inkMuted)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(d.name, style = Td.type.body.copy(fontWeight = FontWeight.SemiBold))
            Text(
                listOfNotNull(
                    "웹",
                    d.lastUsedAt?.let { "마지막 사용 " + HumanFormat.dateTime(Instant.fromEpochMilliseconds(it), now) },
                    "연결 " + HumanFormat.dateTime(Instant.fromEpochMilliseconds(d.createdAt), now),
                ).joinToString(" · "),
                style = Td.type.caption, color = c.inkMuted,
            )
        }
        Spacer(Modifier.width(8.dp))
        TdButton("연결 끊기", onRemove, variant = Variant.Secondary, size = Size.Sm)
    }
}
