package io.github.kost0806.taskdispenser.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import io.github.kost0806.taskdispenser.app.MainActivity
import io.github.kost0806.taskdispenser.core.time.SEOUL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration

/**
 * 홈 화면 위젯: 앱을 열지 않고 뽑고, 끝내고, 다시 뽑는다. 시안: design 의 "시안/홈 화면 위젯".
 * 크기는 실제 크기(SizeMode.Exact)를 보고 4×2·2×2·4×1 배치 중 하나를 고른다(WidgetSize.of).
 */
class TdWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val source = WidgetSource(context)
        val repo = source.repository()
        coroutineScope {
            // 세션이 살아 있는 동안 Firestore·위젯 기억이 바뀌면 바로 다시 그린다. 첫 값(캐시)을 기다렸다가 그린다.
            val models = source.models(repo).stateIn(this)
            provideContent {
                val model by models.collectAsState()
                WidgetContent(model)
            }
        }
    }

    companion object {
        /** 놓인 위젯을 모두 다시 그린다. 앱에서 뽑기·할 일을 바꿨을 때, 위젯에서 누른 뒤, 자정에. */
        suspend fun refresh(context: Context) {
            runCatching { TdWidget().updateAll(context.applicationContext) }
        }

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        /** 기다리지 않고 다시 그리기(앱 화면에서). */
        fun refreshLater(context: Context) {
            val app = context.applicationContext
            scope.launch { refresh(app) }
        }
    }
}

/** 시스템이 위젯을 놓고·지우고·30분마다 부를 때. 서울 자정 알람도 여기서 맞춘다. */
class TdWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TdWidget()

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        Midnight.schedule(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        Midnight.schedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        Midnight.cancel(context)
    }
}

/**
 * 서울 자정에 다시 그리기: "오늘/내일" 글자를 고치고 다시 뽑기를 2번으로 채운다.
 * 정확한 알람(권한 필요)이 아니라 느슨한 알람이라 몇 분 늦을 수 있다. 기기를 껐다 켜면 30분마다 부를 때 다시 맞춘다.
 */
object Midnight {
    private const val ACTION = "io.github.kost0806.taskdispenser.widget.MIDNIGHT"

    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val today = Clock.System.now().toLocalDateTime(SEOUL).date
        val next = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(SEOUL).toEpochMilliseconds() + 60_000
        alarms.set(AlarmManager.RTC, next, pending(context))
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pending(context))
    }

    private fun pending(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, MidnightReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    class MidnightReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != ACTION) return
            refreshWidgets(context) { schedule(context) }
        }
    }
}

/**
 * 위젯에서 끝낸 뒤 "끝냈어요"가 끝날 때 다시 그려 뽑기 전으로 돌린다.
 * 위젯 세션은 45초쯤 뒤에 닫히고, 닫힌 뒤에는 시간이 지나도 마지막 그림이 그대로 남는다. 세션이 살아 있으면 세션이 먼저 바꾸고
 * (WidgetSource.models), 이 알람은 세션이 닫혔을 때를 맡는다. 그 사이에 다시 뽑거나 되돌렸으면 한 번 더 그릴 뿐이다.
 * 정확한 알람(권한 필요)이 아니라 느슨한 알람이라 몇 초 늦을 수 있다. 화면이 꺼져 있으면 켜질 때 온다.
 */
object DoneTimer {
    private const val ACTION = "io.github.kost0806.taskdispenser.widget.DONE_OVER"

    fun schedule(context: Context, after: Duration) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        alarms.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + after.inWholeMilliseconds, pending(context))
    }

    private fun pending(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, DoneTimerReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    class DoneTimerReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != ACTION) return
            refreshWidgets(context)
        }
    }
}

/** 방송을 받고 위젯을 다시 그린다. 다 그릴 때까지 수신기를 붙잡아 둔다(goAsync). */
private fun BroadcastReceiver.refreshWidgets(context: Context, then: () -> Unit = {}) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.Default).launch {
        try {
            TdWidget.refresh(context)
            then()
        } finally {
            pending.finish()
        }
    }
}

// ------------------------------------------------------------------ 위젯에서 누르는 것

/** 돌려서 뽑기 / 다시 뽑기([REROLL] = true). */
class DrawAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WidgetWork(context).draw(reroll = parameters[REROLL] ?: false)
    }

    companion object {
        val REROLL = ActionParameters.Key<Boolean>("reroll")
    }
}

/** 완료 ([ITEM] = 뽑힌 캡슐 id). */
class CompleteAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[ITEM] ?: return
        WidgetWork(context).complete(id)
    }

    companion object {
        val ITEM = ActionParameters.Key<String>("item")
    }
}

/** 되돌리기 (위젯에서 끝낸 것, 30초 안). */
class UndoAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WidgetWork(context).undo()
    }
}

/** 누를 수 없는 버튼(뽑는 중)의 누름을 받아서 아무것도 하지 않는다. 위젯 바탕(앱 열기)까지 내려가지 않게. */
class IgnoreAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) = Unit
}

/** 위젯에서 앱을 여는 곳. 버튼이 아닌 곳(바탕·캡슐·제목) → 뽑기 탭, 미루기 → 뽑기 탭에서 미루기 메뉴, 캡슐 넣기 → 넣기 화면. */
enum class WidgetLink {
    NOW, SNOOZE, ADD;

    fun intent(context: Context): Intent = Intent(context, MainActivity::class.java)
        .setAction(Intent.ACTION_VIEW)
        // PendingIntent 가 서로 덮어쓰지 않게 곳마다 다른 주소
        .setData(Uri.parse("taskdispenser://widget/${name.lowercase()}"))
        .putExtra(EXTRA, name)
        // 앱이 이미 떠 있으면 새로 쌓지 않고 그 화면이 받는다(onNewIntent)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    companion object {
        private const val EXTRA = "io.github.kost0806.taskdispenser.widget.LINK"

        fun from(intent: Intent?): WidgetLink? = intent?.getStringExtra(EXTRA)?.let { v -> entries.firstOrNull { it.name == v } }
    }
}
