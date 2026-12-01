package io.github.kost0806.taskdispenser.core.time

import io.github.kost0806.taskdispenser.core.model.ValidationException
import kotlinx.datetime.FixedOffsetTimeZone
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant

/**
 * 서울 시간(UTC+9). 한국은 서머타임이 없어서 고정 시차로 둔다.
 * 그래서 브라우저(JS)에서도 시간대 데이터베이스 없이 앱과 같은 결과가 나온다.
 */
val SEOUL: TimeZone = FixedOffsetTimeZone(UtcOffset(hours = 9))

/**
 * 시각 문자열을 너그럽게 받는다.
 * - `2026-12-05T18:00:00+09:00`, `2026-12-05T09:00:00Z` (시간대 포함 ISO-8601)
 * - `2026-12-05T18:00`, `2026-12-05 18:00` (시간대 없음 → 서울 시간. 봇 웹의 datetime-local 칸)
 * - `2026-12-05` (날짜만 → [dateOnlyTime], 기본은 그날 23:59)
 * "내일 오후 3시" 같은 자연어 해석은 봇(LLM)의 몫이다.
 */
object FlexibleTime {
    val END_OF_DAY = LocalTime(23, 59)
    val MORNING = LocalTime(9, 0)

    fun parse(text: String, zone: TimeZone = SEOUL, dateOnlyTime: LocalTime = END_OF_DAY, field: String = "시각"): Instant {
        val s = text.trim()
        if (s.isEmpty()) throw ValidationException("$field 칸이 비어 있어요")
        runCatching { return Instant.parse(s) }
        val normalized = s.replace(' ', 'T')
        runCatching { return LocalDateTime.parse(normalized).toInstant(zone) }
        // 초 없이 "2026-12-05T18:00" 도 위에서 받힌다. 날짜만:
        runCatching { return LocalDate.parse(s).atTime(dateOnlyTime).toInstant(zone) }
        throw ValidationException(
            "$field 형식을 이해하지 못했어요: '$text'. 2026-12-05T18:00(서울 시간) 또는 2026-12-05 처럼 써 주세요.",
        )
    }

    fun parseOrNull(text: String?, zone: TimeZone = SEOUL, dateOnlyTime: LocalTime = END_OF_DAY, field: String = "시각"): Instant? =
        text?.takeIf { it.isNotBlank() }?.let { parse(it, zone, dateOnlyTime, field) }
}
