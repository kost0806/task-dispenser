package io.github.kost0806.taskdispenser.core.capture

import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority

/**
 * 자연어 한 줄("아 운동해야 하는데")을 대충 분류한다.
 *
 * 봇이 구조화된 필드(add_task / add_should_do)를 못 쓰고 텍스트만 던지는 경우,
 * 또는 휴대폰 공유하기로 텍스트가 들어온 경우에 쓴다. 정교한 해석은 하지 않고,
 * 결과 항목에는 `needsReview = true`를 붙여서 사람이 앱에서 한 번 확인하도록 한다.
 */
object QuickCapture {
    data class Result(val kind: ItemKind, val title: String, val priority: Priority)

    private val shouldDoPatterns = listOf(
        // "~야 하는데" 계열: 해야/읽어야/가야/먹어야 ... 모두 "야"로 끝나는 연결어미를 쓴다.
        Regex("""야\s*(하|되|돼)\s*는데"""), // 운동해야 하는데, 읽어야 되는데
        Regex("""야\s*(하|되|돼)\s*(나|지)"""), // 해야 하나, 가야 되지
        Regex("""야\s*(할|될)\s*(텐데|것\s*같)"""), // 가야 할 텐데, 해야 될 것 같은데
        Regex("""야\s*겠"""), // 해야겠다, 자야겠다
        Regex("""야지"""), // 해야지
        Regex("""고\s*싶(다|은데|네|어|긴)"""), // 하고 싶다, 배우고 싶은데
        Regex("""하면\s*좋겠"""),
    )

    private val urgentPatterns = listOf(
        Regex("""(^|[\s\[(])급(?=$|[\s\])]|하|함|히)"""), // "급 보고서", "[급]", "급하게" (단 "월급"은 제외)
        Regex("""긴급"""),
        Regex("""ASAP""", RegexOption.IGNORE_CASE),
        Regex("""!!"""),
    )
    private val importantPatterns = listOf(Regex("""중요"""), Regex("""꼭"""))
    private val somedayPatterns = listOf(Regex("""언젠가"""), Regex("""나중에"""), Regex("""시간\s*(나면|날\s*때)"""))

    private val leadingInterjection = Regex("""^(아+|하+|음+|어+|에휴|아이고|흠+)[\s.~!…,]+""")
    private val trailingNoise = Regex("""[\s.~…!?ㅠㅜㅋㅎ]+$""")

    fun classify(text: String): Result {
        val raw = text.trim()
        require(raw.isNotEmpty()) { "빈 텍스트입니다" }

        val kind = if (shouldDoPatterns.any { it.containsMatchIn(raw) }) ItemKind.SHOULD_DO else ItemKind.TASK
        val priority = when {
            urgentPatterns.any { it.containsMatchIn(raw) } -> Priority.TOP
            importantPatterns.any { it.containsMatchIn(raw) } -> Priority.HIGH
            somedayPatterns.any { it.containsMatchIn(raw) } -> Priority.SOMEDAY
            else -> Priority.DEFAULT
        }
        val title = raw
            .replace(leadingInterjection, "")
            .replace(trailingNoise, "")
            .ifBlank { raw }
        return Result(kind, title, priority)
    }
}
