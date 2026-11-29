package com.example.habittracker.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppTheme(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    OLED("OLED (true black)"),
    FLEXOKI("Flexoki"),
    ;

    companion object {
        fun parse(raw: String?): AppTheme =
            entries.firstOrNull { it.name.equals(raw?.uppercase(), ignoreCase = true) } ?: SYSTEM
    }
}

/** Flexoki — Steph Ango's inky scheme (https://stephango.com/flexoki). */
object Flexoki {
    // Base
    val paper = Color(0xFFFFFCF0)
    val black = Color(0xFF100F0F)
    // 200–950 scale
    val s200 = Color(0xFFCECDC3)
    val s300 = Color(0xFFB7B5AC)
    val s400 = Color(0xFF878580)
    val s600 = Color(0xFF6F6E69)
    val s800 = Color(0xFF343331)
    val s900 = Color(0xFF282726)
    val s950 = Color(0xFF1C1B1A)
    // Accents (light / dark variants)
    val redLight = Color(0xFFAF3029);  val redDark = Color(0xFFD14D41)
    val blueLight = Color(0xFF205EA6); val blueDark = Color(0xFF4385BE)
    val purpleLight = Color(0xFF5E409D); val purpleDark = Color(0xFF8B7EC8)
    val cyanLight = Color(0xFF24837B); val cyanDark = Color(0xFF3AA99F)
}

private val LightColors = lightColorScheme(
    primary = InkBlack,
    onPrimary = Color.White,
    background = Color.White,
    surface = Color.White,
    onBackground = InkBlack,
    onSurface = InkBlack,
    outlineVariant = Color(0xFF9CA3AF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE5E7EB),
    onPrimary = InkBlack,
    background = Color(0xFF0B0F19),
    surface = Color(0xFF111827),
    onBackground = Color(0xFFE5E7EB),
    onSurface = Color(0xFFE5E7EB),
    outlineVariant = Color(0xFF374151),
)

/** OLED: true black backgrounds so pixels switch off on AMOLED screens. */
private val OledColors = darkColorScheme(
    primary = Color(0xFFE5E7EB),
    onPrimary = Color.Black,
    background = Color.Black,
    surface = Color.Black,
    surfaceVariant = Color(0xFF0D0D0D),
    onBackground = Color(0xFFE5E7EB),
    onSurface = Color(0xFFE5E7EB),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF3F3F46),
    outlineVariant = Color(0xFF27272A),
)

private val FlexokiLight = lightColorScheme(
    primary = Flexoki.blueLight,
    onPrimary = Flexoki.paper,
    secondary = Flexoki.purpleLight,
    onSecondary = Flexoki.paper,
    tertiary = Flexoki.cyanLight,
    error = Flexoki.redLight,
    background = Flexoki.paper,
    surface = Flexoki.paper,
    surfaceVariant = Flexoki.s200,
    onBackground = Flexoki.black,
    onSurface = Flexoki.black,
    onSurfaceVariant = Flexoki.s600,
    outline = Flexoki.s400,
    outlineVariant = Flexoki.s300,
)

private val FlexokiDark = darkColorScheme(
    primary = Flexoki.blueDark,
    onPrimary = Flexoki.black,
    secondary = Flexoki.purpleDark,
    onSecondary = Flexoki.black,
    tertiary = Flexoki.cyanDark,
    error = Flexoki.redDark,
    background = Flexoki.black,
    surface = Flexoki.s950,
    surfaceVariant = Flexoki.s900,
    onBackground = Flexoki.s200,
    onSurface = Flexoki.s200,
    onSurfaceVariant = Flexoki.s400,
    outline = Flexoki.s600,
    outlineVariant = Flexoki.s800,
)

@Composable
fun HabitTrackerTheme(
    appTheme: AppTheme = AppTheme.SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (appTheme) {
        AppTheme.SYSTEM -> systemDark
        AppTheme.LIGHT -> false
        AppTheme.DARK, AppTheme.OLED -> true
        AppTheme.FLEXOKI -> systemDark
    }
    val scheme = when (appTheme) {
        AppTheme.SYSTEM -> if (systemDark) DarkColors else LightColors
        AppTheme.LIGHT -> LightColors
        AppTheme.DARK -> DarkColors
        AppTheme.OLED -> OledColors
        AppTheme.FLEXOKI -> if (dark) FlexokiDark else FlexokiLight
    }

    // Keep status-bar icons readable against the chosen theme.
    val view = LocalView.current
    DisposableEffect(dark) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark
        }
        onDispose { }
    }

    MaterialTheme(colorScheme = scheme, content = content)
}
