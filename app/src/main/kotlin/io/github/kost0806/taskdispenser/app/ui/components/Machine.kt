package io.github.kost0806.taskdispenser.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.kost0806.taskdispenser.app.ui.theme.Td
import io.github.kost0806.taskdispenser.app.ui.theme.TdPalette
import io.github.kost0806.taskdispenser.core.model.ItemKind

/** 기계 안 캡슐 하나 (그리기용). */
data class Ball(val level: Int, val kind: ItemKind)

// 유리 통 안 캡슐 자리(x, y 비율, 회전). 진짜 기계처럼 바닥부터 쌓인다. design/src/components/gacha.js 와 같다.
private val SLOTS = listOf(
    Triple(0.29f, 0.80f, -20f), Triple(0.50f, 0.85f, 10f), Triple(0.71f, 0.80f, 30f), Triple(0.39f, 0.67f, 40f),
    Triple(0.61f, 0.68f, -15f), Triple(0.21f, 0.63f, 15f), Triple(0.79f, 0.64f, -35f), Triple(0.50f, 0.53f, 5f),
    Triple(0.32f, 0.50f, -30f), Triple(0.68f, 0.51f, 25f), Triple(0.50f, 0.38f, -10f),
)

/** 휴대폰에서 애니메이션을 껐는지(개발자 옵션·접근성의 "애니메이션 삭제"). 앱 화면과 홈 화면 위젯이 같이 본다. */
fun reducedMotion(context: android.content.Context): Boolean =
    android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/**
 * 뽑기 기계(가챠 머신) 그림. 누르는 곳이 아니다(뽑기는 글자가 있는 "돌려서 뽑기" 버튼).
 * turning 인 동안 손잡이가 한 바퀴 돌고, 통 안 캡슐이 [Bounce] 대로 튄다(홈 화면 위젯과 같은 움직임을 매 프레임 부드럽게).
 * turning 이 끝나면 캡슐은 제자리로 돌아간다. 동작 줄이기(애니메이션 끔)면 돌지도 튀지도 않는다.
 */
@Composable
fun Machine(balls: List<Ball>, modifier: Modifier = Modifier, width: Dp = 250.dp, turning: Boolean = false, empty: Boolean = false) {
    val c = Td.colors
    val context = LocalContext.current
    val spin = remember { Animatable(0f) }
    // 튀기 시작한 뒤 흐른 바퀴 수(1 = 0.56초). null 이면 제자리.
    var cycles by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(turning) {
        if (turning && !reducedMotion(context)) {
            spin.snapTo(0f)
            spin.animateTo(360f, tween(700))
        }
    }
    LaunchedEffect(turning) {
        if (!turning || reducedMotion(context)) {
            cycles = null
            return@LaunchedEffect
        }
        val start = withFrameNanos { it }
        try {
            while (true) withFrameNanos { cycles = (it - start) / 1_000_000f / Bounce.CYCLE_MS }
        } finally {
            cycles = null
        }
    }
    Canvas(modifier.width(width).aspectRatio(1f / MACHINE_RATIO)) {
        val t = cycles
        drawMachine(c, balls, spin.value, empty, pose = { i -> if (t == null) BallPose.REST else Bounce.at(i, t) })
    }
}

/** 기계 비율(세로 ÷ 가로): 뚜껑 + 통 + 고리 + 몸통 + 받침. */
const val MACHINE_RATIO = 1.42f

/**
 * 기계 그리기. 앱 화면(Machine)과 홈 화면 위젯(비트맵)이 같이 쓴다. 크기는 지금 그리는 곳의 폭(size.width)에 맞춘다.
 * [pose]: i 번째 캡슐이 제자리에서 벗어난 정도([Bounce]). 앱은 매 프레임, 위젯은 뽑는 중 그림 여러 장을 그릴 때 쓴다.
 */
