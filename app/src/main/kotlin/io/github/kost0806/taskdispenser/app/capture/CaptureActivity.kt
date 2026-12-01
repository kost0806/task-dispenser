package io.github.kost0806.taskdispenser.app.capture

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import io.github.kost0806.taskdispenser.app.data.Backend
import io.github.kost0806.taskdispenser.app.data.Repository
import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.model.ItemFactory
import io.github.kost0806.taskdispenser.core.model.ItemInput
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.ValidationException
import io.github.kost0806.taskdispenser.core.time.FlexibleTime
import kotlinx.datetime.Clock

/**
 * 화면 없이 받아서 넣고 닫는다. docs/API.md §4.
 * 1) 다른 앱의 공유하기(텍스트) → 한 줄로 넣기와 같은 규칙으로 분류, "확인 필요"
 * 2) io.github.kost0806.taskdispenser.action.ADD_ITEM (Tasker·단축어·온디바이스 에이전트)
 * Firestore 캐시에 바로 쓰고, 인터넷이 없으면 연결될 때 올라간다.
 */
class CaptureActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Toast.makeText(applicationContext, handle(intent), Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun handle(intent: Intent?): String {
        if (intent == null) return "받은 내용이 없어요."
        if (!Backend.isConfigured(this)) return "Firebase 설정이 아직 안 됐어요. 앱을 열어 안내를 봐 주세요."
        val user = Firebase.auth.currentUser
        if (user == null || user.isAnonymous) return "먼저 앱을 열어 구글 계정으로 들어가 주세요."

        val repo = Repository(Firebase.firestore, user.uid)
        val now = Clock.System.now()
        val item: Item = try {
            when (intent.action) {
                Intent.ACTION_SEND -> {
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
                    if (text.isEmpty()) return "공유한 글이 비어 있어요."
                    ItemFactory.fromCapture(repo.newId(), text.take(2000), now, source = "share")
                }
                ACTION_ADD_ITEM -> fromExtras(intent, repo.newId(), now)
                else -> return "모르는 요청이에요."
            }
        } catch (e: ValidationException) {
            return e.message ?: "넣지 못했어요."
        }
        val app = applicationContext
        repo.put(item) { Toast.makeText(app, "넣지 못했어요. 앱을 열어 로그인 상태를 확인해 주세요.", Toast.LENGTH_LONG).show() }
        return "기계에 넣었어요: ${item.title}"
    }

    private fun fromExtras(intent: Intent, id: String, now: kotlinx.datetime.Instant): Item {
        val source = intent.getStringExtra("source")?.trim()?.take(40)?.ifEmpty { null } ?: "intent"
        val title = intent.getStringExtra("title")?.trim().orEmpty()
        if (title.isEmpty()) {
            val text = intent.getStringExtra("text")?.trim().orEmpty()
            if (text.isEmpty()) throw ValidationException("title 이나 text 중 하나는 있어야 해요.")
            return ItemFactory.fromCapture(id, text, now, source)
        }
        val priority = if (intent.hasExtra("priority")) intent.intOrString("priority") else null
        val minutes = if (intent.hasExtra("estimated_minutes")) intent.intOrString("estimated_minutes") else null
        return ItemFactory.create(
            id,
            ItemInput(
                kind = ItemKind.fromKey(intent.getStringExtra("kind")),
                title = title,
                priority = priority,
                scheduledAt = FlexibleTime.parseOrNull(intent.getStringExtra("scheduled_at"), field = "일정"),
                dueAt = FlexibleTime.parseOrNull(intent.getStringExtra("due_at"), field = "마감"),
                estimatedMinutes = minutes,
                note = intent.getStringExtra("note"),
            ),
            now,
            source = source,
        )
    }

    /** --ei 로 오든 --es 로 오든 받는다. 타입을 모르고 꺼내야 해서 Bundle.get 을 쓴다. */
    @Suppress("DEPRECATION")
    private fun Intent.intOrString(key: String): Int? {
        val v = extras?.get(key)
        return when (v) {
            is Int -> v
            is Long -> v.toInt()
            is String -> v.trim().toIntOrNull() ?: throw ValidationException("$key 는 숫자여야 해요: '$v'")
            else -> null
        }
    }

    companion object {
        const val ACTION_ADD_ITEM = "io.github.kost0806.taskdispenser.action.ADD_ITEM"
    }
}
