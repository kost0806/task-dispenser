package io.github.kost0806.taskdispenser.core.dispense

import io.github.kost0806.taskdispenser.core.model.Item
import io.github.kost0806.taskdispenser.core.time.SEOUL
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.floor
import kotlin.math.max

/** 뽑기 규칙 숫자. design/tokens/tokens.json 의 gacha 와 같다. */
data class GachaConfig(
    /** 후보 폭: 1등 점수에서 max(minBand, 1등 × bandRatio) 안. */
    val minBand: Double = 15.0,
    val bandRatio: Double = 0.1,
    /** 후보 최대 개수. */
    val maxPool: Int = 5,
    /** 다시 뽑기: 하루(서울 자정 기준) 몇 번. */
    val rerollsPerDay: Int = 2,
)

/** 뽑을 때의 후보 한 칸: id 와 그때의 확률(%). */
@Serializable
data class PoolSlot(val id: String, val odds: Int)

/**
 * 지금 뽑힌 캡슐 (Firestore users/{owner}/state/draw). 앱과 봇 웹이 같이 본다.
 * 다시 뽑기 횟수는 하루 기준이라 새로 뽑아도 [rerollDate] 가 같으면 [rerollsUsed] 가 이어진다.
 */
@Serializable
data class DrawState(
    @SerialName("item_id") val itemId: String,
    /** 뽑을 때의 후보와 확률. "왜 이렇게 나왔나요?" 에 보여 준다. */
    val pool: List<PoolSlot>,
    /** 이번 뽑기에서 이미 나왔던 것(다시 뽑기에서 뺀다). */
    val excluded: List<String> = emptyList(),
    @SerialName("drawn_at") val drawnAt: Long,
    /** 다시 뽑기를 센 날(서울, YYYY-MM-DD). */
    @SerialName("reroll_date") val rerollDate: String,
    @SerialName("rerolls_used") val rerollsUsed: Int = 0,
    /** 누가 뽑았는지: app 또는 기기 이름. */
    @SerialName("drawn_by") val drawnBy: String = "app",
)

/** 후보 한 칸(화면용): 항목, 점수, 확률(%). 이미 나온 것은 확률 0. */
data class PoolEntry(val scored: ScoredItem?, val id: String, val odds: Int)

/** 뽑기 결과. */
data class DrawOutcome(
    val state: DrawState,
    val picked: ScoredItem,
    val pool: List<PoolEntry>,
    /** 후보가 하나뿐이라 확정. */
    val fixed: Boolean,
    val rerollsLeft: Int,
)

/** 지금 뽑힌 캡슐을 확인한 결과. */
sealed interface CurrentDraw {
    /** 뽑은 게 없다(처음이거나, 끝내고 아직 안 뽑음). */
    data object None : CurrentDraw

    /** 뽑힌 캡슐이 그대로 유효하다. */
    data class Valid(val outcome: DrawOutcome) : CurrentDraw

    /**
     * 뽑힌 캡슐을 더 쓸 수 없다: 끝냈거나, 미뤘거나, 지웠거나,
     * 더 급한 일이 생겨 후보 폭 밖으로 밀려났다. 새로 뽑아야 한다(밀려났으면 알려 준다).
     */
    data class Stale(val reason: StaleReason) : CurrentDraw
}

enum class StaleReason { FINISHED, PUSHED_OUT }

/**
 * 뽑기: 점수가 비슷한 상위 할 일 중 하나를 점수에 비례한 확률로 고른다.
 * 순수 함수라 앱과 봇 웹이 같은 결과를 낸다. 무작위 값([rand], 0 이상 1 미만)은 바깥에서 넣는다.
 */
