package io.github.kost0806.taskdispenser.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.layout.size
import io.github.kost0806.taskdispenser.app.R
import io.github.kost0806.taskdispenser.app.ui.components.Ball
import io.github.kost0806.taskdispenser.app.ui.components.BallPose
import io.github.kost0806.taskdispenser.app.ui.components.Bounce
import io.github.kost0806.taskdispenser.app.ui.components.MACHINE_RATIO
import io.github.kost0806.taskdispenser.app.ui.components.drawCapsule
import io.github.kost0806.taskdispenser.app.ui.components.drawMachine
import io.github.kost0806.taskdispenser.app.ui.theme.TdColors
import io.github.kost0806.taskdispenser.app.ui.theme.TdPalette
import io.github.kost0806.taskdispenser.core.model.ItemKind
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * 위젯 그림(뽑은 캡슐·기계·후보 캡슐). Glance 에는 Canvas 가 없어서 앱 화면과 같은 그리기 함수
 * (drawCapsule, drawMachine)로 비트맵을 만든다. 색이 테마마다 달라 라이트·다크 두 장을 만들고,
 * 안드로이드 12+ 는 시스템이 밤 모드에 맞는 쪽을 고른다(RemoteViews.setIcon 의 낮·밤 아이콘).
 * 11 이하는 그릴 때의 테마 한 장.
 */
class Art(val width: Dp, val height: Dp, val light: Bitmap, val dark: Bitmap)

object WidgetArt {
    /** 비트맵 배율 상한. RemoteViews 로 넘기는 비트맵 메모리를 아낀다. */
    private const val MAX_SCALE = 2.5f

    /** 뽑은 캡슐(열림) + 뒤의 은은한 등급 빛. 시안의 .td-widget__capsule. */
    fun capsule(context: Context, level: Int, kind: ItemKind, box: Dp, highContrast: Boolean): Art =
        render(context, box, box, highContrast) { c ->
            val r = size.minDimension / 2
            drawCircle(Brush.radialGradient(listOf(c.prio(level).copy(alpha = 0.34f), Color.Transparent), Offset(r, r), r), r)
            // 열린 캡슐은 뚜껑이 왼쪽 위로 들려 지름의 1.18 × 1.36 를 차지한다(-0.18…1, -0.36…1). 그 상자를 가운데에.
            val d = min(size.width / 1.18f, size.height / 1.36f) * 0.94f
            val left = (size.width - d * 1.18f) / 2 + d * 0.18f
            val top = (size.height - d * 1.36f) / 2 + d * 0.36f
            drawCapsule(c, level, kind, open = true, topLeft = Offset(left, top), diameter = d)
        }

    /** 뽑기 기계. 폭만 주면 높이는 비율대로. */
    fun machine(context: Context, balls: List<Ball>, width: Dp, highContrast: Boolean): Art =
        render(context, width, width * MACHINE_RATIO, highContrast) { c -> drawMachine(c, balls, empty = balls.isEmpty()) }

    /** 뽑는 중: 기계 안 캡슐이 튀는 그림 [Bounce.FRAMES] 장. [ArtFlipper] 로 넘긴다. */
    fun machineFrames(context: Context, balls: List<Ball>, width: Dp, highContrast: Boolean): List<Art> {
        val height = width * MACHINE_RATIO
        val scale = frameScale(context, width, height)
        return List(Bounce.FRAMES) { f ->
            render(context, width, height, highContrast, scale) { c ->
                drawMachine(c, balls, empty = balls.isEmpty(), pose = { Bounce.frame(it, f) })
            }
        }
    }

    /** 한 줄 위젯: 후보 캡슐 세 개를 모은 그림(48). 없으면 점선 빈 자리. 시안의 .td-widget__cluster. */
    fun cluster(context: Context, balls: List<Ball>, highContrast: Boolean): Art =
        render(context, 48.dp, 48.dp, highContrast) { c -> drawCluster(c, balls) }

    /**
     * 뽑는 중(한 줄 위젯): 후보 캡슐 셋이 튀는 그림 [Bounce.FRAMES] 장.
     * 위로 튈 자리 [headroom] 을 위아래에 똑같이 더해 가운데는 가만히 있을 때와 같다(48 × 48+2·headroom).
     */
    fun clusterFrames(context: Context, balls: List<Ball>, highContrast: Boolean, headroom: Dp): List<Art> {
        val height = 48.dp + headroom * 2
        val scale = frameScale(context, 48.dp, height)
        return List(Bounce.FRAMES) { f ->
            render(context, 48.dp, height, highContrast, scale) { c ->
                translate(top = headroom.value * size.width / 48f) {
                    drawCluster(c, balls) { Bounce.frame(it + Bounce.CLUSTER_OFFSET, f, Bounce.CLUSTER_SCALE) }
                }
            }
        }
    }

