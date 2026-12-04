package io.github.kost0806.taskdispenser.app.widget

import io.github.kost0806.taskdispenser.app.ui.components.BallPose
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * 뽑는 중에 기계 안 캡슐(한 줄 위젯은 후보 캡슐 셋)이 튀는 움직임.
 * 위젯은 화면을 계속 다시 그릴 수 없어서, 한 번 튀는 모습을 [FRAMES] 장으로 미리 그려 두고
 * 시스템이 70ms 마다 넘긴다(res/layout/td_widget_flipper.xml 의 ViewFlipper). 한 바퀴 0.56초.
 * 시안(design/src/styles/widget.css 의 td-widget-hop)과 같은 값이다.
 */
object Bounce {
    /** 한 바퀴를 나눈 그림 수. td_widget_flipper.xml 의 그림 칸 수와 같아야 한다. */
    const val FRAMES = 8

    /** 한 줄 위젯의 후보 캡슐은 자리가 좁아 덜 튄다. */
    const val CLUSTER_SCALE = 0.55f

    /** 한 줄 위젯의 후보 캡슐은 기계 캡슐과 다른 박자로 튀게 번호를 이만큼 밀어 쓴다. */
    const val CLUSTER_OFFSET = 3

    /**
     * [index] 번째 캡슐의 [frame] 번째 그림. 캡슐마다 출발 장면([start])과 높이([amplitude])가 달라 따로따로 튄다.
     * 높이는 위로 던진 공처럼 포물선(올라갈수록 느려지고 떨어질수록 빨라진다), 옆으로 살짝 흔들리며 기운다.
     */
    fun pose(index: Int, frame: Int, scale: Float = 1f): BallPose {
        val u = Math.floorMod(frame + start(index), FRAMES).toFloat() / FRAMES
        val turn = 2f * PI.toFloat() * u
        return BallPose(
            hop = amplitude(index) * scale * 4f * u * (1f - u),
            dx = 0.14f * cos(turn),
            spin = 30f * sin(turn),
        )
    }

    /** 몇 번째 장면에서 출발하는지(0 ~ FRAMES-1). */
    fun start(index: Int): Int = Math.floorMod(index * 5, FRAMES)

    /** 가장 높이 뜰 때 높이(캡슐 지름 배수, 0.45 ~ 0.95). */
    fun amplitude(index: Int): Float = 0.45f + 0.5f * frac(index * 0.381966f + 0.3f)

    private fun frac(x: Float) = x - floor(x)
}