fun DrawScope.drawMachine(
    c: TdPalette,
    balls: List<Ball>,
    spin: Float = 0f,
    empty: Boolean = false,
    pose: (Int) -> BallPose = { BallPose.REST },
) {
    val w = size.width
    val dark = c.machine
    val darker = lerp(dark, Color.Black, 0.45f)
    val panel = lerp(dark, Color.White, 0.14f)

    // 뚜껑 + 꼭지
    val capW = w * 0.34f
    val capH = w * 0.07f
    val capTop = w * 0.035f
    drawRoundRect(dark, Offset(w / 2 - w * 0.038f, 0f), GSize(w * 0.076f, capTop + 4f), CornerRadius(w * 0.04f))
    drawRoundRect(dark, Offset((w - capW) / 2, capTop), GSize(capW, capH), CornerRadius(capH, capH))

    // 유리 통
    val domeD = w * 0.84f
    val domeTop = capTop + capH * 0.5f
    val domeLeft = (w - domeD) / 2
    val center = Offset(w / 2, domeTop + domeD / 2)
    drawCircle(c.machineGlass, domeD / 2, center)
    val dome = Path().apply { addOval(androidx.compose.ui.geometry.Rect(center, domeD / 2)) }
    clipPath(dome) {
        val ballD = domeD * 0.2f
        balls.take(SLOTS.size).forEachIndexed { i, b ->
            val (x, y, r) = SLOTS[i]
            val p = pose(i)
            val cx = domeLeft + domeD * x + p.dx * ballD
            val cy = domeTop + domeD * y - p.hop * ballD
            rotate(r + p.spin, pivot = Offset(cx, cy)) {
                drawCapsule(c, b.level, b.kind, topLeft = Offset(cx - ballD / 2, cy - ballD / 2), diameter = ballD)
            }
        }
    }
    // 반사광 + 테
    rotate(16f, pivot = Offset(domeLeft + domeD * 0.26f, domeTop + domeD * 0.36f)) {
        drawArc(
            Color.White.copy(alpha = 0.7f), 160f, 70f, false,
            topLeft = Offset(domeLeft + domeD * 0.13f, domeTop + domeD * 0.11f), size = GSize(domeD * 0.5f, domeD * 0.6f),
            style = Stroke(width = w * 0.02f, cap = androidx.compose.ui.graphics.StrokeCap.Round),
        )
    }
    drawCircle(dark, domeD / 2 - w * 0.01f, center, style = Stroke(w * 0.02f))

    // 이음 고리
    val collarW = w * 0.56f
    val collarH = w * 0.07f
    val collarTop = domeTop + domeD - w * 0.05f
    drawRoundRect(dark, Offset((w - collarW) / 2, collarTop), GSize(collarW, collarH), CornerRadius(w * 0.03f))

    // 몸통 + 앞판
    val bodyW = w * 0.74f
    val bodyLeft = (w - bodyW) / 2
    val bodyTop = collarTop + collarH - 2f
    val bodyH = w * 0.5f
    drawRoundRect(dark, Offset(bodyLeft, bodyTop), GSize(bodyW, bodyH), CornerRadius(w * 0.05f))
    drawRoundRect(panel, Offset(bodyLeft + bodyW * 0.08f, bodyTop + bodyH * 0.07f), GSize(bodyW * 0.84f, bodyH * 0.84f), CornerRadius(w * 0.04f))

    // 돌림 손잡이: 원판 + 가로 막대
    val knobR = w * 0.14f
    val knobC = Offset(w / 2, bodyTop + bodyH * 0.33f)
    drawCircle(c.onMachine.copy(alpha = if (empty) 0.7f else 1f), knobR, knobC)
    rotate(spin, pivot = knobC) {
        drawRoundRect(dark, Offset(knobC.x - knobR * 0.8f, knobC.y - knobR * 0.26f), GSize(knobR * 1.6f, knobR * 0.52f), CornerRadius(knobR * 0.26f))
    }
    // 동전 넣는 곳
    val slotC = Offset(w / 2 + bodyW * 0.32f, knobC.y)
    drawRoundRect(lerp(c.onMachine, dark, 0.55f), Offset(slotC.x - w * 0.04f, slotC.y - w * 0.075f), GSize(w * 0.08f, w * 0.15f), CornerRadius(w * 0.04f))
    drawRoundRect(darker, Offset(slotC.x - w * 0.022f, slotC.y - w * 0.06f), GSize(w * 0.044f, w * 0.12f), CornerRadius(w * 0.022f))

    // 꺼내는 곳: 둥근 문 + 턱
    val chuteW = w * 0.34f
    val chuteH = w * 0.19f
    val chuteTop = bodyTop + bodyH * 0.56f
    val chuteLeft = (w - chuteW) / 2
    drawRoundRect(darker, Offset(chuteLeft, chuteTop), GSize(chuteW, chuteH), CornerRadius(chuteW / 2, chuteW / 2))
    drawRoundRect(darker, Offset(chuteLeft, chuteTop + chuteH / 2), GSize(chuteW, chuteH / 2), CornerRadius(w * 0.02f))
    drawRoundRect(lerp(c.onMachine, dark, 0.65f), Offset(chuteLeft - chuteW * 0.08f, chuteTop + chuteH - 2f), GSize(chuteW * 1.16f, w * 0.03f), CornerRadius(w * 0.015f))

    // 받침
    val footW = w * 0.84f
    drawRoundRect(darker, Offset((w - footW) / 2, bodyTop + bodyH - 2f), GSize(footW, w * 0.045f), CornerRadius(w * 0.02f))
}
