@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.kost0806.taskdispenser.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.kost0806.taskdispenser.app.TaskDispenserApp
import io.github.kost0806.taskdispenser.app.capture.CaptureActivity
import io.github.kost0806.taskdispenser.app.data.ItemRepository
import io.github.kost0806.taskdispenser.app.data.SettingsStore
import io.github.kost0806.taskdispenser.app.sync.SyncManager
import io.github.kost0806.taskdispenser.app.sync.SyncResult
import io.github.kost0806.taskdispenser.app.ui.Fmt
import io.github.kost0806.taskdispenser.app.ui.NoInsets
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

class SettingsViewModel(
    private val settings: SettingsStore,
    private val syncManager: SyncManager,
    private val repository: ItemRepository,
    private val zone: ZoneId,
) : ViewModel() {
    var serverUrl by mutableStateOf(settings.serverUrl)
    var token by mutableStateOf(settings.token)
    var status by mutableStateOf<String?>(null)
        private set
    var syncing by mutableStateOf(false)
        private set
    var lastSync by mutableStateOf(lastSyncText())
        private set

    private fun lastSyncText(): String =
        settings.lastSyncAtMillis.takeIf { it > 0 }?.let { Fmt.dateTime(Instant.ofEpochMilli(it), zone) } ?: "아직 없음"

    fun save() {
        val urlChanged = serverUrl.trim().trimEnd('/') != settings.serverUrl
        settings.serverUrl = serverUrl
        settings.token = token
        if (urlChanged) {
            // 다른 서버에 붙으면 처음부터 다시 맞춘다: 커서 초기화 + 로컬 항목 전부 올리기
            settings.syncCursor = 0
            viewModelScope.launch { repository.markAllDirty() }
        }
        status = "저장했어요"
        syncNow()
    }

    fun syncNow() {
        viewModelScope.launch {
            syncing = true
            status = when (val r = syncManager.syncNow()) {
                SyncResult.NotConfigured -> "서버 주소와 토큰을 입력해 주세요"
                is SyncResult.Success -> "동기화 완료 · 올림 ${r.pushed} · 받음 ${r.pulled}"
                is SyncResult.Failure -> "동기화 실패: ${r.message}"
            }
            lastSync = lastSyncText()
            syncing = false
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as TaskDispenserApp).container
                SettingsViewModel(c.settings, c.syncManager, c.repository, c.zone)
            }
        }
    }
}

@Composable
fun SettingsScreen(vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    Scaffold(
        contentWindowInsets = NoInsets,
        topBar = { TopAppBar(title = { Text("설정") }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("서버 동기화", style = MaterialTheme.typography.titleMedium)
            Text(
                "봇(피클 등)이 넣은 할 일을 받으려면 task-dispenser 서버가 필요해요. 서버 없이도 앱은 혼자 동작합니다.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = vm.serverUrl,
                onValueChange = { vm.serverUrl = it },
                label = { Text("서버 주소") },
                placeholder = { Text("https://dispenser.example.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = vm.token,
                onValueChange = { vm.token = it },
                label = { Text("앱용 토큰") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = vm::save) { Text("저장") }
                OutlinedButton(onClick = vm::syncNow, enabled = !vm.syncing) { Text(if (vm.syncing) "동기화 중…" else "지금 동기화") }
            }
            vm.status?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text("마지막 동기화: ${vm.lastSync}", style = MaterialTheme.typography.bodySmall)

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("봇이 넣는 방법", style = MaterialTheme.typography.titleSmall)
                    Text("• 클라우드 봇: 서버의 REST API(/v1/items, /v1/inbox) 또는 MCP(/mcp)", style = MaterialTheme.typography.bodySmall)
                    Text("• 휴대폰 안: 아무 앱에서 '공유하기 → 할일 배출기에 넣기'", style = MaterialTheme.typography.bodySmall)
                    Text("• 자동화(Tasker 등): 인텐트 액션 ${CaptureActivity.ACTION_ADD_ITEM}", style = MaterialTheme.typography.bodySmall)
                    Text("자세한 내용은 저장소의 docs/API.md 를 참고하세요.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
