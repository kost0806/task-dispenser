package io.github.kost0806.taskdispenser.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.kost0806.taskdispenser.app.ui.theme.Td
import io.github.kost0806.taskdispenser.app.ui.theme.TdPalette
import io.github.kost0806.taskdispenser.core.model.ItemKind
import io.github.kost0806.taskdispenser.core.model.Priority
import kotlin.math.max

/**
 * 캡슐(알). 윗반 색이 중요도(등급색: 회색·초록·파랑·보라·골드), 아랫반은 투명.
 * 해야하는데는 윗반에 사선 무늬. open 이면 뚜껑이 들리고 쪽지가 보인다. 그림이라 읽기용 설명은 PriorityMark 가 한다.
 */
@Composable
fun Capsule(level: Int, modifier: Modifier = Modifier, kind: ItemKind = ItemKind.TASK, size: Dp = 36.dp, open: Boolean = false) {
    val c = Td.colors
    Canvas(modifier.size(size)) { drawCapsule(c, level, kind, open) }
}

fun DrawScope.drawCapsule(c: TdPalette, level: Int, kind: ItemKind, open: Boolean = false, topLeft: Offset = Offset.Zero, diameter: Float = size.width) {
    val color = c.prio(level)
    val edge = lerp(color, c.ink, 0.35f)
    val w = diameter
    val r = w / 2
    val stroke = max(1f, w * 0.04f)
    translate(topLeft.x, topLeft.y) {
        // 아랫반(투명)
        drawArc(c.capsuleClear, 0f, 180f, true, size = GSize(w, w))
        drawArc(edge, 0f, 180f, false, size = GSize(w, w), style = Stroke(stroke))
        if (open) {
            // 쪽지
            rotate(8f, pivot = Offset(r, r * 0.7f)) {
                drawRect(c.slip, topLeft = Offset(w * 0.3f, w * 0.04f), size = GSize(w * 0.44f, w * 0.58f))
                for (i in 0..2) drawRect(c.lineStrong, topLeft = Offset(w * 0.38f, w * (0.14f + i * 0.08f)), size = GSize(w * 0.26f, w * 0.04f))
            }
            rotate(-28f, pivot = Offset(w * 0.12f, r)) {
                translate(-w * 0.06f, -w * 0.3f) { top(c, color, edge, kind, w, stroke) }
            }
        } else {
            top(c, color, edge, kind, w, stroke)
        }
    }
}

private fun DrawScope.top(c: TdPalette, color: Color, edge: Color, kind: ItemKind, w: Float, stroke: Float) {
    val r = w / 2
    drawArc(color, 180f, 180f, true, size = GSize(w, w))
    if (kind == ItemKind.SHOULD_DO) {
        val half = Path().apply { addArc(androidx.compose.ui.geometry.Rect(0f, 0f, w, w), 180f, 180f); close() }
        clipPath(half) {
            val gap = w * 0.18f
            var x = -w
            while (x < w * 2) {
                drawLine(lerp(color, c.capsuleClear, 0.45f), Offset(x, r), Offset(x + r, 0f), strokeWidth = gap / 2)
                x += gap
            }
        }
    }
    drawArc(edge, 180f, 180f, false, size = GSize(w, w), style = Stroke(stroke))
    drawLine(edge, Offset(0f, r), Offset(w, r), strokeWidth = stroke * 1.5f)
    drawCircle(Color.White.copy(alpha = 0.55f), radius = w * 0.07f, center = Offset(w * 0.32f, w * 0.22f))
}

private val StarIcon: ImageVector by lazy {
    ImageVector.Builder("star", 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = PathParser().parsePathString("M12 2.8l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 16.8l-5.4 2.9 1-6.1-4.4-4.3 6.1-.9z").toNodes(),
        fill = SolidColor(Color.Black),
    ).build()
}

/** 별 5개(중요도). 색만으로 말하지 않게 늘 라벨과 같이 쓴다. */
@Composable
fun Stars(level: Int, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    val c = Td.colors
    Row(modifier.semantics { contentDescription = "별 ${level}개" }, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        for (i in 1..5) Icon(StarIcon, null, Modifier.size(size), tint = if (i <= level) c.prioInk(level) else c.starOff)
    }
}

/** 우선순위 표시: 작은 캡슐 + 별 + 라벨. */
@Composable
fun PriorityMark(level: Int, kind: ItemKind = ItemKind.TASK, modifier: Modifier = Modifier) {
    val c = Td.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Capsule(level, kind = kind, size = 14.dp)
        Stars(level, size = 11.dp)
        Text(Priority.fromLevelOrDefault(level).label, style = Td.type.caption.copy(fontWeight = FontWeight.SemiBold), color = c.prioInk(level))
    }
}
