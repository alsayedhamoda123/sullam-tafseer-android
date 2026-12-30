package com.example.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Automatic WCAG Relative Luminance contrast helper.
 * Hardcoded text colors on buttons, badges, FABs, or switches are strictly forbidden.
 */
fun onColorFor(bg: Color): Color =
    if (bg.luminance() > 0.42f) Color(0xFF0F172A) else Color.White

@Immutable
data class AppThemePalette(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val info: Color,
) {
    val onAccent: Color get() = onColorFor(accent)
    val onSuccess: Color get() = onColorFor(success)
    val onWarning: Color get() = onColorFor(warning)
    val onError: Color get() = onColorFor(error)
    val onInfo: Color get() = onColorFor(info)
    val onBackground: Color get() = onColorFor(background)
    val onSurface: Color get() = onColorFor(surface)
}

/**
 * All 14 Islamic palettes (7 dark + 7 light).
 * Every hex color in the entire application is centralized in this single file.
 */
object ThemePalettes {

    const val DEFAULT_THEME_ID = "parchment_emerald"

    // ─── Dark Themes (6) ───────────────────────────────────────────────

    val EmeraldNight = AppThemePalette(
        id = "emerald_night",
        nameAr = "ليل زمردي",
        nameEn = "Emerald Night",
        isDark = true,
        background = Color(0xFF0B1512),
        surface = Color(0xFF12211C),
        surfaceHigh = Color(0xFF192D26),
        border = Color(0xFF244036),
        textPrimary = Color(0xFFECFDF5),
        textSecondary = Color(0xFF9CAEA7),
        accent = Color(0xFF34D399),
        success = Color(0xFF22C55E),
        warning = Color(0xFFF59E0B),
        error = Color(0xFFF87171),
        info = Color(0xFF38BDF8),
    )

