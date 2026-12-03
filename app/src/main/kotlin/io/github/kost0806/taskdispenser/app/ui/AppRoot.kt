package io.github.kost0806.taskdispenser.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.kost0806.taskdispenser.app.data.Backend
import io.github.kost0806.taskdispenser.app.ui.components.AppTab
import io.github.kost0806.taskdispenser.app.ui.components.Dock
import io.github.kost0806.taskdispenser.app.ui.screens.AddScreen
import io.github.kost0806.taskdispenser.app.ui.screens.ListScreen
import io.github.kost0806.taskdispenser.app.ui.screens.LoadingScreen
import io.github.kost0806.taskdispenser.app.ui.screens.NotOwnerScreen
import io.github.kost0806.taskdispenser.app.ui.screens.NowActions
import io.github.kost0806.taskdispenser.app.ui.screens.NowScreen
import io.github.kost0806.taskdispenser.app.ui.screens.OwnerCheckFailedScreen
import io.github.kost0806.taskdispenser.app.ui.screens.SettingsActions
import io.github.kost0806.taskdispenser.app.ui.screens.SettingsScreen
import io.github.kost0806.taskdispenser.app.ui.screens.SetupNeededScreen
import io.github.kost0806.taskdispenser.app.ui.screens.SignInScreen
import io.github.kost0806.taskdispenser.app.ui.theme.Td
import io.github.kost0806.taskdispenser.app.ui.theme.TdSize
import io.github.kost0806.taskdispenser.app.widget.WidgetLink

/** 넣기 화면을 열었는지: null = 닫힘, "" = 새로 넣기, 그 밖 = 고칠 항목 id. */
private const val NEW = ""

@Composable
fun AppRoot(vm: AppViewModel, activity: Activity) {
    val snackbar = remember { SnackbarHostState() }
    val message by vm.message.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        val m = message ?: return@LaunchedEffect
        vm.messageShown()
        snackbar.showSnackbar(m)
    }
    val auth by vm.authState.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(Td.colors.bg).windowInsetsPadding(WindowInsets.systemBars)) {
        when {
            !vm.configured -> SetupNeededScreen()
            else -> when (val a = auth) {
                AuthState.Loading -> LoadingScreen()
                AuthState.SignedOut -> SignInScreen(error = null) { vm.signIn(activity) }
                is AuthState.NotOwner -> NotOwnerScreen(a.email, vm::signOut)
                is AuthState.OwnerCheckFailed -> OwnerCheckFailedScreen(a.email, a.reason, vm::retryOwnerCheck, vm::signOut)
                is AuthState.Ready -> Main(vm, a)
            }
        }
        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).padding(bottom = TdSize.dockClear + 64.dp),
        ) { data ->
            Snackbar(containerColor = Td.colors.ink, contentColor = Td.colors.inkInverse) {
                Text(data.visuals.message, style = Td.type.body)
            }
        }
    }
}

@Composable
private fun Main(vm: AppViewModel, auth: AuthState.Ready) {
    var tab by rememberSaveable { mutableStateOf(AppTab.Now) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val items by vm.items.collectAsStateWithLifecycle()
    val state by vm.drawState.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val drawing by vm.drawing.collectAsStateWithLifecycle()
    // 홈 화면 위젯에서 열었을 때: 뽑기 탭 / 미루기 메뉴 펼치기 / 넣기 화면. 쓰던 넣기 화면은 닫지 않는다(적던 내용 보호).
    val link by vm.widgetLink.collectAsStateWithLifecycle()
    var snoozeMenu by remember { mutableStateOf(false) }
    LaunchedEffect(link) {
        when (link ?: return@LaunchedEffect) {
            WidgetLink.NOW -> tab = AppTab.Now
            WidgetLink.SNOOZE -> {
                tab = AppTab.Now
                snoozeMenu = editing == null
            }
            WidgetLink.ADD -> if (editing == null) editing = NEW
        }
        vm.widgetLinkHandled()
    }

    val editingId = editing
    if (editingId != null) {
        // 뒤로가기는 AddScreen 이 받는다(키보드 닫기 → 적은 내용이 있으면 버릴지 묻기 → 닫기).
        val item = items.firstOrNull { it.id == editingId }
        // 고치던 항목이 다른 기기에서 지워졌으면 닫는다
        if (editingId != NEW && item == null) {
            LaunchedEffect(editingId) { editing = null }
            return
        }
        AddScreen(
            editing = item,
            onSave = { input -> vm.save(item?.id, input) { editing = null } },
            onDelete = item?.let { { vm.delete(it.id) { editing = null } } },
            onClose = { editing = null },
        )
        return
    }

    BackHandler(enabled = tab != AppTab.Now) { tab = AppTab.Now }
    val dock: @Composable () -> Unit = {
        Dock(tab, { tab = it }, onAdd = if (tab == AppTab.Settings) null else ({ editing = NEW }))
    }
    when (tab) {
        AppTab.Now -> NowScreen(
            items = items,
            state = state,
            now = now,
            drawing = drawing,
            openSnoozeMenu = snoozeMenu,
            onSnoozeMenuOpened = { snoozeMenu = false },
            actions = NowActions(
                draw = { vm.draw() },
                reroll = { vm.draw(reroll = true) },
                complete = vm::complete,
                snooze = vm::snooze,
                edit = { editing = it },
                finish = vm::finish,
                openList = { tab = AppTab.List },
            ),
            dock = dock,
        )
        AppTab.List -> ListScreen(
            items = items,
            now = now,
            onOpen = { editing = it },
            onComplete = vm::complete,
            onReopen = vm::reopen,
            dock = dock,
        )
        AppTab.Settings -> {
            val pair by vm.pair.collectAsStateWithLifecycle()
            val devices by vm.devices.collectAsStateWithLifecycle()
            SettingsScreen(
                pair = pair,
                devices = devices,
                email = auth.email,
                connectUrl = remember { Backend.botWebUrl() },
                now = now,
                actions = SettingsActions(
                    createCode = vm::createPairCode,
                    resetPair = vm::resetPair,
                    removeDevice = vm::removeDevice,
                    signOut = vm::signOut,
                ),
                dock = dock,
            )
        }
    }
}
