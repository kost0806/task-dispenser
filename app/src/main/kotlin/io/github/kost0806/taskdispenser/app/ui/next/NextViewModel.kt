package io.github.kost0806.taskdispenser.app.ui.next

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.kost0806.taskdispenser.app.TaskDispenserApp
import io.github.kost0806.taskdispenser.app.data.ItemRepository
import io.github.kost0806.taskdispenser.core.dispense.Dispenser
import io.github.kost0806.taskdispenser.core.dispense.ScoredItem
import io.github.kost0806.taskdispenser.core.model.Item
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

data class NextUiState(
    val loading: Boolean = true,
    /** 지금 할 일 (배출 1순위). */
    val current: ScoredItem? = null,
    /** 그 다음 대기열. */
    val queue: List<ScoredItem> = emptyList(),
    /** 아직 시각이 안 된 일정. */
    val upcoming: List<Item> = emptyList(),
    val skippedCount: Int = 0,
    /** 봇/공유로 들어와서 확인이 필요한 항목 수. */
    val reviewCount: Int = 0,
    val now: Instant = Instant.now(),
)

class NextViewModel(
    private val repository: ItemRepository,
    private val dispenser: Dispenser,
    val zone: ZoneId,
) : ViewModel() {

    /** "다음 거" 로 넘긴 항목. 앱을 다시 켜면 초기화된다(영구 미루기는 snooze). */
    private val skipped = MutableStateFlow<Set<String>>(emptySet())

    /** 시간이 흐르면 점수(마감 임박, 일정 도래)가 바뀌므로 30초마다 다시 계산. */
    private val ticker = flow {
        while (true) {
            emit(repository.now())
            delay(30_000)
        }
    }

    val state: StateFlow<NextUiState> = combine(repository.items, skipped, ticker) { items, skip, now ->
        val ranked = dispenser.rank(items, now, skip)
        NextUiState(
            loading = false,
            current = ranked.firstOrNull(),
            queue = ranked.drop(1).take(3),
            upcoming = dispenser.upcoming(items, now).take(3),
            skippedCount = skip.size,
            reviewCount = items.count { it.isActive && it.needsReview },
            now = now,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NextUiState())

    fun complete(item: Item, final: Boolean = false) {
        viewModelScope.launch { repository.complete(item.id, final) }
    }

    fun snooze(item: Item, option: SnoozeOption) {
        viewModelScope.launch { repository.snoozeUntil(item.id, option.until(repository.now(), zone)) }
    }

    fun skip(item: Item) = skipped.update { it + item.id }

    fun resetSkips() {
        skipped.value = emptySet()
    }

    fun drop(item: Item) {
        viewModelScope.launch { repository.drop(item.id) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as TaskDispenserApp).container
                NextViewModel(container.repository, container.dispenser, container.zone)
            }
        }
    }
}

enum class SnoozeOption(val label: String) {
    MIN_30("30분 뒤"),
    HOURS_2("2시간 뒤"),
    TONIGHT("오늘 저녁 7시"),
    TOMORROW("내일 아침 9시"),
    ;

    fun until(now: Instant, zone: ZoneId): Instant = when (this) {
        MIN_30 -> now.plus(Duration.ofMinutes(30))
        HOURS_2 -> now.plus(Duration.ofHours(2))
        TONIGHT -> {
            val tonight = now.atZone(zone).toLocalDate().atTime(LocalTime.of(19, 0)).atZone(zone).toInstant()
            if (tonight.isAfter(now)) tonight else tonight.plus(Duration.ofDays(1))
        }
        TOMORROW -> now.atZone(zone).toLocalDate().plusDays(1).atTime(LocalTime.of(9, 0)).atZone(zone).toInstant()
    }
}