    val MidnightMosque = AppThemePalette(
        id = "midnight_mosque",
        nameAr = "سماء المئذنة",
        nameEn = "Midnight Mosque",
        isDark = true,
        background = Color(0xFF0B1120),
        surface = Color(0xFF111A2E),
        surfaceHigh = Color(0xFF1A2540),
        border = Color(0xFF263554),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF94A3B8),
        accent = Color(0xFF60A5FA),
        success = Color(0xFF34D399),
        warning = Color(0xFFFBBF24),
        error = Color(0xFFFB7185),
        info = Color(0xFF38BDF8),
    )

    val ObsidianGold = AppThemePalette(
        id = "obsidian_gold",
        nameAr = "ذهب الأندلس",
        nameEn = "Obsidian Gold",
        isDark = true,
        background = Color(0xFF121110),
        surface = Color(0xFF1C1A17),
        surfaceHigh = Color(0xFF26231E),
        border = Color(0xFF3A352C),
        textPrimary = Color(0xFFFAF5EB),
        textSecondary = Color(0xFFB5AA99),
        accent = Color(0xFFD4AF37),
        success = Color(0xFF4ADE80),
        warning = Color(0xFFF59E0B),
        error = Color(0xFFF87171),
        info = Color(0xFF60A5FA),
    )

    val DeepTeal = AppThemePalette(
        id = "deep_teal",
        nameAr = "ياقوت القيروان",
        nameEn = "Deep Teal",
        isDark = true,
        background = Color(0xFF071618),
        surface = Color(0xFF0E2326),
        surfaceHigh = Color(0xFF153236),
        border = Color(0xFF21484D),
        textPrimary = Color(0xFFECFEFF),
        textSecondary = Color(0xFF94B4B8),
        accent = Color(0xFF2DD4BF),
        success = Color(0xFF34D399),
        warning = Color(0xFFFBBF24),
        error = Color(0xFFFB7185),
        info = Color(0xFF38BDF8),
    )

    val PlumManuscript = AppThemePalette(
        id = "plum_manuscript",
        nameAr = "مخطوط أرجواني",
        nameEn = "Plum Manuscript",
        isDark = true,
        background = Color(0xFF130E1A),
        surface = Color(0xFF1D1628),
        surfaceHigh = Color(0xFF281E37),
        border = Color(0xFF3D2E52),
        textPrimary = Color(0xFFF5F3FF),
        textSecondary = Color(0xFFB2A6C4),
        accent = Color(0xFFA78BFA),
        success = Color(0xFF4ADE80),
        warning = Color(0xFFFBBF24),
        error = Color(0xFFFB7185),
        info = Color(0xFF60A5FA),
    )

    val NightCedar = AppThemePalette(
        id = "night_cedar",
        nameAr = "أرز الليل",
        nameEn = "Night Cedar",
        isDark = true,
        background = Color(0xFF11140E),
        surface = Color(0xFF191F15),
        surfaceHigh = Color(0xFF232B1D),
        border = Color(0xFF34402B),
        textPrimary = Color(0xFFF4F7EE),
        textSecondary = Color(0xFFA5B09A),
        accent = Color(0xFF9CCC65),
        success = Color(0xFF4ADE80),
        warning = Color(0xFFEAB308),
        error = Color(0xFFF87171),
        info = Color(0xFF38BDF8),
    )

    val BurgundyNight = AppThemePalette(
        id = "burgundy_night",
        nameAr = "ليلي عنابي",
        nameEn = "Burgundy Night",
        isDark = true,
        background = Color(0xFF1B1217),
        surface = Color(0xFF251A20),
        surfaceHigh = Color(0xFF33242C),
        border = Color(0xFF45323C),
        textPrimary = Color(0xFFF4EBE2),
        textSecondary = Color(0xFFBCA8B0),
        accent = Color(0xFFE8A6BE),
        success = Color(0xFF3DA68E),
        warning = Color(0xFFE6BC63),
        error = Color(0xFFE58C7E),
        info = Color(0xFF93C5FD),
    )

    // ─── Light Themes (7) ──────────────────────────────────────────────

    val ParchmentEmerald = AppThemePalette(
        id = "parchment_emerald",
        nameAr = "رقّ زمردي",
        nameEn = "Parchment Emerald",
        isDark = false,
        background = Color(0xFFF7F5EE),
        surface = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFEDE9DD),
        border = Color(0xFFD8D2C2),
        textPrimary = Color(0xFF132A23),
        textSecondary = Color(0xFF52665F),
        accent = Color(0xFF1F6E54),
        success = Color(0xFF15803D),
        warning = Color(0xFFB45309),
        error = Color(0xFFB91C1C),
        info = Color(0xFF0369A1),
    )

    val IvoryGold = AppThemePalette(
        id = "ivory_gold",
        nameAr = "عاج وذهب",
        nameEn = "Ivory Gold",
        isDark = false,
        background = Color(0xFFFBF8F1),
        surface = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFF2ECE0),
        border = Color(0xFFDFD6C3),
        textPrimary = Color(0xFF1F1A12),
        textSecondary = Color(0xFF665B4B),
        accent = Color(0xFFA67C1E),
        success = Color(0xFF15803D),
        warning = Color(0xFFB45309),
        error = Color(0xFFB91C1C),
        info = Color(0xFF1D4ED8),
    )

    val AndalusSand = AppThemePalette(
        id = "andalus_sand",
        nameAr = "رمال الأندلس",
        nameEn = "Andalus Sand",
        isDark = false,
        background = Color(0xFFF8F2EC),
        surface = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFEFE5DB),
        border = Color(0xFFDACBBD),
        textPrimary = Color(0xFF261B15),
        textSecondary = Color(0xFF6B584E),
        accent = Color(0xFFB4532A),
        success = Color(0xFF15803D),
        warning = Color(0xFFB45309),
        error = Color(0xFFB91C1C),
        info = Color(0xFF0369A1),
    )

    val FajrSky = AppThemePalette(
        id = "fajr_sky",
        nameAr = "نور الفجر",
        nameEn = "Fajr Sky",
        isDark = false,
        background = Color(0xFFF3F6FB),
        surface = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFE7EDF6),
        border = Color(0xFFCFD9E8),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        accent = Color(0xFF1D4ED8),
        success = Color(0xFF15803D),
        warning = Color(0xFFB45309),
        error = Color(0xFFB91C1C),
        info = Color(0xFF0284C7),
    )

    val OliveGarden = AppThemePalette(
        id = "olive_garden",
        nameAr = "روضة الزيتون",
        nameEn = "Olive Garden",
        isDark = false,
        background = Color(0xFFF4F6F0),
        surface = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFE7ECE0),
        border = Color(0xFFD0D8C5),
        textPrimary = Color(0xFF1C2415),
        textSecondary = Color(0xFF55614A),
        accent = Color(0xFF4D6B2A),
        success = Color(0xFF15803D),
        warning = Color(0xFFB45309),
        error = Color(0xFFB91C1C),
        info = Color(0xFF0369A1),
    )

    val DamascusRose = AppThemePalette(
        id = "damascus_rose",
        nameAr = "ورد دمشق",
        nameEn = "Damascus Rose",
        isDark = false,
        background = Color(0xFFFBF5F6),
        surface = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFF2E6E9),
        border = Color(0xFFDFCCD1),
        textPrimary = Color(0xFF2A141A),
        textSecondary = Color(0xFF6E4E57),
        accent = Color(0xFF8F2D4E),
        success = Color(0xFF15803D),
        warning = Color(0xFFB45309),
        error = Color(0xFFB91C1C),
        info = Color(0xFF1D4ED8),
    )

    val BurgundyMushaf = AppThemePalette(
        id = "burgundy_mushaf",
        nameAr = "عنابي المصحف",
        nameEn = "Burgundy Mushaf",
        isDark = false,
        background = Color(0xFFFAF4EA),
        surface = Color(0xFFFFFDF8),
        surfaceHigh = Color(0xFFF1E7D8),
        border = Color(0xFFE8DCC9),
        textPrimary = Color(0xFF2A1E24),
        textSecondary = Color(0xFF6B5A60),
        accent = Color(0xFF7B2D4B),
        success = Color(0xFF2F7D6D),
        warning = Color(0xFFE3B54E),
        error = Color(0xFFA4541A),
        info = Color(0xFF8A5F10),
    )

    val all: List<AppThemePalette> = listOf(
        ParchmentEmerald,
        BurgundyMushaf,
        IvoryGold,
        AndalusSand,
        FajrSky,
        OliveGarden,
        DamascusRose,
        EmeraldNight,
        BurgundyNight,
        MidnightMosque,
        ObsidianGold,
        DeepTeal,
        PlumManuscript,
        NightCedar,
    )

    fun byId(id: String?): AppThemePalette =
        all.find { it.id == id } ?: ParchmentEmerald
}

val LocalAppThemePalette = staticCompositionLocalOf<AppThemePalette> {
    ThemePalettes.ParchmentEmerald
}
