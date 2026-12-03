package io.github.kost0806.taskdispenser.app.widget

import android.content.Context
import android.content.SharedPreferences
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.store.ItemDoc
import io.github.kost0806.taskdispenser.core.store.TdJson
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/**
 * 위젯이 잠깐 기억하는 것: 뽑는 중, 뽑지 못한 때, 위젯에서 끝낸 캡슐(되돌리기용), 주인 계정.
 * 위젯이 여러 개여도 같은 값을 보도록 앱 전체에 하나(SharedPreferences)다.
 */
class WidgetMemory(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun snapshot(): WidgetMemo = WidgetMemo(
        drawingSince = prefs.long(DRAWING_SINCE),
        failedAt = prefs.long(FAILED_AT),
        done = prefs.getString(DONE_ID, null)?.let { id ->
            DoneMemo(id, prefs.getString(DONE_TITLE, null).orEmpty(), prefs.getLong(DONE_AT, 0))
        },
    )

    /** 바뀔 때마다 새 값. 처음에 지금 값을 한 번 낸다. */
    fun changes(): Flow<WidgetMemo> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(snapshot()) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(snapshot())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate()

    fun startDrawing(now: Long) {
        prefs.edit().putLong(DRAWING_SINCE, now).remove(FAILED_AT).commit()
    }

    /** 뽑기가 끝났다. [failedAt] 이 있으면 인터넷이 없어 뽑지 못한 것. 새로 뽑았으면 끝낸 직후 상태도 지운다. */
    fun endDrawing(failedAt: Long?) {
        prefs.edit().remove(DRAWING_SINCE).apply {
            if (failedAt != null) putLong(FAILED_AT, failedAt) else remove(FAILED_AT).clearDone()
        }.commit()
    }

    /** 위젯에서 끝냈다. [before] 는 끝내기 전 항목(되돌리기에 쓴다). */
    fun rememberDone(before: Item, now: Long) {
        prefs.edit()
            .putString(DONE_ID, before.id)
            .putString(DONE_TITLE, before.title)
            .putLong(DONE_AT, now)
            .putString(DONE_BEFORE, TdJson.encodeToString(ItemDoc.serializer(), ItemDoc.of(before)))
            .remove(FAILED_AT)
            .commit()
    }

    /** 되돌릴 항목(끝내기 전 모습)을 꺼내고 잊는다. 없거나 시간이 지났으면 null. */
    fun takeDone(now: Long): Item? {
        val at = prefs.getLong(DONE_AT, 0)
        val json = prefs.getString(DONE_BEFORE, null)
        prefs.edit().clearDone().commit()
        if (json == null || now - at !in 0 until WidgetModels.DONE_FOR.inWholeMilliseconds) return null
        return runCatching { TdJson.decodeFromString(ItemDoc.serializer(), json).toItem() }.getOrNull()
    }

    /** 앱에서 주인으로 확인된 계정. 위젯은 이 계정으로 로그인돼 있을 때만 읽고 쓴다. */
    var ownerUid: String?
        get() = prefs.getString(OWNER_UID, null)
        set(value) {
            prefs.edit().apply { if (value != null) putString(OWNER_UID, value) else remove(OWNER_UID) }.commit()
        }

    private fun SharedPreferences.long(key: String): Long? = if (contains(key)) getLong(key, 0) else null

    private fun SharedPreferences.Editor.clearDone(): SharedPreferences.Editor =
        remove(DONE_ID).remove(DONE_TITLE).remove(DONE_AT).remove(DONE_BEFORE)

    private companion object {
        const val NAME = "td_widget"
        const val DRAWING_SINCE = "drawing_since"
        const val FAILED_AT = "failed_at"
        const val DONE_ID = "done_id"
        const val DONE_TITLE = "done_title"
        const val DONE_AT = "done_at"
        const val DONE_BEFORE = "done_before"
        const val OWNER_UID = "owner_uid"
    }
}
