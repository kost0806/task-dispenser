package io.github.kost0806.taskdispenser.app.widget

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.kost0806.taskdispenser.app.R
import io.github.kost0806.taskdispenser.app.ui.components.MACHINE_RATIO
import io.github.kost0806.taskdispenser.app.ui.components.reducedMotion
import io.github.kost0806.taskdispenser.app.ui.theme.TdColors
import io.github.kost0806.taskdispenser.app.ui.theme.highContrastEnabled
import io.github.kost0806.taskdispenser.core.model.ItemKind
import kotlin.math.min

// 홈 화면 위젯 화면. 시안(design/src/components/widget.js · widget.css)을 Glance 로 옮겼다.
//  - 바탕 한 장(카드·유리 없음), 색 채운 버튼은 위젯마다 하나(돌려서 뽑기 / 완료 / 앱 열기), 아래쪽에 가장 넓게.
//  - 채도 있는 색은 캡슐 등급에만. Material You 동적 색 대신 디자인 토큰의 라이트·다크 값.
//  - 모든 버튼에 글자, 높이 48.
//  - 움직임은 뽑는 중에만: 기계 안 캡슐(한 줄은 후보 캡슐 셋)이 튄다. 미리 그린 그림을 시스템이 넘긴다(Bounce.kt).
//    휴대폰에서 애니메이션을 껐으면 가만히 있고 "뽑는 중" 글자로만 알린다.
//  - 글꼴: RemoteViews 는 앱 글꼴(Pretendard)을 못 써서 시스템 글꼴. 크기·굵기는 토큰대로.

/** 휴대폰 글자 크기에 따라 줄이는 규칙(시안의 "글자 크게"). */
private class Fit(fontScale: Float, val size: WidgetSize, val width: Dp) {
    /** 130% 이상: 제목 한 줄, 기본 크기도 짧은 문구. */
    val big = fontScale >= 1.3f

    /** 200%(안드로이드 14 비선형): 메타·버튼 아이콘·"N시에 뽑음"을 빼고, 좁은 크기는 "뽑기", 한 줄은 그림을 뺀다. 1.8 부터 적용해 잘림을 막는다. */
    val huge = fontScale >= 1.8f
    val short = huge && size != WidgetSize.M

    /** 2×1 처럼 폭까지 좁은 한 줄: 그림을 뺀다. */
    val narrow = width < 250.dp
}

/** 토큰 색(라이트·다크, 고대비면 고대비 팔레트). */
private class Ink(hc: Boolean) {
    private val l = if (hc) TdColors.lightHighContrast else TdColors.light
    private val d = if (hc) TdColors.darkHighContrast else TdColors.dark
    val ink = ColorProvider(day = l.ink, night = d.ink)
    val muted = ColorProvider(day = l.inkMuted, night = d.inkMuted)
    val inverse = ColorProvider(day = l.inkInverse, night = d.inkInverse)
    val danger = ColorProvider(day = l.danger, night = d.danger)
    val starOff = ColorProvider(day = l.starOff, night = d.starOff)
    fun prioInk(level: Int) = ColorProvider(day = l.prioInk(level), night = d.prioInk(level))
}

/** [motion]: 애니메이션을 켜 뒀는지(껐으면 뽑는 중에도 캡슐이 튀지 않는다). */
private class Env(val context: Context, val fit: Fit, val ink: Ink, val hc: Boolean, val night: Boolean, val height: Dp, val motion: Boolean)

