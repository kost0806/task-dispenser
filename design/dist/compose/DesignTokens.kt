// 지금 뭐해? 디자인 토큰 — tokens/tokens.json 에서 생성됨. 직접 고치지 말고 npm run tokens 로 다시 만드세요.
// 앱으로 옮길 때 이 파일을 app/src/main/kotlin/.../app/ui/theme/ 에 복사한다.
package io.github.kost0806.taskdispenser.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** 테마별 색. 이름은 CSS 변수 --td-<name> 과 1:1 대응. */
data class TdPalette(
    val bg: Color,
    val surface: Color,
    val surfaceSunken: Color,
    val line: Color,
    val lineStrong: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val inkInverse: Color,
    val focus: Color,
    val success: Color,
    val danger: Color,
    val review: Color,
    val grade1: Color,
    val grade2: Color,
    val grade3: Color,
    val grade4: Color,
    val grade5: Color,
    val grade1Ink: Color,
    val grade2Ink: Color,
    val grade3Ink: Color,
    val grade4Ink: Color,
    val grade5Ink: Color,
    val onGrade1: Color,
    val onGrade2: Color,
    val onGrade3: Color,
    val onGrade4: Color,
    val onGrade5: Color,
    val heat1: Color,
    val heat2: Color,
    val heat3: Color,
    val heat4: Color,
    val heat5: Color,
    val heat1Ink: Color,
    val heat2Ink: Color,
    val heat3Ink: Color,
    val heat4Ink: Color,
    val heat5Ink: Color,
    val onHeat1: Color,
    val onHeat2: Color,
    val onHeat3: Color,
    val onHeat4: Color,
    val onHeat5: Color,
    val capsuleClear: Color,
    val starOff: Color,
    val slip: Color,
    val machine: Color,
    val onMachine: Color,
    val machineGlass: Color,
) {
    /** 우선순위 1~5 의 캡슐 색. 지금 팔레트: grade (tokens.json 의 priority.palette). */
    fun prio(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> grade1; 2 -> grade2; 3 -> grade3; 4 -> grade4; else -> grade5
    }

    /** 우선순위 1~5 를 글자·별로 쓸 때의 색. */
    fun prioInk(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> grade1Ink; 2 -> grade2Ink; 3 -> grade3Ink; 4 -> grade4Ink; else -> grade5Ink
    }

    /** 캡슐 색 채움 위 글자색. */
    fun onPrio(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> onGrade1; 2 -> onGrade2; 3 -> onGrade3; 4 -> onGrade4; else -> onGrade5
    }
}

object TdColors {
    val light = TdPalette(
        bg = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        surfaceSunken = Color(0xFFF1F3F6),
        line = Color(0xFFD6D9E0),
        lineStrong = Color(0xFF808692),
        ink = Color(0xFF15171C),
        inkMuted = Color(0xFF565C68),
        inkSubtle = Color(0xFF7C828E),
        inkInverse = Color(0xFFFFFFFF),
        focus = Color(0xFF15171C),
        success = Color(0xFF15171C),
        danger = Color(0xFFC0352B),
        review = Color(0xFF565C68),
        grade1 = Color(0xFFA3ABB8),
        grade2 = Color(0xFF34A867),
        grade3 = Color(0xFF2F6FE4),
        grade4 = Color(0xFF8B4FE0),
        grade5 = Color(0xFFF2A20C),
        grade1Ink = Color(0xFF59606E),
        grade2Ink = Color(0xFF1D7A45),
        grade3Ink = Color(0xFF2459C7),
        grade4Ink = Color(0xFF6E35C2),
        grade5Ink = Color(0xFF8F5400),
        onGrade1 = Color(0xFF15171C),
        onGrade2 = Color(0xFF15171C),
        onGrade3 = Color(0xFFFFFFFF),
        onGrade4 = Color(0xFFFFFFFF),
        onGrade5 = Color(0xFF15171C),
        heat1 = Color(0xFFAEB4C0),
        heat2 = Color(0xFFE6C14E),
        heat3 = Color(0xFFF0923A),
        heat4 = Color(0xFFE15A2D),
        heat5 = Color(0xFFC81E3C),
        heat1Ink = Color(0xFF5B6270),
        heat2Ink = Color(0xFF806300),
        heat3Ink = Color(0xFFA24F08),
        heat4Ink = Color(0xFFB13A14),
        heat5Ink = Color(0xFFA8152F),
        onHeat1 = Color(0xFF15171C),
        onHeat2 = Color(0xFF15171C),
        onHeat3 = Color(0xFF15171C),
        onHeat4 = Color(0xFF15171C),
        onHeat5 = Color(0xFFFFFFFF),
        capsuleClear = Color(0xFFF7F8FA),
        starOff = Color(0xFFE2E5EA),
        slip = Color(0xFFFFFFFF),
        machine = Color(0xFF1E222B),
        onMachine = Color(0xFFF3F4F6),
        machineGlass = Color(0xFFE6EDF6),
    )

