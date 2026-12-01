package io.github.kost0806.taskdispenser.core.time

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * 봇이 보내는 시각 문자열을 너그럽게 받아준다.
 *
 * 허용 형식:
 * - `2026-12-05T18:00:00+09:00`, `2026-12-05T09:00:00Z` (시간대 포함 ISO-8601, 권장)
 * - `2026-12-05T18:00`, `2026-12-05 18:00` (시간대 없음 → 기본 시간대로 해석)
 * - `2026-12-05` (날짜만 → [dateOnlyTime], 기본은 그날 23:59)
 *
 * "내일 오후 3시" 같은 자연어 해석은 봇(LLM)의 몫이다. 서버는 정해진 형식만 받는다.
 */
object FlexibleTime {
    val END_OF_DAY: LocalTime = LocalTime.of(23, 59)
    private val ISO_OUT: DateTimeFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME

    fun parse(text: String, zone: ZoneId, dateOnlyTime: LocalTime = END_OF_DAY): Instant {
        val s = text.trim()
        require(s.isNotEmpty()) { "빈 시각 문자열입니다" }

        runCatching { return OffsetDateTime.parse(s).toInstant() }
        runCatching { return Instant.parse(s) }

        val normalized = s.replace(' ', 'T')
        runCatching { return LocalDateTime.parse(normalized).atZone(zone).toInstant() }
        runCatching { return LocalDate.parse(s).atTime(dateOnlyTime).atZone(zone).toInstant() }

        throw IllegalArgumentException(
            "시각 형식을 이해하지 못했어요: '$text'. ISO-8601(예: 2026-12-05T18:00:00+09:00) 또는 YYYY-MM-DD 로 보내주세요.",
        )
    }

    fun parseOrNull(text: String?, zone: ZoneId, dateOnlyTime: LocalTime = END_OF_DAY): Instant? =
        text?.takeIf { it.isNotBlank() }?.let { parse(it, zone, dateOnlyTime) }

    fun format(instant: Instant, zone: ZoneId): String = ISO_OUT.format(instant.atZone(zone).toOffsetDateTime())

    /** DTO → 모델 변환용. 내부 저장 데이터는 항상 ISO 형식이므로 엄격하게 파싱한다. */
    fun parseStrict(text: String): Instant = try {
        OffsetDateTime.parse(text).toInstant()
    } catch (e: DateTimeParseException) {
        Instant.parse(text)
    }
}
