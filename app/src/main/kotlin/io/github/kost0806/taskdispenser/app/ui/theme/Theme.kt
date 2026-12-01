package io.github.kost0806.taskdispenser.app.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.kost0806.taskdispenser.app.R

/** Pretendard (OFL-1.1, assets/licenses). 400·600·800 세 굵기만 넣고 나머지는 가까운 굵기로 그린다. */
val Pretendard = FontFamily(
    Font(R.font.pretendard_regular, FontWeight.Normal),
    Font(R.font.pretendard_semibold, FontWeight.SemiBold),
    Font(R.font.pretendard_extrabold, FontWeight.ExtraBold),
)

val LocalTdPalette = staticCompositionLocalOf { TdColors.light }
val LocalTdType = staticCompositionLocalOf { TdTypography() }

/** 디자인 토큰 꺼내 쓰기: Td.colors.ink, Td.type.body … */
object Td {
    val colors: TdPalette
        @Composable @ReadOnlyComposable get() = LocalTdPalette.current
    val type: TdTypography
        @Composable @ReadOnlyComposable get() = LocalTdType.current
}

/** OS 의 "대비 높이기"(Android 14+). 켜져 있으면 고대비 팔레트를 쓴다 (DESIGN.md 원칙 3·7). */
fun highContrastEnabled(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= 34) {
        (context.getSystemService(UiModeManager::class.java)?.contrast ?: 0f) >= 0.5f
    } else {
        false
    }

@Composable
fun TdTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val highContrast = remember(context) { highContrastEnabled(context) }
    val c = when {
        dark && highContrast -> TdColors.darkHighContrast
        dark -> TdColors.dark
        highContrast -> TdColors.lightHighContrast
        else -> TdColors.light
    }
    val type = remember { TdTypography(Pretendard) }
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.ink, onPrimary = c.inkInverse, secondary = c.ink, onSecondary = c.inkInverse,
            background = c.bg, onBackground = c.ink, surface = c.bg, onSurface = c.ink,
            surfaceVariant = c.surfaceSunken, onSurfaceVariant = c.inkMuted,
            surfaceContainer = c.bg, surfaceContainerHigh = c.bg, surfaceContainerHighest = c.surfaceSunken,
            surfaceContainerLow = c.bg, surfaceContainerLowest = c.bg,
            outline = c.lineStrong, outlineVariant = c.line, error = c.danger,
        )
    } else {
        lightColorScheme(
            primary = c.ink, onPrimary = c.inkInverse, secondary = c.ink, onSecondary = c.inkInverse,
            background = c.bg, onBackground = c.ink, surface = c.bg, onSurface = c.ink,
            surfaceVariant = c.surfaceSunken, onSurfaceVariant = c.inkMuted,
            surfaceContainer = c.bg, surfaceContainerHigh = c.bg, surfaceContainerHighest = c.surfaceSunken,
            surfaceContainerLow = c.bg, surfaceContainerLowest = c.bg,
            outline = c.lineStrong, outlineVariant = c.line, error = c.danger,
        )
    }
    val typography = Typography(
        displaySmall = type.display, headlineSmall = type.title, titleLarge = type.title, titleMedium = type.heading,
        bodyLarge = type.body, bodyMedium = type.body, bodySmall = type.caption,
        labelLarge = type.label, labelMedium = type.label, labelSmall = type.caption,
    )
    MaterialTheme(colorScheme = scheme, typography = typography) {
        CompositionLocalProvider(LocalTdPalette provides c, LocalTdType provides type, LocalContentColor provides c.ink) {
            content()
        }
    }
}
