package io.github.kost0806.taskdispenser.app.ui

import android.app.Activity
import android.app.Application
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import io.github.kost0806.taskdispenser.app.data.Backend
import io.github.kost0806.taskdispenser.app.data.Device
import io.github.kost0806.taskdispenser.app.data.PairCode
import io.github.kost0806.taskdispenser.app.data.Repository
import io.github.kost0806.taskdispenser.app.data.UserMessage
import io.github.kost0806.taskdispenser.app.data.signInWithGoogle
import io.github.kost0806.taskdispenser.core.dispense.DrawState
import io.github.kost0806.taskdispenser.core.dispense.SnoozePreset
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemFactory
import io.github.kost0806.taskdispenser.core.model.ItemInput
import io.github.kost0806.taskdispenser.core.model.ValidationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant

/** 로그인 상태. */
sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState

    /** 이 Firebase 프로젝트의 주인이 다른 구글 계정이다. */
    data class NotOwner(val email: String?) : AuthState
    data class Ready(val uid: String, val email: String?) : AuthState
}

/** 설정 → 기기 연결 패널 상태. */
sealed interface PairUi {
    data object Idle : PairUi
    data object Creating : PairUi
    data class Showing(val code: PairCode) : PairUi
    data class Done(val deviceName: String) : PairUi
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {
    val configured: Boolean = Backend.isConfigured(app)

    private val auth: FirebaseAuth? = if (configured) Firebase.auth else null
    private val db = if (configured) Firebase.firestore else null

    private val _authState = MutableStateFlow<AuthState>(if (configured) AuthState.Loading else AuthState.SignedOut)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    /** 화면 아래 잠깐 뜨는 안내(스낵바). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun messageShown() {
        _message.value = null
    }

    /** 점수는 시간에 따라 바뀐다: 30초마다 다시 계산. */
    val now: StateFlow<Instant> = flow {
        while (true) {
            emit(Clock.System.now())
            delay(30_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Clock.System.now())

    private val repo: StateFlow<Repository?> = authState.map { s ->
        if (s is AuthState.Ready && db != null) Repository(db, s.uid) else null
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val items: StateFlow<List<Item>> = repo.flatMapLatest { r -> r?.items()?.catch { report(it) } ?: emptyFlow() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val drawState: StateFlow<DrawState?> = repo.flatMapLatest { r -> r?.drawState()?.catch { report(it) } ?: emptyFlow() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val devices: StateFlow<List<Device>> = repo.flatMapLatest { r -> r?.devices()?.catch { report(it) } ?: emptyFlow() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _pair = MutableStateFlow<PairUi>(PairUi.Idle)
    val pair: StateFlow<PairUi> = _pair.asStateFlow()

    /** 방금 뽑는 중(손잡이 돌아가는 동안). */
    private val _drawing = MutableStateFlow(false)
    val drawing: StateFlow<Boolean> = _drawing.asStateFlow()

    init {
        if (auth != null && db != null) {
            viewModelScope.launch {
                authChanges(auth).collect { user ->
                    if (user == null || user.isAnonymous) {
                        _authState.value = AuthState.SignedOut
                        return@collect
                    }
                    _authState.value = AuthState.Loading
                    val owner = runCatching { Repository.claimOwner(db, user.uid) }.getOrElse {
                        report(it)
                        false
                    }
                    _authState.value = if (owner) AuthState.Ready(user.uid, user.email) else AuthState.NotOwner(user.email)
                    if (owner) Repository(db, user.uid).cleanupPairCodes()
                }
            }
            // 연결 코드를 넣은 기기가 생기면 "연결됨"으로
            viewModelScope.launch {
                devices.collect { list ->
                    val showing = _pair.value as? PairUi.Showing ?: return@collect
                    list.firstOrNull { it.code == showing.code.code }?.let { _pair.value = PairUi.Done(it.name) }
                }
            }
        }
    }

    private fun authChanges(auth: FirebaseAuth): Flow<com.google.firebase.auth.FirebaseUser?> = callbackFlow {
        val l = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(l)
        awaitClose { auth.removeAuthStateListener(l) }
    }

    private fun report(e: Throwable) {
        _message.value = when (e) {
            is UserMessage, is ValidationException -> e.message
            else -> "문제가 생겼어요. 인터넷 연결을 확인하고 다시 해 주세요."
        }
    }

    private fun launchWith(block: suspend (Repository) -> Unit) {
        val r = repo.value ?: return
        viewModelScope.launch { runCatching { block(r) }.onFailure(::report) }
    }

    // ------------------------------------------------------------------ 로그인
    fun signIn(activity: Activity) {
        viewModelScope.launch { runCatching { signInWithGoogle(activity) }.onFailure(::report) }
    }

    fun signOut() {
        auth?.signOut()
        // 다음 로그인 때 계정을 다시 고를 수 있게
        viewModelScope.launch {
            runCatching { CredentialManager.create(getApplication()).clearCredentialState(ClearCredentialStateRequest()) }
        }
    }

    // ------------------------------------------------------------------ 뽑기
    fun draw(reroll: Boolean = false) = launchWith { r ->
        _drawing.value = true
        try {
            val result = r.draw(items.value, reroll)
            if (result == null) _message.value = if (reroll) "오늘 다시 뽑기를 다 썼거나 남은 후보가 없어요." else "뽑을 캡슐이 없어요."
            delay(650) // 손잡이 도는 동안(동작 줄이기면 화면에서 바로 끝난다)
        } finally {
            _drawing.value = false
        }
    }

    private fun change(id: String, message: (Item) -> String, f: (Item, Instant) -> Item) = launchWith { r ->
        val item = items.value.firstOrNull { it.id == id } ?: return@launchWith
        val next = f(item, Clock.System.now())
        r.put(next, ::report)
        _message.value = message(next)
    }

    fun complete(id: String) = change(id, { "완료했어요: ${it.title}" }) { item, now -> item.complete(now) }

    /** 해야하는데 "이제 안 해도 돼" (완전히 끝내기). */
    fun finish(id: String) = change(id, { "이제 안 해도 돼요: ${it.title}" }) { item, now -> item.complete(now, final = true) }

    fun reopen(id: String) = change(id, { "다시 열었어요: ${it.title}" }) { item, now -> item.reopen(now) }

    fun snooze(id: String, preset: SnoozePreset) =
        change(id, { "미뤘어요: ${it.title} → ${preset.label}" }) { item, now -> item.snooze(preset.until(now), now) }

    /** 넣기 / 고치기. 성공하면 true(화면을 닫는다). */
    fun save(editingId: String?, input: ItemInput, onDone: () -> Unit) {
        val r = repo.value ?: return
        viewModelScope.launch {
            runCatching {
                val now = Clock.System.now()
                val existing = editingId?.let { id -> items.value.firstOrNull { it.id == id } }
                val item = if (existing != null) ItemFactory.edit(existing, input, now) else ItemFactory.create(r.newId(), input, now, source = "app")
                r.put(item, ::report)
                _message.value = if (existing != null) "고쳤어요: ${item.title}" else "기계에 넣었어요: ${item.title}"
                onDone()
            }.onFailure(::report)
        }
    }

    fun delete(id: String, onDone: () -> Unit) = launchWith { r ->
        val title = items.value.firstOrNull { it.id == id }?.title
        r.delete(id, ::report)
        _message.value = "지웠어요: ${title ?: ""}"
        onDone()
    }

    // ------------------------------------------------------------------ 기기 연결
    fun createPairCode() = launchWith { r ->
        _pair.value = PairUi.Creating
        try {
            _pair.value = PairUi.Showing(r.createPairCode())
        } catch (e: Throwable) {
            _pair.value = PairUi.Idle
            throw e
        }
    }

    fun resetPair() {
        _pair.value = PairUi.Idle
    }

    fun removeDevice(device: Device) = launchWith { r ->
        r.removeDevice(device.uid)
        _message.value = "${device.name} 연결을 끊었어요."
    }
}
