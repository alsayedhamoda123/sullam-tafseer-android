package com.example.core.designsystem.theme

import android.app.Activity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat

private fun AppThemePalette.toColorScheme(): ColorScheme {
    val scheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = surfaceHigh,
            onPrimaryContainer = textPrimary,
            secondary = info,
            onSecondary = onInfo,
            secondaryContainer = surfaceHigh,
            onSecondaryContainer = textPrimary,
            tertiary = success,
            onTertiary = onSuccess,
            background = background,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = textSecondary,
            outline = border,
            outlineVariant = border.copy(alpha = 0.6f),
            error = error,
            onError = onError,
            errorContainer = error.copy(alpha = 0.16f),
            onErrorContainer = textPrimary,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = surfaceHigh,
            onPrimaryContainer = textPrimary,
            secondary = info,
            onSecondary = onInfo,
            secondaryContainer = surfaceHigh,
            onSecondaryContainer = textPrimary,
            tertiary = success,
            onTertiary = onSuccess,
            background = background,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = textSecondary,
            outline = border,
            outlineVariant = border.copy(alpha = 0.6f),
            error = error,
            onError = onError,
            errorContainer = error.copy(alpha = 0.12f),
            onErrorContainer = textPrimary,
        )
    }
    return scheme
}

@Composable
fun SullamTheme(
    palette: AppThemePalette = ThemePalettes.ParchmentEmerald,
    quranFontScale: QuranFontScale = QuranFontScale.NORMAL,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !palette.isDark
                controller.isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalAppThemePalette provides palette,
        LocalQuranFontScale provides quranFontScale,
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = SullamTypography,
            shapes = SullamShapes,
            content = content,
        )
    }
}

object SullamThemeDefaults {
    val palette: AppThemePalette
        @Composable get() = LocalAppThemePalette.current

    val quranFontScale: QuranFontScale
        @Composable get() = LocalQuranFontScale.current
}
