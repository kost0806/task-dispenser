package io.github.kost0806.taskdispenser.app.ui

import android.app.Activity
import android.app.Application
import android.os.SystemClock
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import io.github.kost0806.taskdispenser.app.data.Backend
import io.github.kost0806.taskdispenser.app.data.Device
import io.github.kost0806.taskdispenser.app.data.PairCode
import io.github.kost0806.taskdispenser.app.data.Repository
import io.github.kost0806.taskdispenser.app.data.UserMessage
import io.github.kost0806.taskdispenser.app.data.ownerCheckFailure
import io.github.kost0806.taskdispenser.app.data.signInWithGoogle
import io.github.kost0806.taskdispenser.app.ui.components.Bounce
import io.github.kost0806.taskdispenser.app.ui.components.reducedMotion
import io.github.kost0806.taskdispenser.app.widget.TdWidget
import io.github.kost0806.taskdispenser.app.widget.WidgetLink
import io.github.kost0806.taskdispenser.app.widget.WidgetMemory
import io.github.kost0806.taskdispenser.core.dispense.DrawState
import io.github.kost0806.taskdispenser.core.dispense.SnoozePreset
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemFactory
import io.github.kost0806.taskdispenser.core.model.ItemInput
import io.github.kost0806.taskdispenser.core.model.ValidationException
import kotlinx.coroutines.CancellationException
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
import kotlinx.coroutines.flow.collectLatest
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

    /** 주인인지 확인하지 못했다(보안 규칙 없음, 인터넷 끊김 등). 주인이 아니라는 뜻이 아니다. */
    data class OwnerCheckFailed(val email: String?, val reason: String) : AuthState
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

    /** 홈 화면 위젯에서 열었을 때 가야 할 곳(뽑기 탭 / 미루기 메뉴 / 넣기 화면). 화면이 받으면 지운다. */
    private val _widgetLink = MutableStateFlow<WidgetLink?>(null)
    val widgetLink: StateFlow<WidgetLink?> = _widgetLink.asStateFlow()
    fun openFromWidget(link: WidgetLink?) {
        if (link != null) _widgetLink.value = link
    }
    fun widgetLinkHandled() {
        _widgetLink.value = null
    }

    private val widgetMemory = WidgetMemory(app)

    /** 홈 화면 위젯을 다시 그린다(뽑기·할 일이 바뀐 뒤, 로그인이 바뀐 뒤). 위젯이 없으면 아무 일도 없다. */
    private fun refreshWidget() = TdWidget.refreshLater(getApplication())

    /**
     * 기계로 뽑는 중(손잡이가 돌고 캡슐이 튀는 동안). 이게 끝나야 뽑힌 캡슐을 보여 준다.
     * 다시 뽑기는 기계를 거치지 않고 카드만 바뀌어서 여기에 들지 않는다.
     */
    private val _drawing = MutableStateFlow(false)
    val drawing: StateFlow<Boolean> = _drawing.asStateFlow()

    init {
        if (auth != null && db != null) {
            viewModelScope.launch {
                // collectLatest: 확인하는 사이 로그아웃·계정 변경이 오면 진행 중인 확인을 취소한다.
                authChanges(auth).collectLatest { user ->
                    if (user == null || user.isAnonymous) {
                        _authState.value = AuthState.SignedOut
                        widgetMemory.ownerUid = null
                        refreshWidget()
                        return@collectLatest
                    }
                    resolveOwner(db, user)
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

    /** 처음 로그인이면 주인으로 적고, 아니면 주인과 같은지 본다. 확인 자체가 실패하면 그 까닭을 보여 준다. */
    private suspend fun resolveOwner(db: FirebaseFirestore, user: FirebaseUser) {
        _authState.value = AuthState.Loading
        val owner = try {
            Repository.claimOwner(db, user.uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (stillSignedIn(user)) _authState.value = AuthState.OwnerCheckFailed(user.email, ownerCheckFailure(e))
            return
        }
        // 확인하는 사이에 로그아웃했거나 계정을 바꿨으면 그 결과는 버린다.
        if (!stillSignedIn(user)) return
        _authState.value = if (owner) AuthState.Ready(user.uid, user.email) else AuthState.NotOwner(user.email)
        // 위젯은 앱이 확인한 주인 계정으로만 읽고 쓴다
        widgetMemory.ownerUid = if (owner) user.uid else null
        refreshWidget()
        if (owner) Repository(db, user.uid).cleanupPairCodes()
    }

    /** 주인 확인을 다시 해 본다 (보안 규칙을 올렸거나 인터넷이 돌아온 뒤). */
    fun retryOwnerCheck() {
        if (_authState.value !is AuthState.OwnerCheckFailed) return
        val user = auth?.currentUser ?: return
        if (db == null || user.isAnonymous) return
        viewModelScope.launch { resolveOwner(db, user) }
    }

    private fun stillSignedIn(user: FirebaseUser): Boolean = auth?.currentUser?.uid == user.uid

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
        val started = SystemClock.uptimeMillis()
        if (!reroll) _drawing.value = true
        try {
            val result = r.draw(items.value, reroll)
            if (result == null) _message.value = if (reroll) "오늘 다시 뽑기를 다 썼거나 남은 후보가 없어요." else "뽑을 캡슐이 없어요."
            else if (!reroll) holdBounce(started)
        } finally {
            if (!reroll) _drawing.value = false
            refreshWidget()
        }
    }

    /** 뽑기가 빨리 끝나도 캡슐이 튀는 걸 볼 수 있게 "뽑는 중"을 [Bounce.MIN_MS] 까지 둔다(위젯과 같다). 애니메이션을 껐으면 기다리지 않는다. */
    private suspend fun holdBounce(started: Long) {
        if (reducedMotion(getApplication())) return
        val left = Bounce.MIN_MS - (SystemClock.uptimeMillis() - started)
        if (left > 0) delay(left)
    }

    private fun change(id: String, message: (Item) -> String, f: (Item, Instant) -> Item) = launchWith { r ->
        val item = items.value.firstOrNull { it.id == id } ?: return@launchWith
        val next = f(item, Clock.System.now())
        r.put(next, ::report)
        _message.value = message(next)
        refreshWidget()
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
                refreshWidget()
                onDone()
            }.onFailure(::report)
        }
    }

    fun delete(id: String, onDone: () -> Unit) = launchWith { r ->
        val title = items.value.firstOrNull { it.id == id }?.title
        r.delete(id, ::report)
        _message.value = "지웠어요: ${title ?: ""}"
        refreshWidget()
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
