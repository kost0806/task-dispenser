@file:OptIn(ExperimentalJsExport::class)

package io.github.kost0806.taskdispenser.core

import io.github.kost0806.taskdispenser.core.dispense.CurrentDraw
import io.github.kost0806.taskdispenser.core.dispense.Dispenser
import io.github.kost0806.taskdispenser.core.dispense.DrawState
import io.github.kost0806.taskdispenser.core.dispense.Gacha
import io.github.kost0806.taskdispenser.core.dispense.SnoozePreset
import io.github.kost0806.taskdispenser.core.dispense.StaleReason
import io.github.kost0806.taskdispenser.core.format.HumanFormat
import io.github.kost0806.taskdispenser.core.model.BulkInput
import io.github.kost0806.taskdispenser.core.model.ItemFactory
import io.github.kost0806.taskdispenser.core.model.ItemInput
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import io.github.kost0806.taskdispenser.core.model.ValidationException
import io.github.kost0806.taskdispenser.core.store.ItemDoc
import io.github.kost0806.taskdispenser.core.store.TdJson
import io.github.kost0806.taskdispenser.core.time.FlexibleTime
import io.github.kost0806.taskdispenser.core.view.CurrentView
import io.github.kost0806.taskdispenser.core.view.DrawResultView
import io.github.kost0806.taskdispenser.core.view.Views
import kotlinx.datetime.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.encodeToString

/** 봇 웹이 보내는 넣기 폼 값. 시각은 datetime-local 문자열(서울 시간). */
@Serializable
private data class FormInput(
    val kind: String = "task",
    val title: String = "",
    val priority: Int? = null,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("due_at") val dueAt: String? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: String? = null,
    val note: String? = null,
)

/**
 * 봇 웹(브라우저)에서 쓰는 규칙 함수 모음. 앱과 같은 core 코드다.
 * 주고받는 값은 Firestore 문서 JSON(ItemDoc, DrawState)과 화면용 JSON(view 패키지).
 * 검증 실패는 한국어 message 를 가진 Error 로 던진다.
 */
@JsExport
object TdCore {
    private val dispenser = Dispenser()
    private val gacha = Gacha(dispenser)

    private fun items(json: String) = TdJson.decodeFromString<List<ItemDoc>>(json).map { it.toItem() }
    private fun item(json: String) = TdJson.decodeFromString<ItemDoc>(json).toItem()
    private fun state(json: String?): DrawState? =
        json?.takeIf { it.isNotBlank() && it != "null" }?.let { TdJson.decodeFromString<DrawState>(it) }
    private fun now(ms: Double) = Instant.fromEpochMilliseconds(ms.toLong())

    /** 지금 뽑힌 캡슐 확인: {status: none|valid|stale, reason?, view?} */
    fun current(itemsJson: String, stateJson: String?, nowMs: Double): String {
        val now = now(nowMs)
        val view = when (val c = gacha.current(items(itemsJson), state(stateJson), now)) {
            CurrentDraw.None -> CurrentView("none")
            is CurrentDraw.Valid -> CurrentView("valid", view = Views.draw(c.outcome, now))
            is CurrentDraw.Stale -> CurrentView("stale", reason = if (c.reason == StaleReason.PUSHED_OUT) "pushed_out" else "finished")
        }
        return TdJson.encodeToString(CurrentView.serializer(), view)
    }

    /** 새로 뽑기 → {state, view}. 뽑을 게 없으면 null. */
    fun draw(itemsJson: String, stateJson: String?, nowMs: Double, rand: Double, by: String): String? {
        val now = now(nowMs)
        val o = gacha.draw(items(itemsJson), now, rand, state(stateJson), by) ?: return null
        return TdJson.encodeToString(DrawResultView.serializer(), DrawResultView(o.state, Views.draw(o, now)))
    }

    /** 다시 뽑기 → {state, view}. 오늘 횟수를 다 썼거나 남은 후보가 없으면 null. */
    fun reroll(itemsJson: String, stateJson: String, nowMs: Double, rand: Double, by: String): String? {
        val now = now(nowMs)
        val s = state(stateJson) ?: return null
        val o = gacha.reroll(items(itemsJson), s, now, rand, by) ?: return null
        return TdJson.encodeToString(DrawResultView.serializer(), DrawResultView(o.state, Views.draw(o, now)))
    }

