package io.github.kost0806.taskdispenser.app.capture

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import io.github.kost0806.taskdispenser.app.TaskDispenserApp
import io.github.kost0806.taskdispenser.core.api.CreateItemRequest
import io.github.kost0806.taskdispenser.core.api.ItemCommands
import io.github.kost0806.taskdispenser.core.model.ItemKind
import kotlinx.coroutines.launch

/**
 * 화면 없이 항목을 받아 넣고 바로 닫히는 액티비티 (온디바이스 입력 API).
 *
 * 1) 공유하기 (ACTION_SEND, text/plain): 텍스트를 자동 분류해서 넣는다.
 *
 * 2) 명시적 액션 [ACTION_ADD_ITEM] — Tasker, 단축어, 온디바이스 에이전트용:
 * ```
 * adb shell am start -a io.github.kost0806.taskdispenser.action.ADD_ITEM \
 *   --es title "보고서 제출" --es kind task --ei priority 2 --es due_at 2026-12-05T18:00:00+09:00
 * ```
 *  - `title` 이 없으면 `text` 를 자동 분류(공유하기와 동일)
 *  - extras: title, text, kind(task|should_do), priority(1~4), due_at, scheduled_at, note, estimated_minutes, source
 */
class CaptureActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val incoming = intent
        lifecycleScope.launch {
            val message = try {
                handle(incoming)
            } catch (e: Exception) {
                "추가하지 못했어요: ${e.message}"
            }
            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private suspend fun handle(intent: Intent): String {
        val container = (application as TaskDispenserApp).container
        val repo = container.repository
        return when (intent.action) {
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }
                    ?: throw IllegalArgumentException("공유된 텍스트가 없어요")
                val item = repo.capture(text, source = "share")
                "📥 넣었어요: ${item.title}"
            }
            ACTION_ADD_ITEM -> {
                val source = intent.getStringExtra(EXTRA_SOURCE)?.takeIf { it.isNotBlank() } ?: "intent"
                val title = intent.getStringExtra(EXTRA_TITLE)
                if (title.isNullOrBlank()) {
                    val text = intent.getStringExtra(EXTRA_TEXT)?.takeIf { it.isNotBlank() }
                        ?: throw IllegalArgumentException("title 또는 text 가 필요해요")
                    "📥 넣었어요: ${repo.capture(text, source).title}"
                } else {
                    val req = CreateItemRequest(
                        title = title,
                        kind = if (intent.getStringExtra(EXTRA_KIND) == "should_do") ItemKind.SHOULD_DO else ItemKind.TASK,
                        priority = intent.getIntExtra(EXTRA_PRIORITY, 3),
                        dueAt = intent.getStringExtra(EXTRA_DUE_AT),
                        scheduledAt = intent.getStringExtra(EXTRA_SCHEDULED_AT),
                        note = intent.getStringExtra(EXTRA_NOTE),
                        estimatedMinutes = intent.getIntExtra(EXTRA_ESTIMATED_MINUTES, 0).takeIf { it > 0 },
                    )
                    val item = ItemCommands.create(req, repo.now(), container.zone, source)
                    repo.insert(item)
                    "✅ 넣었어요: ${ItemCommands.summarize(item, container.zone)}"
                }
            }
            else -> throw IllegalArgumentException("지원하지 않는 요청: ${intent.action}")
        }
    }

    companion object {
        const val ACTION_ADD_ITEM = "io.github.kost0806.taskdispenser.action.ADD_ITEM"
        const val EXTRA_TITLE = "title"
        const val EXTRA_TEXT = "text"
        const val EXTRA_KIND = "kind"
        const val EXTRA_PRIORITY = "priority"
        const val EXTRA_DUE_AT = "due_at"
        const val EXTRA_SCHEDULED_AT = "scheduled_at"
        const val EXTRA_NOTE = "note"
        const val EXTRA_ESTIMATED_MINUTES = "estimated_minutes"
        const val EXTRA_SOURCE = "source"
    }
}
