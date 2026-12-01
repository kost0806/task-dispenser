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
    val heatTrack: Color,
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
    val cap1: Color,
    val cap2: Color,
    val cap3: Color,
    val cap4: Color,
    val cap5: Color,
    val cap1Ink: Color,
    val cap2Ink: Color,
    val cap3Ink: Color,
    val cap4Ink: Color,
    val cap5Ink: Color,
    val onCap1: Color,
    val onCap2: Color,
    val onCap3: Color,
    val onCap4: Color,
    val onCap5: Color,
    val capsuleClear: Color,
    val starOff: Color,
    val slip: Color,
    val machine: Color,
    val onMachine: Color,
    val machineGlass: Color,
) {
    /** 우선순위 1~5 의 채움색. */
    fun heat(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> heat1; 2 -> heat2; 3 -> heat3; 4 -> heat4; else -> heat5
    }

    /** 우선순위 1~5 를 글자로 쓸 때의 색. */
    fun heatInk(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> heat1Ink; 2 -> heat2Ink; 3 -> heat3Ink; 4 -> heat4Ink; else -> heat5Ink
    }

    /** heat 채움 위 글자색. */
    fun onHeat(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> onHeat1; 2 -> onHeat2; 3 -> onHeat3; 4 -> onHeat4; else -> onHeat5
    }

    /** 가챠 시안: 우선순위 1~5 캡슐 채움색. */
    fun cap(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> cap1; 2 -> cap2; 3 -> cap3; 4 -> cap4; else -> cap5
    }

    /** 가챠 시안: 캡슐 색을 글자·별로 쓸 때. */
    fun capInk(level: Int): Color = when (level.coerceIn(1, 5)) {
        1 -> cap1Ink; 2 -> cap2Ink; 3 -> cap3Ink; 4 -> cap4Ink; else -> cap5Ink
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
        heatTrack = Color(0xFFE2E5EA),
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
        cap1 = Color(0xFFA3ABB8),
        cap2 = Color(0xFF34A867),
        cap3 = Color(0xFF2F6FE4),
        cap4 = Color(0xFF8B4FE0),
        cap5 = Color(0xFFF2A20C),
        cap1Ink = Color(0xFF59606E),
        cap2Ink = Color(0xFF1D7A45),
        cap3Ink = Color(0xFF2459C7),
        cap4Ink = Color(0xFF6E35C2),
        cap5Ink = Color(0xFF8F5400),
        onCap1 = Color(0xFF15171C),
        onCap2 = Color(0xFF15171C),
        onCap3 = Color(0xFFFFFFFF),
        onCap4 = Color(0xFFFFFFFF),
        onCap5 = Color(0xFF15171C),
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
        heatTrack = Color(0xFF2C3039),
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
        cap1 = Color(0xFF7E8696),
        cap2 = Color(0xFF3DBE76),
        cap3 = Color(0xFF5B8FF5),
        cap4 = Color(0xFFA673F5),
        cap5 = Color(0xFFF6B23A),
        cap1Ink = Color(0xFFAEB5C2),
        cap2Ink = Color(0xFF63D893),
        cap3Ink = Color(0xFF8DB2FF),
        cap4Ink = Color(0xFFC4A2FF),
        cap5Ink = Color(0xFFFFC761),
        onCap1 = Color(0xFF15171C),
        onCap2 = Color(0xFF15171C),
        onCap3 = Color(0xFF15171C),
        onCap4 = Color(0xFF15171C),
        onCap5 = Color(0xFF15171C),
        capsuleClear = Color(0xFF2A2E37),
        starOff = Color(0xFF2C3039),
        slip = Color(0xFFE9EBEF),
        machine = Color(0xFF2E333E),
        onMachine = Color(0xFFECEEF2),
        machineGlass = Color(0xFF1B212B),
    )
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
    val controlMd = 44.dp
    val controlSm = 36.dp
    val contentMax = 560.dp
}

/** 글자 스타일. family 는 Pretendard 폰트 리소스를 넣은 뒤 교체한다. */
class TdTypography(family: FontFamily = FontFamily.Default) {
    val display = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(800),
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = -0.02.em,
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

/** 가챠 시안의 등급 이름 (우선순위 1~5). */
val TdRarityLabels = listOf("일반", "고급", "희귀", "영웅", "전설")

/** 가챠 뽑기 규칙. tokens.json 의 gacha 와 같다. */
object TdGacha {
    const val MIN_BAND = 15.0
    const val BAND_RATIO = 0.1
    const val MAX_POOL = 5
    const val REROLLS = 2
}
