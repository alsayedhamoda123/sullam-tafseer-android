package com.example.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Modern, geometric Arabic UI typeface (Alexandria) with 5 true static weights (400–800).
 */
val AppUiFontFamily = FontFamily(
    Font(R.font.alexandria_regular, FontWeight.Normal),
    Font(R.font.alexandria_medium, FontWeight.Medium),
    Font(R.font.alexandria_semibold, FontWeight.SemiBold),
    Font(R.font.alexandria_bold, FontWeight.Bold),
    Font(R.font.alexandria_extrabold, FontWeight.ExtraBold),
)

/**
 * Authentic full Uthmanic Quranic typeface (Amiri Quran) for Ayahs and Quranic vocabulary.
 */
val UthmanicQuranFontFamily = FontFamily(
    Font(R.font.amiri_quran, FontWeight.Normal),
    Font(R.font.amiri_quran, FontWeight.Medium),
    Font(R.font.amiri_quran, FontWeight.SemiBold),
    Font(R.font.amiri_quran, FontWeight.Bold),
)

/** Backwards-compatible alias pointing to the Uthmanic Quran font. */
val AmiriFontFamily = UthmanicQuranFontFamily

val NotoNaskhArabicFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Medium),
    Font(R.font.noto_naskh_arabic, FontWeight.SemiBold),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold),
)

enum class QuranFontScale(val key: String, val multiplier: Float) {
    SMALL("small", 0.88f),
    NORMAL("normal", 1.0f),
    LARGE("large", 1.18f),
    EXTRA_LARGE("xl", 1.36f);

    companion object {
        fun fromKey(key: String?): QuranFontScale =
            entries.find { it.key == key } ?: NORMAL
    }
}

val LocalQuranFontScale = staticCompositionLocalOf { QuranFontScale.NORMAL }

fun quranVerseTextStyle(scale: QuranFontScale): TextStyle = TextStyle(
    fontFamily = UthmanicQuranFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = (26f * scale.multiplier).sp,
    lineHeight = (54f * scale.multiplier).sp,
    letterSpacing = 0.sp,
)

fun quranWordTextStyle(scale: QuranFontScale): TextStyle = TextStyle(
    fontFamily = UthmanicQuranFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = (32f * scale.multiplier).sp,
    lineHeight = (58f * scale.multiplier).sp,
    letterSpacing = 0.sp,
)

fun tafsirBodyTextStyle(scale: QuranFontScale): TextStyle = TextStyle(
    fontFamily = AppUiFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = (15.5f * scale.multiplier).sp,
    lineHeight = (28f * scale.multiplier).sp,
    letterSpacing = 0.sp,
)

fun scaledSp(base: Float, scale: QuranFontScale): TextUnit = (base * scale.multiplier).sp

val SullamTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 23.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.15).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 24.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 26.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    ),
)
