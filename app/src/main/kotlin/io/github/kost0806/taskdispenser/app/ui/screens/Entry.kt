package io.github.kost0806.taskdispenser.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.kost0806.taskdispenser.app.ui.components.Notice
import io.github.kost0806.taskdispenser.app.ui.components.Size
import io.github.kost0806.taskdispenser.app.ui.components.TdButton
import io.github.kost0806.taskdispenser.app.ui.components.Tone
import io.github.kost0806.taskdispenser.app.ui.components.Variant
import io.github.kost0806.taskdispenser.app.ui.theme.Td
import io.github.kost0806.taskdispenser.app.ui.theme.TdIcons

@Composable
private fun Brand() {
    val c = Td.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(c.machine), contentAlignment = Alignment.Center) {
            Icon(TdIcons.Gacha, null, tint = c.onMachine)
        }
        Spacer(Modifier.size(12.dp))
        Column {
            Text("지금 뭐해?", style = Td.type.title)
            Text("할 일을 넣으면 지금 할 일 하나를 뽑아 줘요", style = Td.type.caption, color = c.inkMuted)
        }
    }
}

/** 처음 시작: 이름은 위, 주 버튼(구글로 계속하기)은 엄지가 닿는 아래쪽. */
@Composable
fun SignInScreen(error: String?, onSignIn: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 24.dp)) {
        Spacer(Modifier.size(32.dp))
        Brand()
        Spacer(Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (error != null) Notice(error, Tone.Danger)
            TdButton("Google 계정으로 계속하기", onSignIn, Modifier.fillMaxWidth(), size = Size.Lg)
            Text(
                "할 일은 이 구글 계정의 Firebase 저장소에 들어가요. 처음 로그인한 계정이 주인이 돼요. 피클 같은 다른 기기는 들어온 뒤 설정 → 기기 연결에서 코드로 붙여요.",
                style = Td.type.caption, color = Td.colors.inkMuted,
            )
        }
    }
}

/** Firebase 설정 파일 없이 빌드했을 때. */
@Composable
fun SetupNeededScreen() {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(Modifier.size(32.dp))
        Brand()
        Text("Firebase 설정이 필요해요", style = Td.type.heading)
        Text(
            "app/google-services.json 을 넣고 다시 빌드해 주세요. 순서는 저장소의 docs/FIREBASE_SETUP.md 에 있어요.",
            style = Td.type.body, color = Td.colors.inkMuted,
        )
    }
}

/** 이 Firebase 프로젝트의 주인이 다른 구글 계정일 때. */
@Composable
fun NotOwnerScreen(email: String?, onSignOut: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Spacer(Modifier.size(32.dp))
        Brand()
        Spacer(Modifier.size(24.dp))
        Text("이 계정은 주인이 아니에요", style = Td.type.heading)
        Spacer(Modifier.size(8.dp))
        Text(
            "${email ?: "이 계정"} 으로 들어왔지만, 이 앱의 주인은 처음 로그인한 다른 구글 계정이에요. 그 계정으로 다시 들어오거나, Firebase 콘솔에서 config/owner 문서를 지우면 주인을 바꿀 수 있어요.",
            style = Td.type.body, color = Td.colors.inkMuted,
        )
        Spacer(Modifier.weight(1f))
        TdButton("다른 계정으로 들어가기", onSignOut, Modifier.fillMaxWidth(), variant = Variant.Secondary, size = Size.Lg)
    }
}

/**
 * 주인인지 확인하지 못했을 때 (보안 규칙이 없거나 인터넷이 끊김). "주인이 아니에요"와 다르다.
 * 주 버튼은 다시 해 보기 하나, 엄지가 닿는 아래쪽.
 */
@Composable
fun OwnerCheckFailedScreen(email: String?, reason: String, onRetry: () -> Unit, onSignOut: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Spacer(Modifier.size(32.dp))
        Brand()
        Spacer(Modifier.size(24.dp))
        Text("주인인지 확인하지 못했어요", style = Td.type.heading)
        Spacer(Modifier.size(8.dp))
        Notice(reason, Tone.Danger)
        Spacer(Modifier.size(8.dp))
        Text("${email ?: "이 계정"} 으로 들어와 있어요.", style = Td.type.caption, color = Td.colors.inkMuted)
        Spacer(Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TdButton("다시 해 보기", onRetry, Modifier.fillMaxWidth(), size = Size.Lg)
            TdButton("다른 계정으로 들어가기", onSignOut, Modifier.fillMaxWidth(), variant = Variant.Secondary, size = Size.Lg)
        }
    }
}

@Composable
fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("불러오는 중…", style = Td.type.body, color = Td.colors.inkMuted)
    }
}