@Composable
fun WidgetContent(model: WidgetModel) {
    val context = LocalContext.current
    val size = LocalSize.current
    val widgetSize = WidgetSize.of(size.width.value, size.height.value)
    val hc = highContrastEnabled(context)
    val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val env = Env(context, Fit(context.resources.configuration.fontScale, widgetSize, size.width), Ink(hc), hc, night, size.height, !reducedMotion(context))

    // 버튼이 아닌 곳(바탕·그림·글자)을 누르면 앱의 뽑기 탭이 열린다. 버튼은 제 누름을 먼저 받는다.
    var root = GlanceModifier.fillMaxSize().appWidgetBackground()
        .background(ImageProvider(if (hc) R.drawable.td_widget_bg_hc else R.drawable.td_widget_bg))
        .clickable(open(env))
    if (Build.VERSION.SDK_INT >= 31) root = root.cornerRadius(android.R.dimen.system_app_widget_background_radius)

    when (widgetSize) {
        WidgetSize.M -> Box(root.padding(16.dp)) { LayoutM(model, env) }
        WidgetSize.S -> Box(root.padding(16.dp)) { LayoutS(model, env) }
        WidgetSize.ROW -> Box(root.padding(start = 16.dp, end = 22.dp), contentAlignment = Alignment.CenterStart) { LayoutRow(model, env) }
    }
}

// ------------------------------------------------------------------ 4×2 기본

@Composable
private fun LayoutM(m: WidgetModel, env: Env) {
    val fit = env.fit
    val draw = m.drawn
    if (m.phase == Phase.DRAWN && draw != null) {
        // 캡슐 | 등급·제목·메타 / 아래 줄: 완료 + 다시 뽑기(못 쓰면 미루기)
        val box = (env.height - 16.dp * 2 - 12.dp - 48.dp).coerceIn(44.dp, 80.dp)
        Column(GlanceModifier.fillMaxSize()) {
            Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                ArtImage(env.context, WidgetArt.capsule(env.context, draw.level, draw.kind, box, env.hc), env.night)
                Spacer(GlanceModifier.width(12.dp))
                Column(GlanceModifier.defaultWeight()) {
                    Grade(env, draw.level, draw.levelLabel, extras(draw, WidgetSize.M, fit))
                    Spacer(GlanceModifier.height(4.dp))
                    Text(draw.title, style = titleStyle(env, WidgetSize.M), maxLines = if (fit.big) 1 else 2)
                    if (!fit.huge && (draw.meta != null || draw.status != null)) {
                        Spacer(GlanceModifier.height(4.dp))
                        MetaLine(env, draw)
                    }
                }
            }
            Spacer(GlanceModifier.height(12.dp))
            Row(GlanceModifier.fillMaxWidth()) {
                PrimaryButton(env, "완료", R.drawable.td_ic_check, complete(draw.itemId), GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(8.dp))
                if (!draw.fixed && draw.rerollsLeft > 0) {
                    SecondaryButton(env, "다시 뽑기", R.drawable.td_ic_reroll, reroll(), count = draw.rerollsLeft)
                } else {
                    SecondaryButton(env, "미루기", R.drawable.td_ic_clock, actionStartActivity(WidgetLink.SNOOZE.intent(env.context)))
                }
            }
        }
        return
    }
    // 기계 | 제목·설명·(되돌리기)·버튼
    val copy = WidgetCopies.of(m, WidgetSize.M, fit.big)
    val machineWidth = min(98f, (env.height.value - 32f) / MACHINE_RATIO).dp
    Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        MachineArt(m, env, machineWidth)
        Spacer(GlanceModifier.width(16.dp))
        Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
            IconText(env, copy.title, copy.titleIcon, titleStyle(env, WidgetSize.M), if (fit.big) 1 else 2, env.ink.ink)
            Spacer(GlanceModifier.height(4.dp))
            IconText(env, copy.caption, copy.captionIcon, captionStyle(env, copy.danger), if (fit.huge) 1 else 2, if (copy.danger) env.ink.danger else env.ink.muted)
            if (m.phase == Phase.DONE) LinkButton(env, "되돌리기", undo())
            Spacer(GlanceModifier.defaultWeight())
            Actions(m, env, block = true)
        }
    }
}

// ------------------------------------------------------------------ 2×2 작게

