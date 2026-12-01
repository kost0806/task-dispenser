// 지금 뭐해? 아이콘 — design/src/components/core.js 에서 생성됨 (npm run icons). 직접 고치지 마세요.
package io.github.kost0806.taskdispenser.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** 선 아이콘(24×24, 굵기 2). 색은 Icon(tint = …) 로 입힌다. */
object TdIcons {
    val Ticket: ImageVector by lazy { icon("ticket", "M4 6h16a1 1 0 0 1 1 1v3a2 2 0 0 0 0 4v3a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1v-3a2 2 0 0 0 0-4V7a1 1 0 0 1 1-1z", "M9 6.5v2M9 11v2M9 15.5v2") }
    val Check: ImageVector by lazy { icon("check", "M5 12.5l4.5 4.5L19 7.5") }
    val Clock: ImageVector by lazy { icon("clock", "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0", "M12 7.5V12l3 2") }
    val Next: ImageVector by lazy { icon("next", "M5 12h13M13 6l6 6-6 6") }
    val Edit: ImageVector by lazy { icon("edit", "M4 20h4L19 9l-4-4L4 16v4z", "M13.5 6.5l4 4") }
    val Plus: ImageVector by lazy { icon("plus", "M12 5v14M5 12h14") }
    val List: ImageVector by lazy { icon("list", "M9 6h11M9 12h11M9 18h11", "M4.5 6h.01M4.5 12h.01M4.5 18h.01") }
    val Settings: ImageVector by lazy { icon("settings", "M4 7h9M17 7h3M4 17h3M11 17h9", "M13 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M7 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0") }
    val Bot: ImageVector by lazy { icon("bot", "M7.5 8h9a3 3 0 0 1 3 3v5a3 3 0 0 1 -3 3h-9a3 3 0 0 1 -3 -3v-5a3 3 0 0 1 3 -3z", "M12 4v4M9.5 13h.01M14.5 13h.01M2.5 12.5v2M21.5 12.5v2") }
    val Calendar: ImageVector by lazy { icon("calendar", "M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-11a2 2 0 0 1 2 -2z", "M4 10h16M8.5 3v4M15.5 3v4") }
    val Flag: ImageVector by lazy { icon("flag", "M5.5 21V4.5", "M5.5 4.5H17l-2 4 2 4H5.5") }
    val Timer: ImageVector by lazy { icon("timer", "M4.5 13.5a7.5 7.5 0 1 0 15 0a7.5 7.5 0 1 0 -15 0", "M10 2.5h4M12 13.5l3-3") }
    val X: ImageVector by lazy { icon("x", "M6.5 6.5l11 11M17.5 6.5l-11 11") }
    val Chevron: ImageVector by lazy { icon("chevron", "M6 9.5l6 6 6-6") }
    val Logout: ImageVector by lazy { icon("logout", "M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3", "M10 16.5L14.5 12 10 7.5M14.5 12H4") }
    val Help: ImageVector by lazy { icon("help", "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0", "M9.6 9.4a2.5 2.5 0 1 1 3.4 2.4c-.6.3-1 .8-1 1.5v.4M12 16.8h.01") }
    val Phone: ImageVector by lazy { icon("phone", "M9.5 3h5a2.5 2.5 0 0 1 2.5 2.5v13a2.5 2.5 0 0 1 -2.5 2.5h-5a2.5 2.5 0 0 1 -2.5 -2.5v-13a2.5 2.5 0 0 1 2.5 -2.5z", "M11 17.5h2") }
    val Globe: ImageVector by lazy { icon("globe", "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0", "M3.5 12h17M12 3.5c2.4 2.6 3.5 5.4 3.5 8.5s-1.1 5.9-3.5 8.5c-2.4-2.6-3.5-5.4-3.5-8.5S9.6 6.1 12 3.5z") }
    val Stop: ImageVector by lazy { icon("stop", "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0", "M8.5 12h7") }
    val Inbox: ImageVector by lazy { icon("inbox", "M4 13.5l2.4-7.2A2 2 0 0 1 8.3 5h7.4a2 2 0 0 1 1.9 1.3l2.4 7.2V18a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1z", "M4 13.5h4.5l1.5 2h4l1.5-2H20") }
    val Info: ImageVector by lazy { icon("info", "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0", "M12 11v5M12 8h.01") }
    val Alert: ImageVector by lazy { icon("alert", "M12 4l9 16H3z", "M12 10v4M12 17h.01") }
    val Gacha: ImageVector by lazy { icon("gacha", "M6.5 8.5a5.5 5.5 0 1 0 11 0a5.5 5.5 0 1 0 -11 0", "M6 13.5h12v6.5a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1z", "M14 17.5h2", "M8.8 8a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0") }
    val Reroll: ImageVector by lazy { icon("reroll", "M19.5 12a7.5 7.5 0 0 1-13.1 5M4.5 12a7.5 7.5 0 0 1 13.1-5", "M17.6 3.5V7h-3.5M6.4 20.5V17h3.5") }

    private fun icon(name: String, vararg paths: String): ImageVector {
        val b = ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        for (d in paths) {
            b.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }
}