class Gacha(
    private val dispenser: Dispenser = Dispenser(),
    private val config: GachaConfig = GachaConfig(),
    private val zone: TimeZone = SEOUL,
) {
    /** 후보: 1등에서 폭 안에 드는 항목, 최대 maxPool 개. [ranked] 는 점수순이어야 한다. */
    fun pool(ranked: List<ScoredItem>): List<ScoredItem> {
        val top = ranked.firstOrNull() ?: return emptyList()
        val band = max(config.minBand, top.score * config.bandRatio)
        return ranked.filter { it.score >= top.score - band }.take(config.maxPool)
    }

    /** 점수에 비례한 확률(%). 반올림 오차는 큰 자리부터 채워 합이 100이 되게. */
    fun odds(pool: List<ScoredItem>): List<Int> {
        if (pool.isEmpty()) return emptyList()
        val total = pool.sumOf { max(it.score, 0.0001) }
        val raw = pool.map { max(it.score, 0.0001) / total * 100 }
        val base = raw.map { floor(it).toInt() }.toMutableList()
        var left = 100 - base.sum()
        raw.mapIndexed { i, r -> i to (r - floor(r)) }.sortedByDescending { it.second }.forEach { (i, _) ->
            if (left > 0) { base[i] += 1; left-- }
        }
        return base
    }

    /** 점수에 비례해서 하나 고른다. [rand] 는 0 이상 1 미만. */
    fun pick(pool: List<ScoredItem>, rand: Double): ScoredItem {
        require(pool.isNotEmpty()) { "후보가 없어요" }
        val total = pool.sumOf { max(it.score, 0.0001) }
        var cut = rand.coerceIn(0.0, 0.999999) * total
        for (s in pool) {
            cut -= max(s.score, 0.0001)
            if (cut < 0) return s
        }
        return pool.last()
    }

    fun today(now: Instant): String = now.toLocalDateTime(zone).date.toString()

    /** 오늘 남은 다시 뽑기. */
    fun rerollsLeft(state: DrawState?, now: Instant): Int {
        if (state == null || state.rerollDate != today(now)) return config.rerollsPerDay
        return (config.rerollsPerDay - state.rerollsUsed).coerceAtLeast(0)
    }

    /**
     * 새로 뽑기. 뽑을 게 없으면 null.
     * [previous] 는 직전 상태(같은 날이면 다시 뽑기 횟수를 이어 간다).
     */
    fun draw(items: Collection<Item>, now: Instant, rand: Double, previous: DrawState? = null, by: String = "app"): DrawOutcome? {
        val pool = pool(dispenser.rank(items, now))
        if (pool.isEmpty()) return null
        val picked = pick(pool, rand)
        val odds = odds(pool)
        val sameDay = previous?.rerollDate == today(now)
        val state = DrawState(
            itemId = picked.item.id,
            pool = pool.mapIndexed { i, s -> PoolSlot(s.item.id, odds[i]) },
            drawnAt = now.toEpochMilliseconds(),
            rerollDate = today(now),
            rerollsUsed = if (sameDay) previous!!.rerollsUsed else 0,
            drawnBy = by,
        )
        return outcome(state, items, now)
    }

    /**
     * 다시 뽑기: 같은 후보에서 이미 나온 것을 빼고 뽑는다. 하루 [GachaConfig.rerollsPerDay] 번.
     * 오늘 횟수를 다 썼거나 남은 후보가 없으면 null.
     */
    fun reroll(items: Collection<Item>, state: DrawState, now: Instant, rand: Double, by: String = "app"): DrawOutcome? {
        if (rerollsLeft(state, now) <= 0) return null
        val excluded = (state.excluded + state.itemId).distinct()
        val byId = dispenser.rank(items, now).associateBy { it.item.id }
        val remaining = state.pool.mapNotNull { slot -> byId[slot.id]?.takeIf { slot.id !in excluded } }
        if (remaining.isEmpty()) return null
        val picked = pick(remaining, rand)
        val usedToday = if (state.rerollDate == today(now)) state.rerollsUsed else 0
        val next = state.copy(
            itemId = picked.item.id,
            excluded = excluded,
            drawnAt = now.toEpochMilliseconds(),
            rerollDate = today(now),
            rerollsUsed = usedToday + 1,
            drawnBy = by,
        )
        return outcome(next, items, now)
    }

    /** 저장된 뽑기 상태가 아직 유효한지. */
    fun current(items: Collection<Item>, state: DrawState?, now: Instant): CurrentDraw {
        if (state == null) return CurrentDraw.None
        val item = items.firstOrNull { it.id == state.itemId } ?: return CurrentDraw.Stale(StaleReason.FINISHED)
        dispenser.score(item, now) ?: return CurrentDraw.Stale(StaleReason.FINISHED)
        // 더 급한 일이 생겨 후보 폭 밖으로 밀려났는지 (개수 제한은 보지 않아 자주 바뀌지 않게)
        val ranked = dispenser.rank(items, now)
        val top = ranked.first()
        val band = max(config.minBand, top.score * config.bandRatio)
        val mine = ranked.first { it.item.id == item.id }
        if (mine.score < top.score - band) return CurrentDraw.Stale(StaleReason.PUSHED_OUT)
        return CurrentDraw.Valid(outcome(state, items, now))
    }

    private fun outcome(state: DrawState, items: Collection<Item>, now: Instant): DrawOutcome {
        val byId = dispenser.rank(items, now).associateBy { it.item.id }
        val picked = byId.getValue(state.itemId)
        // 다시 뽑은 뒤에는 남은 후보의 확률을 다시 계산해 보여 준다. 이미 나온 것은 0.
        val live = state.pool.filter { it.id !in state.excluded }.mapNotNull { byId[it.id] }
        val liveOdds = if (state.excluded.isEmpty()) null else odds(live).let { o -> live.mapIndexed { i, s -> s.item.id to o[i] }.toMap() }
        val pool = state.pool.map { slot ->
            val odds = when {
                slot.id in state.excluded -> 0
                liveOdds != null -> liveOdds[slot.id] ?: 0
                else -> slot.odds
            }
            PoolEntry(byId[slot.id], slot.id, odds)
        }
        return DrawOutcome(state, picked, pool, fixed = state.pool.size <= 1, rerollsLeft = rerollsLeft(state, now))
    }
}