    fun rerollsLeft(stateJson: String?, nowMs: Double): Int = gacha.rerollsLeft(state(stateJson), now(nowMs))

    /** 목록 표: 열린 것 먼저(점수순), 그다음 나머지. */
    fun rows(itemsJson: String, nowMs: Double): String {
        val now = now(nowMs)
        val all = items(itemsJson)
        val ranked = dispenser.rank(all, now).map { it.item }
        val rest = all.filter { a -> ranked.none { it.id == a.id } }
            .sortedWith(compareBy({ it.status.key != "open" }, { -it.priority.level }, { it.title }))
        return TdJson.encodeToString((ranked + rest).map { Views.row(it, now) })
    }

    /** 넣기 폼 → 항목 문서(JSON). 잘못된 값이면 Error(한국어). */
    fun newItem(inputJson: String, id: String, nowMs: Double, source: String): String {
        val f = TdJson.decodeFromString<FormInput>(inputJson)
        val minutes = f.estimatedMinutes?.trim()?.takeIf { it.isNotEmpty() }?.let {
            it.toIntOrNull() ?: throw ValidationException("예상 시간은 숫자(분)로 써 주세요")
        }
        val input = ItemInput(
            kind = ItemKind.fromKey(f.kind),
            title = f.title,
            priority = f.priority,
            scheduledAt = FlexibleTime.parseOrNull(f.scheduledAt, dateOnlyTime = FlexibleTime.MORNING, field = "일정"),
            dueAt = FlexibleTime.parseOrNull(f.dueAt, field = "마감"),
            estimatedMinutes = minutes,
            note = f.note,
        )
        return TdJson.encodeToString(ItemDoc.serializer(), ItemDoc.of(ItemFactory.create(id, input, now(nowMs), source)))
    }

    /**
     * JSON 으로 한 번에 넣기 → 항목 문서 목록(JSON 배열). 하나라도 틀리면 Error(몇 번째 항목인지 포함)이고 아무것도 만들지 않는다.
     * 문서 id 는 비워 두고, 웹이 Firestore 문서 id 를 채워서 쓴다.
     */
    fun newItems(text: String, nowMs: Double, source: String): String {
        val now = now(nowMs)
        val docs = BulkInput.parse(text).map { ItemDoc.of(ItemFactory.create("", it, now, source)) }
        return TdJson.encodeToString(docs)
    }

    /** JSON 칸 안내에 보여 줄 예시와 한도. */
    fun bulkExample(): String = BulkInput.EXAMPLE

    fun bulkMax(): Int = BulkInput.MAX_ITEMS

    /** 한 줄로 넣기 → 항목 문서(JSON). */
    fun capture(text: String, id: String, nowMs: Double, source: String): String =
        TdJson.encodeToString(ItemDoc.serializer(), ItemDoc.of(ItemFactory.fromCapture(id, text, now(nowMs), source)))

    /** 완료(해야하는데는 기록만 남고 계속 있다) → 항목 문서(JSON). */
    fun complete(itemJson: String, nowMs: Double): String =
        TdJson.encodeToString(ItemDoc.serializer(), ItemDoc.of(item(itemJson).complete(now(nowMs))))

    /** 미루기 → 항목 문서(JSON). */
    fun snooze(itemJson: String, presetKey: String, nowMs: Double): String {
        val now = now(nowMs)
        val preset = SnoozePreset.fromKey(presetKey) ?: throw ValidationException("미룰 시간을 골라 주세요")
        return TdJson.encodeToString(ItemDoc.serializer(), ItemDoc.of(item(itemJson).snooze(preset.until(now), now)))
    }

    fun snoozeOptions(nowMs: Double): String = TdJson.encodeToString(Views.snoozeOptions(now(nowMs)))

    fun dateTime(ms: Double, nowMs: Double): String = HumanFormat.dateTime(now(ms), now(nowMs))

    fun header(nowMs: Double): String = HumanFormat.header(now(nowMs))

    fun priorityLabel(level: Int): String = Priority.fromLevelOrDefault(level).label
}