@Composable
private fun LayoutS(m: WidgetModel, env: Env) {
    val fit = env.fit
    val draw = m.drawn
    when {
        m.phase == Phase.BEFORE || m.phase == Phase.DRAWING -> {
            // 기계 + 돌려서 뽑기
            val machineWidth = min(90f, (env.height.value - 32f - 12f - 48f) / MACHINE_RATIO).coerceAtLeast(24f).dp
            Column(GlanceModifier.fillMaxSize()) {
                Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                    MachineArt(m, env, machineWidth)
                }
                Spacer(GlanceModifier.height(12.dp))
                Actions(m, env, block = true)
            }
        }
        m.phase == Phase.DRAWN && draw != null -> {
            // 캡슐·별·라벨 / 제목 / 완료
            Column(GlanceModifier.fillMaxSize()) {
                Column(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ArtImage(env.context, WidgetArt.capsule(env.context, draw.level, draw.kind, 44.dp, env.hc), env.night)
                        Spacer(GlanceModifier.width(8.dp))
                        Column {
                            Stars(env, draw.level)
                            Spacer(GlanceModifier.height(2.dp))
                            Labels(env, draw.level, draw.levelLabel, extras(draw, WidgetSize.S, fit))
                        }
                    }
                    Spacer(GlanceModifier.height(if (fit.big) 4.dp else 8.dp))
                    Text(draw.title, style = titleStyle(env, WidgetSize.S), maxLines = if (fit.huge) 1 else 2)
                }
                Spacer(GlanceModifier.height(12.dp))
                PrimaryButton(env, "완료", R.drawable.td_ic_check, complete(draw.itemId), GlanceModifier.fillMaxWidth())
            }
        }
        else -> {
            // 제목·설명 / 버튼(끝낸 직후는 되돌리기 + 돌려서 뽑기)
            val copy = WidgetCopies.of(m, WidgetSize.S, fit.big)
            val captionLines = when {
                m.phase == Phase.DONE -> 1
                fit.big -> 2
                else -> 3
            }
            Column(GlanceModifier.fillMaxSize()) {
                Column(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    IconText(env, copy.title, copy.titleIcon, titleStyle(env, WidgetSize.S), if (fit.big) 1 else 2, env.ink.ink)
                    Spacer(GlanceModifier.height(if (fit.big) 4.dp else 8.dp))
                    Text(copy.caption, style = captionStyle(env, copy.danger), maxLines = captionLines)
                }
                Spacer(GlanceModifier.height(12.dp))
                if (m.phase == Phase.DONE) {
                    SecondaryButton(env, "되돌리기", null, undo(), GlanceModifier.fillMaxWidth())
                    Spacer(GlanceModifier.height(8.dp))
                }
                Actions(m, env, block = true)
            }
        }
    }
}

// ------------------------------------------------------------------ 4×1 한 줄

@Composable
private fun LayoutRow(m: WidgetModel, env: Env) {
    val fit = env.fit
    val draw = m.drawn
    if (m.phase == Phase.DRAWN && draw != null) {
        // 캡슐 | 제목·별·라벨 | 완료 (메타를 붙이면 둘 다 말줄임으로 잘려서 뺀다)
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                if (!fit.huge && !fit.narrow) {
                    ArtImage(env.context, WidgetArt.capsule(env.context, draw.level, draw.kind, 48.dp, env.hc), env.night)
                    Spacer(GlanceModifier.width(12.dp))
                }
                Column(GlanceModifier.defaultWeight()) {
                    Text(draw.title, style = titleStyle(env, WidgetSize.ROW), maxLines = 1)
                    Spacer(GlanceModifier.height(4.dp))
                    Grade(env, draw.level, draw.levelLabel, extras(draw, WidgetSize.ROW, fit))
                }
            }
            Spacer(GlanceModifier.width(12.dp))
            PrimaryButton(env, "완료", R.drawable.td_ic_check, complete(draw.itemId))
        }
        return
    }
    val copy = WidgetCopies.of(m, WidgetSize.ROW, fit.big)
    // 끝낸 직후는 버튼이 둘이라 그림을 뺀다. 200% 에서는 그림을 빼고, 끝낸 직후는 글자까지 빼서 두 버튼만 남긴다.
    val showArt = m.phase != Phase.DONE && !fit.huge && !fit.narrow
    val showWords = !(fit.huge && m.phase == Phase.DONE)
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
            if (showArt) {
                val pool = if (m.phase == Phase.EMPTY || m.phase == Phase.SIGNED_OUT) emptyList() else m.pool
                if (m.phase == Phase.DRAWING && env.motion) {
                    // 위로 튈 자리: 위젯 높이에서 남는 만큼(최대 16)
                    val headroom = ((env.height - 48.dp) / 2).coerceIn(0.dp, 16.dp)
                    ArtFlipper(env.context, WidgetArt.clusterFrames(env.context, pool, env.hc, headroom), env.night)
                } else {
                    ArtImage(env.context, WidgetArt.cluster(env.context, pool, env.hc), env.night)
                }
                Spacer(GlanceModifier.width(12.dp))
            }
            if (showWords) {
                Column(GlanceModifier.defaultWeight()) {
                    Text(copy.title, style = titleStyle(env, WidgetSize.ROW), maxLines = 1)
                    Spacer(GlanceModifier.height(2.dp))
                    Text(copy.caption, style = captionStyle(env, copy.danger), maxLines = 1)
                }
            }
        }
        Spacer(GlanceModifier.width(12.dp))
        if (m.phase == Phase.DONE) {
            SecondaryButton(env, "되돌리기", null, undo())
            Spacer(GlanceModifier.width(8.dp))
        }
        Actions(m, env, block = false)
    }
}

