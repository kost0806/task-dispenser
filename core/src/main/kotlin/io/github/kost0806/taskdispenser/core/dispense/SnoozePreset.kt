package io.github.kost0806.taskdispenser.core.dispense

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** 미루기 버튼 프리셋. 앱과 웹 화면이 같은 선택지를 쓴다. */
enum class SnoozePreset(val key: String, val label: String) {
    MIN_30("30m", "30분 뒤"),
    HOURS_2("2h", "2시간 뒤"),
    TONIGHT("tonight", "오늘 저녁 7시"),
    TOMORROW("tomorrow", "내일 아침 9시"),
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

    companion object {
        fun fromKey(key: String?): SnoozePreset? = entries.firstOrNull { it.key == key }
    }
}