    /** 후보 캡슐 셋(폭 48 기준 좌표). [pose]: 튈 때 i 번째 캡슐이 제자리에서 벗어난 정도. */
    private fun DrawScope.drawCluster(c: TdPalette, balls: List<Ball>, pose: (Int) -> BallPose = { BallPose.REST }) {
        val u = size.width / 48f
        if (balls.isEmpty()) {
            drawCircle(
                c.lineStrong, radius = 14f * u, center = Offset(24f * u, 24f * u),
                style = Stroke(width = 2f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * u, 4f * u))),
            )
            return
        }
        val spots = listOf(Triple(3f, 21f, -18f), Triple(24f, 22f, 16f), Triple(13f, 3f, -6f))
        balls.take(3).forEachIndexed { i, b ->
            val (x, y, deg) = spots[i]
            val d = 22f * u
            val p = pose(i)
            val left = x * u + p.dx * d
            val top = y * u - p.hop * d
            rotate(deg + p.spin, pivot = Offset(left + d / 2, top + d / 2)) {
                drawCapsule(c, b.level, b.kind, topLeft = Offset(left, top), diameter = d)
            }
        }
    }

    /**
     * 넘기는 그림의 배율. 그림 [Bounce.FRAMES] 장(안드로이드 12+ 는 낮·밤 두 벌)을 한 번에 넘기므로, 비트맵 합이
     * 시스템 한도(화면 픽셀 × 4바이트 × 1.5)의 3분의 1 안에 들게 낮춘다. 한도를 넘으면 위젯이 통째로 그려지지 않는다.
     */
    private fun frameScale(context: Context, width: Dp, height: Dp): Float {
        val metrics = context.resources.displayMetrics
        val budget = metrics.widthPixels.toFloat() * metrics.heightPixels * 4f * 1.5f / 3f
        val sets = if (Build.VERSION.SDK_INT >= 31) 2 else 1
        val bytesAtScale1 = width.value * height.value * 4f * Bounce.FRAMES * sets
        return min(defaultScale(context), sqrt(budget / bytesAtScale1))
    }

    private fun defaultScale(context: Context): Float = min(context.resources.displayMetrics.density, MAX_SCALE)

    private fun render(
        context: Context,
        width: Dp,
        height: Dp,
        highContrast: Boolean,
        scale: Float = defaultScale(context),
        draw: DrawScope.(TdPalette) -> Unit,
    ): Art {
        val w = (width.value * scale).roundToInt().coerceAtLeast(1)
        val h = (height.value * scale).roundToInt().coerceAtLeast(1)
        fun one(palette: TdPalette): Bitmap {
            val image = ImageBitmap(w, h, ImageBitmapConfig.Argb8888)
            CanvasDrawScope().draw(Density(scale), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(image), Size(w.toFloat(), h.toFloat())) {
                draw(palette)
            }
            return image.asAndroidBitmap()
        }
        return Art(
            width, height,
            light = one(if (highContrast) TdColors.lightHighContrast else TdColors.light),
            dark = one(if (highContrast) TdColors.darkHighContrast else TdColors.dark),
        )
    }
}

/** 그림 한 장(읽기 도구에는 숨김: 등급은 별·라벨 글자가 말한다). */
@Composable
fun ArtImage(context: Context, art: Art, night: Boolean, modifier: GlanceModifier = GlanceModifier) {
    val views = RemoteViews(context.packageName, R.layout.td_widget_art)
    views.setArt(R.id.td_widget_art, art, night)
    AndroidRemoteViews(views, modifier.size(art.width, art.height))
}

/** td_widget_flipper.xml 의 그림 칸. [Bounce.FRAMES] 개. */
private val FRAME_IDS = intArrayOf(
    R.id.td_widget_frame_0, R.id.td_widget_frame_1, R.id.td_widget_frame_2, R.id.td_widget_frame_3,
    R.id.td_widget_frame_4, R.id.td_widget_frame_5, R.id.td_widget_frame_6, R.id.td_widget_frame_7,
)

/**
 * 넘기는 그림 여러 장(뽑는 중에 캡슐이 튀는 모습). 시스템이 70ms 마다 다음 장으로 넘기고 마지막 장 다음은 처음으로 돌아간다.
 * 상태가 바뀌어 다른 그림으로 바뀌면 멈춘다. 읽기 도구에는 숨김("뽑는 중" 버튼 글자가 알린다).
 */
@Composable
fun ArtFlipper(context: Context, frames: List<Art>, night: Boolean, modifier: GlanceModifier = GlanceModifier) {
    require(frames.size == FRAME_IDS.size) { "그림 ${frames.size}장, 칸 ${FRAME_IDS.size}개" }
    val views = RemoteViews(context.packageName, R.layout.td_widget_flipper)
    frames.forEachIndexed { i, art -> views.setArt(FRAME_IDS[i], art, night) }
    AndroidRemoteViews(views, modifier.size(frames[0].width, frames[0].height))
}

/** 안드로이드 12+ 는 낮·밤 두 장을 넣고 시스템이 고른다. 11 이하는 지금 테마 한 장. */
private fun RemoteViews.setArt(id: Int, art: Art, night: Boolean) {
    if (Build.VERSION.SDK_INT >= 31) {
        setIcon(id, "setImageIcon", Icon.createWithBitmap(art.light), Icon.createWithBitmap(art.dark))
    } else {
        setImageViewBitmap(id, if (night) art.dark else art.light)
    }
}