/** 기계 그림. 뽑는 중이면 안의 캡슐이 튀는 그림을 넘긴다(애니메이션을 껐으면 가만히). */
@Composable
private fun MachineArt(m: WidgetModel, env: Env, width: Dp) {
    if (m.phase == Phase.DRAWING && env.motion) {
        ArtFlipper(env.context, WidgetArt.machineFrames(env.context, m.machine, width, env.hc), env.night)
    } else {
        ArtImage(env.context, WidgetArt.machine(env.context, m.machine, width, env.hc), env.night)
    }
}

// ------------------------------------------------------------------ 상태별 버튼 (주 버튼은 색 채움 하나)

/** 뽑기 전·밀려남·뽑지 못함·끝낸 직후: 돌려서 뽑기 / 뽑는 중: 누를 수 없음 / 빈 기계: 캡슐 넣기(테두리) / 로그아웃: 앱 열기. */
@Composable
private fun Actions(m: WidgetModel, env: Env, block: Boolean) {
    val fill = if (block) GlanceModifier.fillMaxWidth() else GlanceModifier
    val drawLabel = if (env.fit.short) "뽑기" else "돌려서 뽑기"
    when (m.phase) {
        Phase.BEFORE, Phase.STALE, Phase.OFFLINE, Phase.DONE ->
            PrimaryButton(env, drawLabel, R.drawable.td_ic_gacha, actionRunCallback<DrawAction>(actionParametersOf(DrawAction.REROLL to false)), fill)
        Phase.DRAWING -> PrimaryButton(env, "뽑는 중", R.drawable.td_ic_gacha, null, fill)
        Phase.EMPTY -> SecondaryButton(env, "캡슐 넣기", R.drawable.td_ic_plus, actionStartActivity(WidgetLink.ADD.intent(env.context)), fill)
        Phase.SIGNED_OUT -> PrimaryButton(env, "앱 열기", null, actionStartActivity(WidgetLink.NOW.intent(env.context)), fill)
        Phase.DRAWN -> Unit
    }
}

private fun reroll(): Action = actionRunCallback<DrawAction>(actionParametersOf(DrawAction.REROLL to true))
private fun complete(id: String): Action = actionRunCallback<CompleteAction>(actionParametersOf(CompleteAction.ITEM to id))
private fun undo(): Action = actionRunCallback<UndoAction>()
private fun open(env: Env): Action = actionStartActivity(WidgetLink.NOW.intent(env.context))

/** 확정 / 해야하는데 / "14:32에 뽑음"(기본 크기만). */
private fun extras(draw: DrawnCard, size: WidgetSize, fit: Fit): List<String> = when {
    draw.fixed -> listOf("확정")
    // 한 줄 위젯은 폭이 모자라 "해야하는데"를 뺀다(사선 무늬가 색 아닌 표시로 남는다)
    draw.kind == ItemKind.SHOULD_DO -> if (size == WidgetSize.ROW) emptyList() else listOf("해야하는데")
    size == WidgetSize.M && !fit.huge -> listOf("${draw.drawnAt}에 뽑음")
    else -> emptyList()
}

