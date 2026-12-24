package com.panji.headunitlauncher.ui.theme

import android.app.Activity
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.panji.headunitlauncher.R
import com.panji.headunitlauncher.data.prefs.AccentColorPreset
import com.panji.headunitlauncher.data.prefs.ThemeMode
import java.util.Calendar

val JakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
)

object HeadunitRadii {
    val small: Dp = 12.dp
    val medium: Dp = 18.dp
    val large: Dp = 24.dp
}

data class HeadunitColors(
    val background: Color,
    val dockBackground: Color,
    val cardSurface: Color,
    val cardSurfaceElevated: Color,
    val cardBorder: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val isDark: Boolean,
)

val LocalHeadunitColors = staticCompositionLocalOf {
    buildHeadunitColors(isDark = true, accent = Color(0xFF02A7FF))
}

private fun buildHeadunitColors(isDark: Boolean, accent: Color): HeadunitColors {
    val resolvedAccent = if (!isDark) {
        when (accent) {
            Color(0xFFFFFFFF) -> Color(0xFF1E293B)
            Color(0xFF02A7FF) -> Color(0xFF0369A1)
            Color(0xFF18E05A) -> Color(0xFF047857)
            Color(0xFFF9A845) -> Color(0xFFB45309)
            Color(0xFFFF0048) -> Color(0xFFBE123C)
            else -> accent
        }
    } else {
        accent
    }
    val onAccent = if (resolvedAccent.luminance() > 0.6f) Color.Black else Color.White

    return if (isDark) {
        HeadunitColors(
            background = Color(0xFF000000),
            dockBackground = Color(0xFF050507),
            cardSurface = Color(0xFF0B0C10),
            cardSurfaceElevated = Color(0xFF12141A),
            cardBorder = Color(0xFF1F242E),
            primaryText = Color(0xFFF5F7FA),
            secondaryText = Color(0xFF93A1B8),
            accent = resolvedAccent,
            onAccent = onAccent,
            accentSoft = resolvedAccent.copy(alpha = 0.16f),
            success = Color(0xFF18E05A),
            warning = Color(0xFFF9A845),
            danger = Color(0xFFFF4D6A),
            isDark = true,
        )
    } else {
        HeadunitColors(
            background = Color(0xFFE0E6EE),
            dockBackground = Color(0xFFD7DADB),
            cardSurface = Color(0xFFF4F7FB),
            cardSurfaceElevated = Color(0xFFFFFFFF),
            cardBorder = Color(0xFFC5D0DE),
            primaryText = Color(0xFF121826),
            secondaryText = Color(0xFF4F5D73),
            accent = resolvedAccent,
            onAccent = onAccent,
            accentSoft = resolvedAccent.copy(alpha = 0.14f),
            success = Color(0xFF047857),
            warning = Color(0xFFB45309),
            danger = Color(0xFFDC2626),
            isDark = false,
        )
    }
}

fun resolveIsDark(themeMode: ThemeMode, isMcuHeadlightNight: Boolean = false): Boolean {
    return when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.AUTO_TIME -> {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            hour < 6 || hour >= 18
        }
        ThemeMode.AUTO_MCU -> isMcuHeadlightNight
    }
}

private val HeadunitTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = JakartaSansFamily,
        fontSize = 64.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
    ),
    headlineLarge = TextStyle(
        fontFamily = JakartaSansFamily,
        fontSize = 30.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontFamily = JakartaSansFamily,
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontFamily = JakartaSansFamily,
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyLarge = TextStyle(
        fontFamily = JakartaSansFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontFamily = JakartaSansFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelMedium = TextStyle(
        fontFamily = JakartaSansFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
    ),
)

@Composable
fun HeadunitLauncherTheme(
    themeMode: ThemeMode,
    accentPreset: AccentColorPreset,
    isMcuHeadlightNight: Boolean = false,
    content: @Composable () -> Unit,
) {
    var timeTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(themeMode) {
        if (themeMode == ThemeMode.AUTO_TIME) {
            while (true) {
                delay(60_000L)
                timeTick++
            }
        }
    }
    @Suppress("UNUSED_EXPRESSION")
    timeTick
    val isDark = resolveIsDark(themeMode, isMcuHeadlightNight)
    val accentColor = Color(accentPreset.hex)
    val colors = buildHeadunitColors(isDark = isDark, accent = accentColor)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val bgArgb = colors.background.toArgb()
                @Suppress("DEPRECATION")
                window.statusBarColor = bgArgb
                @Suppress("DEPRECATION")
                window.navigationBarColor = bgArgb
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    val materialScheme = if (isDark) {
        darkColorScheme(
            primary = colors.accent,
            background = colors.background,
            surface = colors.cardSurface,
            onPrimary = colors.onAccent,
            onBackground = colors.primaryText,
            onSurface = colors.primaryText,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            background = colors.background,
            surface = colors.cardSurface,
            onPrimary = colors.onAccent,
            onBackground = colors.primaryText,
            onSurface = colors.primaryText,
        )
    }

    CompositionLocalProvider(
        LocalHeadunitColors provides colors,
        LocalTextStyle provides TextStyle(fontFamily = JakartaSansFamily),
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = HeadunitTypography,
            content = content,
        )
    }
}