    val dark = TdPalette(
        bg = Color(0xFF111317),
        surface = Color(0xFF111317),
        surfaceSunken = Color(0xFF1E2129),
        line = Color(0xFF2A2E37),
        lineStrong = Color(0xFF6A717E),
        ink = Color(0xFFECEEF2),
        inkMuted = Color(0xFFA3A9B5),
        inkSubtle = Color(0xFF737985),
        inkInverse = Color(0xFF15171C),
        focus = Color(0xFFECEEF2),
        success = Color(0xFFECEEF2),
        danger = Color(0xFFFF6B5E),
        review = Color(0xFFA3A9B5),
        grade1 = Color(0xFF7E8696),
        grade2 = Color(0xFF3DBE76),
        grade3 = Color(0xFF5B8FF5),
        grade4 = Color(0xFFA673F5),
        grade5 = Color(0xFFF6B23A),
        grade1Ink = Color(0xFFAEB5C2),
        grade2Ink = Color(0xFF63D893),
        grade3Ink = Color(0xFF8DB2FF),
        grade4Ink = Color(0xFFC4A2FF),
        grade5Ink = Color(0xFFFFC761),
        onGrade1 = Color(0xFF15171C),
        onGrade2 = Color(0xFF15171C),
        onGrade3 = Color(0xFF15171C),
        onGrade4 = Color(0xFF15171C),
        onGrade5 = Color(0xFF15171C),
        heat1 = Color(0xFF7F8696),
        heat2 = Color(0xFFD9B648),
        heat3 = Color(0xFFEE9447),
        heat4 = Color(0xFFF0683F),
        heat5 = Color(0xFFF0435F),
        heat1Ink = Color(0xFFA9B0BD),
        heat2Ink = Color(0xFFE8CB6A),
        heat3Ink = Color(0xFFF6A964),
        heat4Ink = Color(0xFFFF8C66),
        heat5Ink = Color(0xFFFF7A90),
        onHeat1 = Color(0xFF15171C),
        onHeat2 = Color(0xFF15171C),
        onHeat3 = Color(0xFF15171C),
        onHeat4 = Color(0xFF15171C),
        onHeat5 = Color(0xFF15171C),
        capsuleClear = Color(0xFF2A2E37),
        starOff = Color(0xFF2C3039),
        slip = Color(0xFFE9EBEF),
        machine = Color(0xFF2E333E),
        onMachine = Color(0xFFECEEF2),
        machineGlass = Color(0xFF1B212B),
    )

    /** 고대비 (설정 > 접근성 > 대비 높이기). 흐린 글자·선을 한 단계 진하게. */
    val lightHighContrast = light.copy(inkMuted = light.ink, inkSubtle = light.inkMuted, line = light.lineStrong, lineStrong = light.ink)
    val darkHighContrast = dark.copy(inkMuted = dark.ink, inkSubtle = dark.inkMuted, line = dark.lineStrong, lineStrong = dark.ink)
}

object TdSpacing {
    val s1 = 4.dp
    val s2 = 8.dp
    val s3 = 12.dp
    val s4 = 16.dp
    val s5 = 20.dp
    val s6 = 24.dp
    val s8 = 32.dp
    val s12 = 48.dp
}

object TdRadius {
    val sm = 6.dp
    val md = 10.dp
    val lg = 18.dp
    val pill = 999.dp
}

object TdSize {
    val controlLg = 56.dp
    val controlMd = 48.dp
    val controlSm = 40.dp
    val contentMax = 560.dp
    val touchMin = 48.dp
    val dockClear = 104.dp
}

/** 글자 스타일. family 는 Pretendard 폰트 리소스를 넣은 뒤 교체한다. */
class TdTypography(family: FontFamily = FontFamily.Default) {
    val display = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(800),
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = -0.03.em,
    )
    val title = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(700),
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = -0.01.em,
    )
    val heading = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(700),
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.em,
    )
    val body = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(400),
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.em,
    )
    val label = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(600),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.em,
    )
    val caption = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(500),
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.em,
    )
    val overline = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(700),
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.08.em,
    )
    val numeral = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(800),
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = -0.01.em,
        fontFeatureSettings = "tnum",
    )
}

/** 우선순위 라벨 (슬라이더 눈금 순서대로). */
val TdPriorityLabels = listOf("언젠가", "낮음", "보통", "높음", "최우선")


/** 뽑기 규칙. tokens.json 의 gacha 와 같다. */
object TdGacha {
    const val MIN_BAND = 15.0
    const val BAND_RATIO = 0.1
    const val MAX_POOL = 5
    /** 다시 뽑기: 하루 몇 번 (서울 자정에 다시 채움) */
    const val REROLLS_PER_DAY = 2
}
