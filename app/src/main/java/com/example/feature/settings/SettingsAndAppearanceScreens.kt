package com.example.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.data.DeveloperContact
import com.example.core.designsystem.components.SullamBadge
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.theme.AmiriFontFamily
import com.example.core.designsystem.theme.AppThemePalette
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.QuranFontScale
import com.example.core.designsystem.theme.SullamSpacing
import com.example.core.designsystem.theme.ThemePalettes
import com.example.core.designsystem.theme.quranVerseTextStyle
import com.example.core.preferences.UserPreferences

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onOpenAppearance: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenProgress: () -> Unit,
    onFontScaleChange: (QuranFontScale) -> Unit,
    onShowTafsirDefaultChange: (Boolean) -> Unit,
    onDailyGoalChange: (Int) -> Unit,
    onReminderToggle: (Boolean) -> Unit,
    onExportJsonProvider: () -> String,
    onResetProgress: () -> Unit,
    onOpenTafsirSettings: () -> Unit = {},
    onPostSessionWordToggle: (Boolean) -> Unit = {},
    onOrnamentationToggle: (Boolean) -> Unit = {},
    onExportWordsJsonSuspend: (suspend () -> String)? = null,
) {
    val palette = LocalAppThemePalette.current
    val activePalette = ThemePalettes.byId(preferences.themeId)
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var showResetDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var wordsExportMessage by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportJsonProvider().toByteArray(Charsets.UTF_8))
                }
                exportMessage = "تم حفظ نسخة التقدم بنجاح"
            }
        }
    }

    val exportWordsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val provider = onExportWordsJsonSuspend
        if (uri != null && provider != null) {
            scope.launch {
                runCatching {
                    val json = provider()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    wordsExportMessage = "تم تصدير الكلمات ومعانيها بنجاح"
                }.onFailure {
                    wordsExportMessage = "تعذّر التصدير: ${it.message.orEmpty()}"
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = SullamSpacing.maxReadingWidth),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
            }

            // Appearance & Reading
            item {
                SectionLabel(stringResource(R.string.settings_section_appearance))
                Spacer(modifier = Modifier.height(8.dp))
                SullamCard(contentPadding = PaddingValues(0.dp)) {
                    SettingsRow(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(R.string.settings_appearance),
                        subtitle = "${activePalette.nameAr} · ${activePalette.nameEn}",
                        onClick = onOpenAppearance,
                        modifier = Modifier.testTag("settings_appearance_row"),
                    )
                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.TextFields, contentDescription = null, tint = palette.accent)
                            Text(
                                text = stringResource(R.string.settings_quran_font_size),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            QuranFontScale.entries.forEach { scale ->
                                val selected = preferences.quranFontScale == scale
                                FilterChip(
                                    selected = selected,
                                    onClick = { onFontScaleChange(scale) },
                                    label = {
                                        Text(
                                            when (scale) {
                                                QuranFontScale.SMALL -> stringResource(R.string.font_scale_small)
                                                QuranFontScale.NORMAL -> stringResource(R.string.font_scale_normal)
                                                QuranFontScale.LARGE -> stringResource(R.string.font_scale_large)
                                                QuranFontScale.EXTRA_LARGE -> stringResource(R.string.font_scale_xl)
                                            },
                                            maxLines = 1,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accent,
                                        selectedLabelColor = palette.onAccent,
                                        containerColor = palette.surfaceHigh,
                                        labelColor = palette.textPrimary,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceHigh,
                        ) {
                            Text(
                                text = stringResource(R.string.appearance_preview_ayah),
                                style = quranVerseTextStyle(preferences.quranFontScale),
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_show_tafsir_default),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = preferences.showTafsirByDefault,
                            onCheckedChange = onShowTafsirDefaultChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent,
                            ),
                        )
                    }
                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "إظهار الزخرفة الإسلامية الخفيفة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = preferences.showOrnamentation,
                            onCheckedChange = onOrnamentationToggle,
                            modifier = Modifier.testTag("toggle_ornamentation_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent,
                            ),
                        )
                    }
                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "بطاقة «معنى جديد» بعد نهاية كل جلسة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = preferences.postSessionWordEnabled,
                            onCheckedChange = onPostSessionWordToggle,
                            modifier = Modifier.testTag("toggle_post_session_word_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent,
                            ),
                        )
                    }
                }
            }

            // Learning & Daily Goal
            item {
                SectionLabel(stringResource(R.string.settings_section_learning))
                Spacer(modifier = Modifier.height(8.dp))
                SullamCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = stringResource(R.string.settings_daily_goal, preferences.dailyGoalXp),
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                    )
                    Slider(
                        value = preferences.dailyGoalXp.toFloat(),
                        onValueChange = { onDailyGoalChange(it.toInt()) },
                        valueRange = 20f..150f,
                        steps = 12,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.surfaceHigh,
                        ),
                    )
                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = palette.accent)
                            Column {
                                Text(stringResource(R.string.settings_reminder), style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(
                                    stringResource(
                                        R.string.settings_reminder_time,
                                        "%02d:%02d".format(preferences.reminderHour, preferences.reminderMinute),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                        Switch(
                            checked = preferences.reminderEnabled,
                            onCheckedChange = onReminderToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent,
                            ),
                        )
                    }
                }
            }

            // Data & Content
            item {
                SectionLabel(stringResource(R.string.settings_section_data))
                Spacer(modifier = Modifier.height(8.dp))
                SullamCard(contentPadding = PaddingValues(0.dp)) {
                    SettingsRow(
                        icon = Icons.Rounded.Bookmark,
                        title = stringResource(R.string.settings_bookmarks),
                        subtitle = "الآيات والصفحات المحفوظة والملاحظات",
                        onClick = onOpenBookmarks,
                    )
                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Rounded.Insights,
                        title = stringResource(R.string.progress_title),
                        subtitle = "الإحصائيات والإنجازات الهادئة",
                        onClick = onOpenProgress,
                    )
                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Rounded.DownloadDone,
                        title = "التفاسير الافتراضية والتنزيلات",
                        subtitle = "ترتيب التبويبات وتنزيل ابن كثير والطبري والسعدي والبغوي أوفلاين",
                        onClick = onOpenTafsirSettings,
                        modifier = Modifier.testTag("settings_tafsir_row"),
                    )
                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Rounded.FileUpload,
                        title = "تصدير الكلمات ومعانيها (JSON)",
                        subtitle = wordsExportMessage ?: "تصدير معجم السراج بمعرّفات surah:ayah:position",
                        onClick = { exportWordsLauncher.launch("sullam_quran_words.json") },
                        modifier = Modifier.testTag("settings_export_words_row"),
                    )
                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Rounded.FileUpload,
                        title = stringResource(R.string.settings_export_progress),
                        subtitle = exportMessage ?: "نسخة احتياطية محلية لتقدّمك",
                        onClick = { exportLauncher.launch("sullam_tafsir_progress.json") },
                    )
                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Rounded.DeleteForever,
                        title = stringResource(R.string.settings_reset_progress),
                        subtitle = "يمسح التقدّم والمراجعات فقط دون المحتوى",
                        tint = palette.error,
                        onClick = { showResetDialog = true },
                    )
                }
            }

            // About
            item {
                SectionLabel(stringResource(R.string.settings_section_about))
                Spacer(modifier = Modifier.height(8.dp))
                SullamCard(contentPadding = PaddingValues(0.dp)) {
                    SettingsRow(
                        icon = Icons.Rounded.Info,
                        title = stringResource(R.string.settings_about_title),
                        subtitle = stringResource(R.string.settings_version_label),
                        onClick = { showAboutDialog = true },
                    )
                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                    SettingsRow(
                        icon = Icons.Rounded.Chat,
                        title = "المساهمة والتواصل مع المطوّر",
                        subtitle = "واتساب: ${DeveloperContact.WHATSAPP_DISPLAY}",
                        tint = palette.success,
                        onClick = {
                            DeveloperContact.openWhatsApp(
                                context,
                                "السلام عليكم، أود التواصل معك بخصوص تطبيق سُلَّم التفسير أو المساهمة في المحتوى.",
                            )
                        },
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = palette.surface,
            title = { Text(stringResource(R.string.settings_reset_dialog_title), color = palette.textPrimary) },
            text = { Text(stringResource(R.string.settings_reset_dialog_body), color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onResetProgress()
                    showResetDialog = false
                }) {
                    Text(stringResource(R.string.action_confirm), color = palette.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
                }
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = palette.surface,
            title = { Text(stringResource(R.string.settings_about_title), color = palette.textPrimary) },
            text = { Text(stringResource(R.string.settings_about_body), color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text(stringResource(R.string.action_close), color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalAppThemePalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = palette.accent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: androidx.compose.ui.graphics.Color? = null,
) {
    val palette = LocalAppThemePalette.current
    val iconColor = tint ?: palette.accent
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = RoundedCornerShape(10.dp),
            color = iconColor.copy(alpha = 0.14f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tint ?: palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Icon(
            Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = palette.textSecondary,
        )
    }
}

/**
 * Full 12-Theme Appearance Screen with quick filter (الكل / داكن / فاتح),
 * mini-preview cards showing background, surface, 4 semantic swatches, and Quran preview,
 * plus instant DataStore persistence.
 */
@Composable
fun AppearanceScreen(
    activeThemeId: String,
    onSelectTheme: (String) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    var filterMode by remember { mutableIntStateOf(0) } // 0=all, 1=dark, 2=light

    val displayedPalettes = remember(filterMode) {
        when (filterMode) {
            1 -> ThemePalettes.all.filter { it.isDark }
            2 -> ThemePalettes.all.filter { !it.isDark }
            else -> ThemePalettes.all
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = SullamSpacing.maxReadingWidth)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = palette.textPrimary,
                    )
                }
                Text(
                    text = stringResource(R.string.appearance_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
            }
            Text(
                text = stringResource(R.string.appearance_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    0 to stringResource(R.string.appearance_filter_all),
                    1 to stringResource(R.string.appearance_filter_dark),
                    2 to stringResource(R.string.appearance_filter_light),
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = filterMode == mode,
                        onClick = { filterMode = mode },
                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent,
                            selectedLabelColor = palette.onAccent,
                            containerColor = palette.surface,
                            labelColor = palette.textPrimary,
                        ),
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = SullamSpacing.maxReadingWidth),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(displayedPalettes, key = { it.id }) { item ->
                ThemePreviewCard(
                    theme = item,
                    selected = item.id == activeThemeId,
                    onClick = { onSelectTheme(item.id) },
                )
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    theme: AppThemePalette,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val activeUiPalette = LocalAppThemePalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("theme_card_${theme.id}"),
        shape = RoundedCornerShape(18.dp),
        color = theme.background,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) activeUiPalette.accent else theme.border,
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Mini nested surface card showing ayah preview
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = theme.surface,
                border = BorderStroke(1.dp, theme.border),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.appearance_preview_ayah),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = AmiriFontFamily),
                        color = theme.textPrimary,
                        maxLines = 1,
                    )
                    // 4 core semantic swatches
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(theme.accent, theme.success, theme.warning, theme.info).forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(swatch),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = theme.nameAr,
                        style = MaterialTheme.typography.titleSmall,
                        color = theme.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = theme.nameEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textSecondary,
                        maxLines = 1,
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.appearance_active),
                        tint = theme.accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}