// ------------------------------------------------------------------ 조각

private val TITLE = 22.sp
private val HEADING = 17.sp
private val CAPTION = 13.sp
private val LABEL = 14.sp

private fun titleStyle(env: Env, size: WidgetSize) =
    TextStyle(color = env.ink.ink, fontSize = if (size == WidgetSize.M) TITLE else HEADING, fontWeight = FontWeight.Bold)

private fun captionStyle(env: Env, danger: Boolean) = TextStyle(
    color = if (danger) env.ink.danger else env.ink.muted,
    fontSize = CAPTION,
    fontWeight = if (danger) FontWeight.Bold else FontWeight.Medium,
)

/** 별 다섯(중요도). 색만으로 말하지 않게 늘 라벨과 같이 쓴다. */
@Composable
private fun Stars(env: Env, level: Int, star: Dp = 14.dp) {
    Row(GlanceModifier.semantics { contentDescription = "별 ${level}개" }) {
        for (i in 1..5) {
            Image(
                ImageProvider(R.drawable.td_star), null, GlanceModifier.size(star),
                colorFilter = ColorFilter.tint(if (i <= level) env.ink.prioInk(level) else env.ink.starOff),
            )
            if (i < 5) Spacer(GlanceModifier.width(1.dp))
        }
    }
}

/** 라벨(등급 글자색, 굵게) + 덧붙임(· 확정 / · 해야하는데 / · 14:32에 뽑음). */
@Composable
private fun Labels(env: Env, level: Int, label: String, extras: List<String>) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = TextStyle(color = env.ink.prioInk(level), fontSize = CAPTION, fontWeight = FontWeight.Bold), maxLines = 1)
        if (extras.isNotEmpty()) {
            Text(
                extras.joinToString("") { " · $it" },
                style = TextStyle(color = env.ink.muted, fontSize = CAPTION, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Grade(env: Env, level: Int, label: String, extras: List<String>) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Stars(env, level)
        Spacer(GlanceModifier.width(8.dp))
        Labels(env, level, label, extras)
    }
}

/** 상태 알약 + 일정·마감 시각. */
@Composable
private fun MetaLine(env: Env, draw: DrawnCard) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        draw.status?.let { s ->
            val (bg, color) = when (s) {
                Status.NOW -> R.drawable.td_widget_pill_ink to env.ink.ink
                Status.OVERDUE -> R.drawable.td_widget_pill_danger to env.ink.danger
                Status.REVIEW -> (if (env.hc) R.drawable.td_widget_pill_ink else R.drawable.td_widget_pill_muted) to env.ink.muted
            }
            Row(GlanceModifier.background(ImageProvider(bg)).padding(horizontal = 8.dp, vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
                if (s == Status.REVIEW) {
                    Image(ImageProvider(R.drawable.td_ic_bot), null, GlanceModifier.size(13.dp), colorFilter = ColorFilter.tint(color))
                    Spacer(GlanceModifier.width(4.dp))
                }
                Text(s.label, style = TextStyle(color = color, fontSize = CAPTION, fontWeight = FontWeight.Bold), maxLines = 1)
            }
            Spacer(GlanceModifier.width(8.dp))
        }
        draw.meta?.let { meta ->
            val color = if (meta.urgent) env.ink.danger else env.ink.muted
            Image(ImageProvider(metaIcon(meta.icon)), null, GlanceModifier.size(15.dp), colorFilter = ColorFilter.tint(color))
            Spacer(GlanceModifier.width(4.dp))
            Text(meta.text, style = captionStyle(env, meta.urgent), maxLines = 1)
        }
    }
}

@DrawableRes
private fun metaIcon(icon: MetaIcon): Int = when (icon) {
    MetaIcon.CALENDAR -> R.drawable.td_ic_calendar
    MetaIcon.FLAG -> R.drawable.td_ic_flag
    MetaIcon.CLOCK -> R.drawable.td_ic_clock
    MetaIcon.TIMER -> R.drawable.td_ic_timer
}

