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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.layout.size
import io.github.kost0806.taskdispenser.app.R
import io.github.kost0806.taskdispenser.app.ui.components.Ball
import io.github.kost0806.taskdispenser.app.ui.components.MACHINE_RATIO
import io.github.kost0806.taskdispenser.app.ui.components.drawCapsule
import io.github.kost0806.taskdispenser.app.ui.components.drawMachine
import io.github.kost0806.taskdispenser.app.ui.theme.TdColors
import io.github.kost0806.taskdispenser.app.ui.theme.TdPalette
import io.github.kost0806.taskdispenser.core.model.ItemKind
import kotlin.math.min
import kotlin.math.roundToInt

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

    /** 한 줄 위젯: 후보 캡슐 세 개를 모은 그림(48). 없으면 점선 빈 자리. 시안의 .td-widget__cluster. */
    fun cluster(context: Context, balls: List<Ball>, highContrast: Boolean): Art =
        render(context, 48.dp, 48.dp, highContrast) { c ->
            val u = size.width / 48f
            if (balls.isEmpty()) {
                drawCircle(
                    c.lineStrong, radius = 14f * u, center = Offset(24f * u, 24f * u),
                    style = Stroke(width = 2f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * u, 4f * u))),
                )
                return@render
            }
            val spots = listOf(Triple(3f, 21f, -18f), Triple(24f, 22f, 16f), Triple(13f, 3f, -6f))
            balls.take(3).forEachIndexed { i, b ->
                val (x, y, deg) = spots[i]
                val d = 22f * u
                rotate(deg, pivot = Offset(x * u + d / 2, y * u + d / 2)) {
                    drawCapsule(c, b.level, b.kind, topLeft = Offset(x * u, y * u), diameter = d)
                }
            }
        }

    private fun render(context: Context, width: Dp, height: Dp, highContrast: Boolean, draw: DrawScope.(TdPalette) -> Unit): Art {
        val density = context.resources.displayMetrics.density
        val scale = min(density, MAX_SCALE)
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
    if (Build.VERSION.SDK_INT >= 31) {
        views.setIcon(R.id.td_widget_art, "setImageIcon", Icon.createWithBitmap(art.light), Icon.createWithBitmap(art.dark))
    } else {
        views.setImageViewBitmap(R.id.td_widget_art, if (night) art.dark else art.light)
    }
    AndroidRemoteViews(views, modifier.size(art.width, art.height))
}
