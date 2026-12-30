package com.example.feature.quran

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.common.ArabicNormalizer
import com.example.core.designsystem.components.SullamGradientCard
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.QuranFontScale
import com.example.core.designsystem.theme.UthmanicQuranFontFamily
import com.example.core.designsystem.theme.tafsirBodyTextStyle
import com.example.core.quran.WordLesson
import com.example.core.quran.WordLessonState
import com.example.core.quran.WordLessonUnit

/**
 * Main **الدروس** tab screen:
 * - Features Duolingo-style Word Lessons (each Surah = Unit, 5–7 gharib words = Lesson)
 *   rendered on a clean vertical path with locked / available / completed states.
 * - Also provides quick access cards to the existing Juz Amma Courses/Paths,
 *   Home Dashboard, Review & Mistakes, and Progress so NO existing feature is lost.
 */
@Composable
fun WordLessonsScreen(
    units: List<WordLessonUnit>,
    isLoading: Boolean,
    showOrnamentation: Boolean,
    dueReviewsCount: Int,
    onOpenWordLesson: (lessonId: String) -> Unit,
    onOpenClassicPaths: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenHome: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    var query by remember { mutableStateOf("") }
    var expandedSurahId by remember { mutableStateOf<Int?>(1) }

    val filteredUnits = remember(units, query) {
        val norm = ArabicNormalizer.normalize(query)
        if (norm.isBlank()) units
        else units.filter {
            ArabicNormalizer.normalize(it.surah.nameAr).contains(norm) ||
                it.surah.id.toString() == query.trim()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = "الدروس",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary,
            )
            Text(
                text = "مسار كلمات غريب القرآن (السراج) · كل سورة وحدة من ٥–٧ كلمات لكل درس",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
        }

        if (showOrnamentation) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f).height(1.dp).background(palette.border.copy(alpha = 0.8f)))
                Text(" ✦ ", color = palette.accent.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                Box(modifier = Modifier.weight(1f).height(1.dp).background(palette.border.copy(alpha = 0.8f)))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Quick links to existing Juz Amma courses, Review, Progress, and Home dashboard
            item(key = "quick_hub_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickAccessMiniCard(
                            title = "مسارات جزء عمّ",
                            subtitle = "الدروس التفاعلية",
                            icon = Icons.Rounded.Route,
                            onClick = onOpenClassicPaths,
                            modifier = Modifier.weight(1f).testTag("open_classic_paths_btn"),
                        )
                        QuickAccessMiniCard(
                            title = "المراجعة",
                            subtitle = if (dueReviewsCount > 0) "$dueReviewsCount مستحقة" else "لا مستحقات",
                            icon = Icons.Rounded.Psychology,
                            onClick = onOpenReview,
                            modifier = Modifier.weight(1f).testTag("open_review_from_lessons_btn"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickAccessMiniCard(
                            title = "الرئيسية",
                            subtitle = "لوحة اليوم",
                            icon = Icons.Rounded.MenuBook,
                            onClick = onOpenHome,
                            modifier = Modifier.weight(1f),
                        )
                        QuickAccessMiniCard(
                            title = "التقدّم",
                            subtitle = "الإنجازات والاستمرار",
                            icon = Icons.Rounded.TrendingUp,
                            onClick = onOpenProgress,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item(key = "search_surah_unit") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("ابحث عن سورة لبدء دروس كلماتها…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.surface,
                        unfocusedContainerColor = palette.surface,
                    ),
                )
            }

            if (isLoading && units.isEmpty()) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = palette.accent)
                    }
                }
            } else {
                items(filteredUnits, key = { it.surah.id }) { unit ->
                    val expanded = expandedSurahId == unit.surah.id || query.isNotBlank()
                    val pct = if (unit.lessons.isEmpty()) 0f
                    else unit.completedCount.toFloat() / unit.lessons.size.toFloat()

                    SullamGradientCard(
                        brush = androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(
                                palette.surface,
                                palette.accent.copy(alpha = 0.06f),
                            ),
                        ),
                        onClick = {
                            expandedSurahId = if (expandedSurahId == unit.surah.id) null else unit.surah.id
                        },
                        showDecorations = showOrnamentation,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("word_unit_${unit.surah.id}"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    modifier = Modifier.size(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.accent.copy(alpha = 0.14f),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = unit.surah.id.toString(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "سورة ${unit.surah.nameAr}",
                                        fontFamily = UthmanicQuranFontFamily,
                                        fontSize = 20.sp,
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = "${unit.lessons.size} دروس · ${unit.totalWordsCount} كلمة غريبة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                Text(
                                    text = "${unit.completedCount}/${unit.lessons.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accent,
                                )
                            }

                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = palette.accent,
                                trackColor = palette.border.copy(alpha = 0.5f),
                            )

                            // Vertical Duolingo-style Lesson Path
                            if (expanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    unit.lessons.forEachIndexed { idx, lesson ->
                                        WordLessonPathNode(
                                            lesson = lesson,
                                            isLast = idx == unit.lessons.lastIndex,
                                            onClick = {
                                                if (lesson.state != WordLessonState.LOCKED) {
                                                    onOpenWordLesson(lesson.id)
                                                }
                                            },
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

@Composable
private fun QuickAccessMiniCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppThemePalette.current
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun WordLessonPathNode(
    lesson: WordLesson,
    isLast: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val isLocked = lesson.state == WordLessonState.LOCKED
    val isCompleted = lesson.state == WordLessonState.COMPLETED

    val nodeBg = when (lesson.state) {
        WordLessonState.COMPLETED -> palette.accent
        WordLessonState.AVAILABLE -> palette.accent.copy(alpha = 0.16f)
        WordLessonState.LOCKED -> palette.border.copy(alpha = 0.35f)
    }
    val nodeIcon = when (lesson.state) {
        WordLessonState.COMPLETED -> Icons.Rounded.CheckCircle
        WordLessonState.AVAILABLE -> Icons.Rounded.PlayArrow
        WordLessonState.LOCKED -> Icons.Rounded.Lock
    }
    val nodeTint = when (lesson.state) {
        WordLessonState.COMPLETED -> palette.onAccent
        WordLessonState.AVAILABLE -> palette.accent
        WordLessonState.LOCKED -> palette.textSecondary
    }
    val stateLabel = when (lesson.state) {
        WordLessonState.COMPLETED -> "مكتمل"
        WordLessonState.AVAILABLE -> "متاح"
        WordLessonState.LOCKED -> "مقفل"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !isLocked, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("word_lesson_node_${lesson.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = nodeBg,
                border = BorderStroke(
                    width = if (lesson.state == WordLessonState.AVAILABLE) 2.dp else 1.dp,
                    color = if (isLocked) palette.border else palette.accent,
                ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(nodeIcon, contentDescription = stateLabel, tint = nodeTint, modifier = Modifier.size(22.dp))
                }
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(14.dp)
                        .background(if (isCompleted) palette.accent else palette.border.copy(alpha = 0.6f)),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = lesson.titleAr,
                style = MaterialTheme.typography.titleSmall,
                color = if (isLocked) palette.textSecondary else palette.textPrimary,
            )
            Text(
                text = lesson.words.take(3).joinToString(" · ") { it.wordText },
                fontFamily = UthmanicQuranFontFamily,
                fontSize = 15.sp,
                color = palette.textSecondary,
                maxLines = 1,
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isCompleted) palette.accent.copy(alpha = 0.14f) else palette.background,
            border = BorderStroke(1.dp, if (isLocked) palette.border else palette.accent.copy(alpha = 0.4f)),
        ) {
            Text(
                text = stateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (isLocked) palette.textSecondary else palette.accent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Decoupled Word Lesson Player screen:
 * Renders ONE word card at a time with «التالي» and progress bar.
 * Has zero quiz/question logic — decoupled so quiz steps can be plugged in later
 * using each word's stable ID (`surah:ayah:position`).
 */
@Composable
fun WordLessonPlayerScreen(
    lessonId: String,
    fontScale: QuranFontScale,
    quranViewModel: QuranViewModel,
    onExit: () -> Unit,
    onOpenWordDetail: (String) -> Unit,
) {
    BackHandler(onBack = onExit)

    val palette = LocalAppThemePalette.current
    var lesson by remember(lessonId) { mutableStateOf<WordLesson?>(null) }
    var index by remember(lessonId) { mutableIntStateOf(0) }
    var finished by remember(lessonId) { mutableStateOf(false) }

    LaunchedEffect(lessonId) {
        lesson = quranViewModel.findWordLessonById(lessonId)
    }

    val currentLesson = lesson
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header + Progress
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier.testTag("word_lesson_exit_btn"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "إغلاق الدرس", tint = palette.textPrimary)
            }
            if (currentLesson != null) {
                LinearProgressIndicator(
                    progress = {
                        if (finished) 1f else (index + 1).toFloat() / currentLesson.words.size.coerceAtLeast(1)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = palette.accent,
                    trackColor = palette.border.copy(alpha = 0.5f),
                )
                Text(
                    text = "${if (finished) currentLesson.words.size else index + 1}/${currentLesson.words.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent,
                )
            }
        }

        if (currentLesson == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent)
            }
            return@Column
        }

        if (finished) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(64.dp),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "أتممت ${currentLesson.titleAr}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "سورة ${currentLesson.surahName} · تمت قراءة ${currentLesson.words.size} كلمات غريبة من المصدر الموثّق.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onExit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("word_lesson_done_btn"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                ) {
                    Text("العودة إلى مسار الدروس")
                }
            }
        } else {
            val word = currentLesson.words[index]
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "سورة ${currentLesson.surahName} · الآية ${word.ayah}",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent,
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = word.wordText,
                            fontFamily = UthmanicQuranFontFamily,
                            fontSize = (42f * fontScale.multiplier).sp,
                            lineHeight = (68f * fontScale.multiplier).sp,
                            color = palette.accent,
                            textAlign = TextAlign.Center,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.5f)
                                .height(1.dp)
                                .background(palette.border.copy(alpha = 0.7f)),
                        )
                        Text(
                            text = word.meaning.orEmpty(),
                            style = tafsirBodyTextStyle(fontScale),
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "المصدر: ${word.meaningSource ?: "السراج في بيان غريب القرآن"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { quranViewModel.saveWordToFlashcard(word, currentLesson.surahName) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("احفظها")
                    }
                    OutlinedButton(
                        onClick = { onOpenWordDetail(word.id) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("في سياق الآية")
                    }
                }
            }

            // Bottom Action Bar
            Surface(
                color = palette.surface,
                border = BorderStroke(0.5.dp, palette.border.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (index > 0) {
                        OutlinedButton(
                            onClick = { index -= 1 },
                            modifier = Modifier.heightIn(min = 52.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "السابقة")
                        }
                    }
                    Button(
                        onClick = {
                            if (index < currentLesson.words.lastIndex) {
                                index += 1
                                quranViewModel.markWordLessonProgress(
                                    lesson = currentLesson,
                                    viewedCount = index + 1,
                                    completed = false,
                                    triggerPostSessionCard = false,
                                )
                            } else {
                                finished = true
                                quranViewModel.markWordLessonProgress(
                                    lesson = currentLesson,
                                    viewedCount = currentLesson.words.size,
                                    completed = true,
                                    triggerPostSessionCard = true,
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("word_lesson_next_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                    ) {
                        Text(
                            text = if (index < currentLesson.words.lastIndex) "التالي" else "إنهاء الدرس",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                }
            }
        }
    }
}