@DrawableRes
private fun copyIcon(icon: CopyIcon): Int = when (icon) {
    CopyIcon.CHECK -> R.drawable.td_ic_check
    CopyIcon.INFO -> R.drawable.td_ic_info
    CopyIcon.ALERT -> R.drawable.td_ic_alert
}

/** 아이콘(있으면) + 글자. 아이콘은 글자 크기에 맞춘다. */
@Composable
private fun IconText(env: Env, text: String, icon: CopyIcon?, style: TextStyle, lines: Int, tint: ColorProvider) {
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        if (icon != null) {
            val size = when (style.fontSize) {
                TITLE -> 20.dp
                HEADING -> 16.dp
                else -> 15.dp
            }
            Image(ImageProvider(copyIcon(icon)), null, GlanceModifier.size(size).padding(top = 3.dp), colorFilter = ColorFilter.tint(tint))
            Spacer(GlanceModifier.width(6.dp))
        }
        Text(text, style = style, maxLines = lines)
    }
}

// ------------------------------------------------------------------ 버튼 (높이 48, 캡슐 모양, 모두 글자)

@Composable
private fun PrimaryButton(env: Env, label: String, @DrawableRes icon: Int?, action: Action?, modifier: GlanceModifier = GlanceModifier) {
    val enabled = action != null
    ButtonShell(
        modifier, if (enabled) R.drawable.td_widget_btn_primary else R.drawable.td_widget_btn_busy, action,
        if (env.fit.huge) null else icon, label, env.ink.inverse, FontWeight.Bold,
    )
}

@Composable
private fun SecondaryButton(env: Env, label: String, @DrawableRes icon: Int?, action: Action, modifier: GlanceModifier = GlanceModifier, count: Int? = null) {
    ButtonShell(
        modifier, if (env.hc) R.drawable.td_widget_btn_secondary_hc else R.drawable.td_widget_btn_secondary, action,
        if (env.fit.huge) null else icon, label, env.ink.ink, FontWeight.Medium, count,
    )
}

@Composable
private fun ButtonShell(
    modifier: GlanceModifier,
    @DrawableRes background: Int,
    action: Action?,
    @DrawableRes icon: Int?,
    label: String,
    color: ColorProvider,
    weight: FontWeight,
    count: Int? = null,
) {
    // 누를 수 없는 버튼(뽑는 중)도 누름은 받아서 버린다. 안 받으면 바탕이 받아 앱이 열린다.
    val m = modifier.height(48.dp).background(ImageProvider(background)).padding(horizontal = 16.dp)
        .clickable(action ?: actionRunCallback<IgnoreAction>())
    Row(m, horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Image(ImageProvider(icon), null, GlanceModifier.size(18.dp), colorFilter = ColorFilter.tint(color))
            Spacer(GlanceModifier.width(8.dp))
        }
        Text(label, style = TextStyle(color = color, fontSize = LABEL, fontWeight = weight), maxLines = 1)
        if (count != null) {
            Spacer(GlanceModifier.width(6.dp))
            Box(
                GlanceModifier.height(20.dp).background(ImageProvider(R.drawable.td_widget_badge)).padding(horizontal = 6.dp)
                    .semantics { contentDescription = "오늘 ${count}번 남음" },
                contentAlignment = Alignment.Center,
            ) {
                Text("$count", style = TextStyle(color = color, fontSize = CAPTION, fontWeight = FontWeight.Bold), maxLines = 1)
            }
        }
    }
}

/** 글자 버튼(되돌리기). 누르는 영역은 48. */
@Composable
private fun LinkButton(env: Env, label: String, action: Action) {
    Box(GlanceModifier.height(48.dp).padding(horizontal = 4.dp).clickable(action), contentAlignment = Alignment.CenterStart) {
        Text(label, style = TextStyle(color = env.ink.muted, fontSize = LABEL, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline), maxLines = 1)
    }
}
