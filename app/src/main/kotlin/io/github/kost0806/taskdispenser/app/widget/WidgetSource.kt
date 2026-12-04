package io.github.kost0806.taskdispenser.app.widget

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.firestore
import io.github.kost0806.taskdispenser.app.data.Backend
import io.github.kost0806.taskdispenser.app.data.Repository
import io.github.kost0806.taskdispenser.app.ui.components.reducedMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.Clock
import java.io.IOException

/**
 * 위젯이 읽고 쓰는 곳. 앱과 같은 Firestore·같은 core 규칙(Gacha)을 쓴다.
 * 읽기는 Firestore 오프라인 캐시로도 되고, 뽑기(트랜잭션)만 인터넷이 있어야 한다.
 */
class WidgetSource(private val context: Context) {
    private val memory = WidgetMemory(context)

    /**
     * 주인 계정의 저장소. Firebase 설정이 없거나, 로그인하지 않았거나, 주인이 아니면 null(위젯은 "로그인이 필요해요").
     * 주인 확인은 앱이 해 두고(WidgetMemory.ownerUid), 앱을 아직 안 열었으면(업데이트 직후) 주인 문서를 한 번 읽는다.
     */
    suspend fun repository(): Repository? {
        if (!Backend.isConfigured(context)) return null
        val user = Firebase.auth.currentUser?.takeUnless { it.isAnonymous } ?: return null
        val db = Firebase.firestore
        if (memory.ownerUid != user.uid) {
            val owner = runCatching {
                withTimeout(OWNER_CHECK_MS) { db.collection("config").document("owner").get().await().getString("uid") }
            }.getOrNull()
            if (owner != user.uid) return null
            memory.ownerUid = user.uid
        }
        return Repository(db, user.uid)
    }

    /**
     * 위젯이 그릴 값. 항목·뽑기 상태·위젯 기억이 바뀔 때마다 새로 낸다. 읽기가 거절되면 로그인 안내.
     * 누른 뒤 잠깐 보여 주는 상태(끝냈어요 등)는 끝나는 때([WidgetModel.until])에 한 번 더 낸다. 세션이 그때까지 살아 있을 때 얘기고,
     * 세션이 먼저 닫히면(시스템이 45초쯤 뒤에 닫는다) [DoneTimer] 알람이 다시 그린다.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun models(repo: Repository?): Flow<WidgetModel> {
        if (repo == null) return flowOf(WidgetModels.signedOut)
        return combine(repo.items(), repo.drawState(), memory.changes()) { items, state, memo -> Triple(items, state, memo) }
            .transformLatest { (items, state, memo) ->
                while (true) {
                    val model = WidgetModels.build(items, state, memo, Clock.System.now())
                    emit(model)
                    val until = model.until ?: break
                    delay(until - Clock.System.now())
                }
            }
            .catch { emit(WidgetModels.signedOut) }
    }

    /** 지금 인터넷에 닿는지(검증된 연결). 뽑기 전에 보고, 없으면 바로 "뽑지 못했어요". */
    fun online(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return true
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private companion object {
        const val OWNER_CHECK_MS = 5_000L
    }
}

/** 위젯에서 바로 하는 일: 뽑기·다시 뽑기·완료·되돌리기. 하고 나면 위젯을 다시 그린다. */
class WidgetWork(private val context: Context) {
    private val memory = WidgetMemory(context)
    private val source = WidgetSource(context)

    suspend fun draw(reroll: Boolean) {
        val repo = source.repository() ?: return TdWidget.refresh(context)
        if (!source.online()) {
            memory.endDrawing(failedAt = System.currentTimeMillis())
            return TdWidget.refresh(context)
        }
        val started = System.currentTimeMillis()
        memory.startDrawing(started)
        TdWidget.refresh(context)
        val failed = try {
            withTimeout(DRAW_MS) { repo.draw(repo.items().first(), reroll) }
            false
        } catch (e: TimeoutCancellationException) {
            true
        } catch (e: CancellationException) {
            memory.endDrawing(failedAt = null)
            throw e
        } catch (e: Exception) {
            e.isNetwork()
        }
        holdBounce(started)
        memory.endDrawing(failedAt = if (failed) System.currentTimeMillis() else null)
        TdWidget.refresh(context)
    }

    /** 완료. 오프라인이어도 캐시에 바로 쓰이고 연결되면 올라간다(앱과 같다). 끝내기 전 모습을 기억해 되돌리기에 쓴다. */
    suspend fun complete(itemId: String) {
        val repo = source.repository() ?: return TdWidget.refresh(context)
        val items = withTimeoutOrNull(READ_MS) { repo.items().first() } ?: return TdWidget.refresh(context)
        val item = items.firstOrNull { it.id == itemId && it.isActive } ?: return TdWidget.refresh(context)
        val now = Clock.System.now()
        memory.rememberDone(item, now.toEpochMilliseconds())
        repo.put(item.complete(now)) { /* 거절되면 다음에 그릴 때 원래 모습이 보인다 */ }
        DoneTimer.schedule(context, WidgetModels.DONE_FOR)
        TdWidget.refresh(context)
    }

    /** 위젯에서 끝낸 것을 되돌린다(30초 안). 끝내기 전 모습 그대로 다시 쓴다. */
    suspend fun undo() {
        val repo = source.repository() ?: return TdWidget.refresh(context)
        val before = memory.takeDone(System.currentTimeMillis()) ?: return TdWidget.refresh(context)
        repo.put(before.copy(updatedAt = Clock.System.now())) { }
        TdWidget.refresh(context)
    }

    /** 뽑기가 빨리 끝나도 캡슐이 튀는 걸 볼 수 있게 "뽑는 중"을 [MIN_BOUNCE_MS] 까지 둔다. 애니메이션을 껐으면 기다리지 않는다. */
    private suspend fun holdBounce(started: Long) {
        if (reducedMotion(context)) return
        val left = MIN_BOUNCE_MS - (System.currentTimeMillis() - started)
        if (left > 0) delay(left)
    }

    private fun Exception.isNetwork(): Boolean {
        val code = (this as? FirebaseFirestoreException)?.code
        return this is IOException || code == FirebaseFirestoreException.Code.UNAVAILABLE || code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
    }

    private companion object {
        // 위젯 버튼은 방송 수신기(goAsync) 안에서 돈다. 시스템 제한(10초)보다 짧게 기다리고, 넘으면 "뽑지 못했어요".
        const val DRAW_MS = 8_000L

        /** 뽑는 중(캡슐이 튀는 모습)을 적어도 이만큼 보여 준다. 튀는 한 바퀴(0.56초)가 두 번 넘게 돈다. */
        const val MIN_BOUNCE_MS = 1_200L

        const val READ_MS = 5_000L
    }
}
