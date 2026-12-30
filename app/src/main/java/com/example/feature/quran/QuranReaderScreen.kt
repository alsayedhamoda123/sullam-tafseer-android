package com.example.feature.quran

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.DownloadedTafsirPackEntity
import com.example.core.database.QuranBookmarkEntity
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.QuranFontScale
import com.example.core.designsystem.theme.UthmanicQuranFontFamily
import com.example.core.designsystem.theme.tafsirBodyTextStyle
import com.example.core.preferences.UserPreferences
import com.example.core.quran.AyahInfo
import com.example.core.quran.AyahWordInfo
import com.example.core.quran.QuranRepository
import com.example.core.quran.SurahInfo
import com.example.core.quran.TafsirLoadState
import com.example.core.quran.TafsirSourceInfo
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuranReaderScreen(
    surahId: Int,
    initialAyah: Int,
    surahs: List<SurahInfo>,
    tafsirSources: List<TafsirSourceInfo>,
    downloadedPacks: List<DownloadedTafsirPackEntity>,
    bookmarks: List<QuranBookmarkEntity>,
    preferences: UserPreferences,
    quranViewModel: QuranViewModel,
    onBack: () -> Unit,
    onOpenWordDetail: (wordId: String) -> Unit,
    onChangeFontScale: (QuranFontScale) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalAppThemePalette.current
    val scope = rememberCoroutineScope()
    val surah = remember(surahs, surahId) { surahs.firstOrNull { it.id == surahId } }

    var ayahs by remember(surahId) { mutableStateOf<List<AyahInfo>>(emptyList()) }
    var isLoading by remember(surahId) { mutableStateOf(true) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showTafsirSheet by remember { mutableStateOf(false) }

    LaunchedEffect(surahId) {
        isLoading = true
        ayahs = quranViewModel.loadAyahsForSurah(surahId)
        isLoading = false
    }

    val safeInitialPage = remember(ayahs.size, initialAyah) {
        if (ayahs.isEmpty()) 0 else (initialAyah - 1).coerceIn(0, ayahs.lastIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top App Bar
        Surface(
            color = palette.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(0.5.dp, palette.border.copy(alpha = 0.6f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("quran_reader_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "رجوع لقائمة السور",
                        tint = palette.textPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = surah?.let { "سورة ${it.nameAr}" } ?: "سورة $surahId",
                        fontFamily = UthmanicQuranFontFamily,
                        fontSize = 20.sp,
                        color = palette.textPrimary,
                        maxLines = 1,
                    )
                    if (surah != null) {
                        Text(
                            text = "${surah.revelationType} · ${surah.ayahCount} آية",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                    }
                }
                IconButton(
                    onClick = { showJumpDialog = true },
                    modifier = Modifier.testTag("quran_jump_ayah_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pin,
                        contentDescription = "انتقال سريع لرقم آية",
                        tint = palette.accent,
                    )
                }
                IconButton(
                    onClick = {
                        val scales = QuranFontScale.entries
                        val nextIdx = (scales.indexOf(preferences.quranFontScale) + 1) % scales.size
                        onChangeFontScale(scales[nextIdx])
                    },
                    modifier = Modifier.testTag("quran_font_scale_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatSize,
                        contentDescription = "تغيير حجم الخط",
                        tint = palette.accent,
                    )
                }
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent)
            }
            return@Column
        }

        if (ayahs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "لا توجد آيات متوفرة لهذه السورة",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                )
            }
            return@Column
        }

        val pagerState = rememberPagerState(
            initialPage = safeInitialPage,
            pageCount = { ayahs.size },
        )

        val currentAyah = ayahs[pagerState.currentPage]
        val isBookmarked = remember(bookmarks, surahId, currentAyah.ayah) {
            bookmarks.any { it.surah == surahId && it.ayah == currentAyah.ayah }
        }

        // Remember last read position
        LaunchedEffect(surahId, currentAyah.ayah) {
            quranViewModel.saveLastQuranPosition(surahId, currentAyah.ayah)
        }

        // Progress indicator + swipe hint row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "الآية ${currentAyah.ayah} من ${ayahs.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent,
                )
                Text(
                    text = "اسحب أفقياً للتنقل بين الآيات",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (pagerState.currentPage + 1).toFloat() / ayahs.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = palette.accent,
                trackColor = palette.border.copy(alpha = 0.5f),
            )
        }

        // RTL-aware HorizontalPager between ayahs
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { pageIdx ->
            val ayah = ayahs[pageIdx]
            AyahPageContent(
                ayah = ayah,
                surahName = surah?.nameAr ?: "سورة $surahId",
                defaultTafsirId = preferences.defaultTafsirId,
                fontScale = preferences.quranFontScale,
                quranViewModel = quranViewModel,
                isBookmarked = bookmarks.any { it.surah == surahId && it.ayah == ayah.ayah },
                onToggleBookmark = { quranViewModel.toggleQuranBookmark(surahId, ayah.ayah) },
                onOpenWordDetail = onOpenWordDetail,
                onOpenOtherTafsirs = { showTafsirSheet = true },
            )
        }

        // Bottom quick nav row (Prev / Other Tafsirs / Next)
        Surface(
            color = palette.surface,
            border = BorderStroke(0.5.dp, palette.border.copy(alpha = 0.6f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            if (pagerState.currentPage > 0) {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        }
                    },
                    enabled = pagerState.currentPage > 0,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "الآية السابقة",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("السابقة")
                }

                Button(
                    onClick = { showTafsirSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_other_tafsirs_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "تفاسير أخرى وتدبر",
                        maxLines = 1,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            if (pagerState.currentPage < ayahs.lastIndex) {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    enabled = pagerState.currentPage < ayahs.lastIndex,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("التالية")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "الآية التالية",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Jump to Ayah Number Dialog
        if (showJumpDialog) {
            var inputNum by remember { mutableStateOf(currentAyah.ayah.toString()) }
            AlertDialog(
                onDismissRequest = { showJumpDialog = false },
                title = { Text("انتقال سريع إلى آية") },
                text = {
                    OutlinedTextField(
                        value = inputNum,
                        onValueChange = { ch -> inputNum = ch.filter { it.isDigit() } },
                        label = { Text("رقم الآية (1 – ${ayahs.size})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val target = inputNum.toIntOrNull()?.coerceIn(1, ayahs.size) ?: 1
                            showJumpDialog = false
                            scope.launch { pagerState.scrollToPage(target - 1) }
                        },
                    ) {
                        Text("انتقال")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showJumpDialog = false }) {
                        Text("إلغاء")
                    }
                },
            )
        }

        // «تفاسير أخرى وتدبر» Bottom Sheet with lazy single-tab loading & download controls
        if (showTafsirSheet) {
            TafsirBottomSheet(
                surah = surahId,
                ayah = currentAyah.ayah,
                surahName = surah?.nameAr ?: "سورة $surahId",
                tafsirSources = tafsirSources,
                downloadedPacks = downloadedPacks,
                preferences = preferences,
                quranViewModel = quranViewModel,
                onDismiss = { showTafsirSheet = false },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahPageContent(
    ayah: AyahInfo,
    surahName: String,
    defaultTafsirId: String,
    fontScale: QuranFontScale,
    quranViewModel: QuranViewModel,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onOpenWordDetail: (wordId: String) -> Unit,
    onOpenOtherTafsirs: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    var words by remember(ayah.surah, ayah.ayah) { mutableStateOf<List<AyahWordInfo>>(emptyList()) }
    var defaultTafsir by remember(ayah.surah, ayah.ayah, defaultTafsirId) {
        mutableStateOf<TafsirLoadState>(TafsirLoadState.Loading)
    }

    LaunchedEffect(ayah.surah, ayah.ayah, defaultTafsirId) {
        words = quranViewModel.loadWordsForAyah(ayah.surah, ayah.ayah)
        val loaded = quranViewModel.loadSingleTafsir(defaultTafsirId, ayah.surah, ayah.ayah)
        // If user's chosen default requires download and isn't downloaded yet, fall back to bundled Muyassar
        defaultTafsir = if (loaded is TafsirLoadState.NeedsDownload) {
            quranViewModel.loadSingleTafsir(QuranRepository.DEFAULT_TAFSIR_ID, ayah.surah, ayah.ayah)
        } else {
            loaded
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Pure clean Mushaf card (NO ornamentation behind Quran text!)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border.copy(alpha = 0.85f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accent.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = "$surahName · آية ${ayah.ayah}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("toggle_ayah_bookmark_${ayah.surah}_${ayah.ayah}"),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isBookmarked) "إزالة من المحفوظات" else "حفظ الآية",
                            tint = palette.accent,
                        )
                    }
                }

                // Tappable word-by-word Quran text (every word opens WordDetailScreen!)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    words.forEach { word ->
                        val hasMeaning = word.hasSourceMeaning
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (hasMeaning) palette.accent.copy(alpha = 0.10f)
                                    else palette.surface.copy(alpha = 0f),
                                )
                                .clickable { onOpenWordDetail(word.id) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("ayah_word_${word.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = word.wordText,
                                fontFamily = UthmanicQuranFontFamily,
                                fontSize = (28f * fontScale.multiplier).sp,
                                lineHeight = (50f * fontScale.multiplier).sp,
                                color = if (hasMeaning) palette.accent else palette.textPrimary,
                                textDecoration = if (hasMeaning) TextDecoration.Underline else TextDecoration.None,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    // Ayah end marker
                    Text(
                        text = "﴿${ayah.ayah}﴾",
                        fontFamily = UthmanicQuranFontFamily,
                        fontSize = (24f * fontScale.multiplier).sp,
                        lineHeight = (50f * fontScale.multiplier).sp,
                        color = palette.accent,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "اضغط على أي كلمة لعرض معناها وسياقها (الكلمات المميزة لها معنى في السراج)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Default concise Tafsir card (Al-Muyassar by default)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (val state = defaultTafsir) {
                    TafsirLoadState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = palette.accent,
                            )
                            Text("جارٍ تحميل التفسير…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    is TafsirLoadState.Available -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = state.sourceName,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold,
                            )
                            TextButton(onClick = onOpenOtherTafsirs) {
                                Text("تغيير / المزيد")
                            }
                        }
                        Text(
                            text = state.text,
                            style = tafsirBodyTextStyle(fontScale),
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "المصدر: ${state.sourceName} — ${state.authorName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                    }

                    is TafsirLoadState.Unavailable -> {
                        Text(
                            text = state.sourceName,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.accent,
                        )
                        Text(
                            text = QuranRepository.UNAVAILABLE_LABEL,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }

                    is TafsirLoadState.NeedsDownload -> {
                        Text(
                            text = "${state.source.nameAr} غير منزّل بعد",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TafsirBottomSheet(
    surah: Int,
    ayah: Int,
    surahName: String,
    tafsirSources: List<TafsirSourceInfo>,
    downloadedPacks: List<DownloadedTafsirPackEntity>,
    preferences: UserPreferences,
    quranViewModel: QuranViewModel,
    onDismiss: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Build ordered, visible tabs honoring user preferences
    val visibleTabIds = remember(preferences.tafsirTabOrderCsv, preferences.hiddenTafsirTabsCsv, tafsirSources) {
        val knownIds = tafsirSources.map { it.id }.toSet() + QuranRepository.TADABBUR_TAB_ID
        val ordered = preferences.tafsirTabOrder.filter { it in knownIds && it !in preferences.hiddenTafsirTabs }
        val missing = knownIds.filter { it !in ordered && it !in preferences.hiddenTafsirTabs }
        val result = ordered + missing
        if (result.isEmpty()) listOf(QuranRepository.DEFAULT_TAFSIR_ID, QuranRepository.TADABBUR_TAB_ID) else result
    }

    var selectedTabId by remember(visibleTabIds) {
        mutableStateOf(
            if (preferences.defaultTafsirId in visibleTabIds) preferences.defaultTafsirId
            else visibleTabIds.first(),
        )
    }

    // Lazy-load ONLY the currently selected tab!
    var tafsirState by remember(selectedTabId, surah, ayah, downloadedPacks) {
        mutableStateOf<TafsirLoadState>(TafsirLoadState.Loading)
    }
    LaunchedEffect(selectedTabId, surah, ayah, downloadedPacks.firstOrNull { it.sourceId == selectedTabId }?.status) {
        if (selectedTabId != QuranRepository.TADABBUR_TAB_ID) {
            tafsirState = TafsirLoadState.Loading
            tafsirState = quranViewModel.loadSingleTafsir(selectedTabId, surah, ayah)
        }
    }

    val reflectionEntity by remember(surah, ayah) {
        quranViewModel.observeAyahReflection(surah, ayah)
    }.collectAsStateWithLifecycle(initialValue = null)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 640.dp)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "تفاسير أخرى وتدبر",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "سورة $surahName — الآية $ayah",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            // Horizontal scrollable tabs respecting user order & visibility
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                visibleTabIds.forEach { tabId ->
                    val label = if (tabId == QuranRepository.TADABBUR_TAB_ID) {
                        "التدبر"
                    } else {
                        tafsirSources.firstOrNull { it.id == tabId }?.nameAr ?: tabId
                    }
                    FilterChip(
                        selected = selectedTabId == tabId,
                        onClick = { selectedTabId = tabId },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent,
                            selectedLabelColor = palette.onAccent,
                        ),
                    )
                }
            }

            HorizontalDivider(color = palette.border.copy(alpha = 0.6f))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (selectedTabId == QuranRepository.TADABBUR_TAB_ID) {
                    // Personal reflection editor (التدبر tab)
                    var draft by remember(reflectionEntity?.text, surah, ayah) {
                        mutableStateOf(reflectionEntity?.text.orEmpty())
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.EditNote, contentDescription = null, tint = palette.accent)
                        Text(
                            text = "تأملك وتدبّرك الشخصي للآية",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.accent,
                        )
                    }
                    Text(
                        text = "التدبّر الشخصي منفصل عن التفسير المنقول ويُحفظ محلياً في جهازك.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp),
                        placeholder = { Text("اكتب ما استوقفك من معانٍ أو هدايات في هذه الآية…") },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedContainerColor = palette.surface,
                            unfocusedContainerColor = palette.surface,
                        ),
                    )
                    Button(
                        onClick = { quranViewModel.saveAyahReflection(surah, ayah, draft) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ التدبر")
                    }
                } else {
                    val packStatus = downloadedPacks.firstOrNull { it.sourceId == selectedTabId }
                    when (val state = tafsirState) {
                        TafsirLoadState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = palette.accent)
                            }
                        }

                        is TafsirLoadState.Available -> {
                            val srcObj = tafsirSources.firstOrNull { it.id == state.sourceId }
                            Text(
                                text = state.text,
                                style = tafsirBodyTextStyle(preferences.quranFontScale),
                                color = palette.textPrimary,
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "المصدر: ${state.sourceName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent,
                                        )
                                        Text(
                                            text = state.authorName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                        )
                                    }
                                    if (srcObj != null && !srcObj.isBundled) {
                                        IconButton(onClick = { quranViewModel.deleteDownloadedTafsir(srcObj) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "حذف هذا التفسير من الجهاز",
                                                tint = palette.textSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        is TafsirLoadState.Unavailable -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = QuranRepository.UNAVAILABLE_LABEL,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = "لا يتوفر نص لهذه الآية في ${state.sourceName}.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }

                        is TafsirLoadState.NeedsDownload -> {
                            val src = state.source
                            val isDownloading = packStatus?.status == "downloading"
                            val progressPct = packStatus?.progressPercent ?: 0
                            val downloadedSurahs = packStatus?.downloadedSurahs ?: 0

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.8f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDownload,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Text(
                                        text = src.nameAr,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = "${src.authorAr} · الحجم التقريبي ${src.approxSizeMb} ميجابايت",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        textAlign = TextAlign.Center,
                                    )
                                    if (isDownloading) {
                                        LinearProgressIndicator(
                                            progress = { progressPct / 100f },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(6.dp)),
                                            color = palette.accent,
                                            trackColor = palette.border,
                                        )
                                        Text(
                                            text = "جارٍ التنزيل: $downloadedSurahs من ١١٤ سورة ($progressPct%)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent,
                                        )
                                        OutlinedButton(
                                            onClick = { quranViewModel.cancelTafsirDownload(src.id) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text("إيقاف مؤقت")
                                        }
                                    } else {
                                        Button(
                                            onClick = { quranViewModel.downloadTafsir(src) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.accent,
                                                contentColor = palette.onAccent,
                                            ),
                                        ) {
                                            Text(
                                                if (packStatus?.status == "paused" || packStatus?.status == "failed")
                                                    "استئناف التنزيل (${downloadedSurahs}/114)"
                                                else
                                                    "تنزيل للعمل بدون إنترنت",
                                            )
                                        }
                                        Text(
                                            text = "يُنزَّل مرة واحدة ويعمل أوفلاين بالكامل، مع إمكانية الحذف في أي وقت.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
