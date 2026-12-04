package io.github.kost0806.taskdispenser.app.ui.components

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** 캡슐이 제자리에서 벗어난 정도(뽑는 중에 튈 때). [hop]·[dx]: 캡슐 지름 배수(위·오른쪽으로), [spin]: 더 기운 각도. */
data class BallPose(val hop: Float = 0f, val dx: Float = 0f, val spin: Float = 0f) {
    companion object {
        val REST = BallPose()
    }
}

/**
 * 뽑는 중에 기계 안 캡슐(한 줄 위젯은 후보 캡슐 셋)이 튀는 움직임. 앱 화면과 홈 화면 위젯이 같이 쓴다.
 * 한 번 튀는 데 [CYCLE_MS]. 캡슐마다 출발 자리([start])와 높이([amplitude])가 달라 따로따로 튄다.
 * 높이는 위로 던진 공처럼 포물선(올라갈수록 느려지고 떨어질수록 빨라진다), 옆으로 살짝 흔들리며 기운다.
 *
 * - 앱 화면: 매 프레임 [at] 으로 매끄럽게 그린다(Machine).
 * - 위젯: 화면을 계속 다시 그릴 수 없어서 한 바퀴를 [FRAMES] 장으로 미리 그려 두고([frame]) 시스템이 70ms 마다 넘긴다
 *   (res/layout/td_widget_flipper.xml 의 ViewFlipper).
 * 시안(design/src/styles/components.css 의 td-hop)과 같은 값이다.
 */
object Bounce {
    /** 한 번 튀는 데 걸리는 시간. */
    const val CYCLE_MS = 560

    /** 뽑기가 빨리 끝나도 "뽑는 중"(튀는 모습)을 적어도 이만큼 보여 준다. 한 바퀴(0.56초)가 두 번 넘게 돈다. 앱과 위젯이 같이 쓴다. */
    const val MIN_MS = 1_200L

    /** 위젯 그림 수(한 바퀴를 나눈 수). td_widget_flipper.xml 의 그림 칸 수와 같아야 한다. 캡슐 출발 자리도 이 눈금 위에 있다. */
    const val FRAMES = 8

    /** 한 줄 위젯의 후보 캡슐은 자리가 좁아 덜 튄다. */
    const val CLUSTER_SCALE = 0.55f

    /** 한 줄 위젯의 후보 캡슐은 기계 캡슐과 다른 박자로 튀게 번호를 이만큼 밀어 쓴다. */
    const val CLUSTER_OFFSET = 3

    /** [index] 번째 캡슐이 튀기 시작하고 [cycles] 바퀴 지났을 때의 모습. */
    fun at(index: Int, cycles: Float, scale: Float = 1f): BallPose {
        val u = frac(cycles + start(index).toFloat() / FRAMES)
        val turn = 2f * PI.toFloat() * u
        return BallPose(
            hop = amplitude(index) * scale * 4f * u * (1f - u),
            dx = 0.14f * cos(turn),
            spin = 30f * sin(turn),
        )
    }

    /** 위젯의 [frame] 번째 그림(0 ~ FRAMES-1, 넘으면 처음부터). */
    fun frame(index: Int, frame: Int, scale: Float = 1f): BallPose = at(index, Math.floorMod(frame, FRAMES).toFloat() / FRAMES, scale)

    /** 한 바퀴 가운데 몇 번째 눈금에서 출발하는지(0 ~ FRAMES-1). */
    fun start(index: Int): Int = Math.floorMod(index * 5, FRAMES)

    /** 가장 높이 뜰 때 높이(캡슐 지름 배수, 0.45 ~ 0.95). */
    fun amplitude(index: Int): Float = 0.45f + 0.5f * frac(index * 0.381966f + 0.3f)

    private fun frac(x: Float) = x - floor(x)
}
