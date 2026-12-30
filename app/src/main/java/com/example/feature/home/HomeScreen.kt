package com.example.feature.home

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.database.LessonProgressEntity
import com.example.core.designsystem.components.SullamBadge
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.components.SullamCircularProgressRing
import com.example.core.designsystem.components.SullamGradientCard
import com.example.core.designsystem.components.SullamPrimaryButton
import com.example.core.designsystem.components.SullamProgressBar
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.LocalQuranFontScale
import com.example.core.designsystem.theme.SullamSpacing
import com.example.core.designsystem.theme.quranWordTextStyle
import com.example.core.learning.ProgressMetrics
import com.example.core.learning.UserProgressRepository
import com.example.core.model.CourseSummary
import com.example.core.model.KnowledgeItemModel
import com.example.core.model.LessonSummary
import java.util.Calendar

@Composable
fun HomeScreen(
    courses: List<CourseSummary>,
    allLessons: List<LessonSummary>,
    knowledgeItems: List<KnowledgeItemModel>,
    progressList: List<LessonProgressEntity>,
    metrics: ProgressMetrics,
    dailyGoalXp: Int,
    dueReviewsCount: Int,
    lastLessonId: String?,
    onOpenLesson: (String) -> Unit,
    onOpenCourse: (String) -> Unit,
    onOpenReview: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenTafsirLibrary: () -> Unit,
    onOpenAppearance: () -> Unit,
    onSaveWordToFlashcard: (word: String, meaning: String, root: String, ref: String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val fontScale = LocalQuranFontScale.current
    val progressMap = remember(progressList) { progressList.associateBy { it.lessonId } }
    val resumeLesson = remember(allLessons, lastLessonId, progressMap) {
        allLessons.firstOrNull { it.id == lastLessonId && progressMap[it.id]?.isCompleted != true }
            ?: allLessons.firstOrNull { progressMap[it.id]?.isCompleted != true }
            ?: allLessons.firstOrNull()
    }
    val resumeCourse = courses.firstOrNull { it.id == resumeLesson?.courseId }
    val isMorning = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) < 16 }
    val wordOfDay = remember(knowledgeItems) {
        if (knowledgeItems.isEmpty()) null else {
            val dayIdx = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % knowledgeItems.size
            knowledgeItems[dayIdx]
        }
    }
    var wordSaved by remember(wordOfDay?.id) { mutableStateOf(false) }
    val nextLessons = remember(allLessons, progressMap) {
        allLessons.filter { progressMap[it.id]?.isCompleted != true }.take(6)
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Serene Hero Banner with layered gradient scrim
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(162.dp)
                        .clip(RoundedCornerShape(24.dp)),
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_hero_tafsir),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        palette.accent.copy(alpha = if (palette.isDark) 0.48f else 0.30f),
                                        palette.info.copy(alpha = if (palette.isDark) 0.28f else 0.14f),
                                        palette.background.copy(alpha = 0.48f),
                                    ),
                                ),
                            ),
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .fillMaxWidth()
                            .padding(12.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = palette.surface.copy(alpha = 0.92f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent.copy(alpha = 0.22f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        if (isMorning) R.string.home_greeting_morning else R.string.home_greeting_evening
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            SullamBadge(
                                text = stringResource(R.string.home_streak_days, metrics.streakDays),
                                containerColor = palette.warning.copy(alpha = 0.18f),
                                contentColor = palette.textPrimary,
                                icon = Icons.Rounded.LocalFireDepartment,
                            )
                        }
                    }
                }
            }

            // Daily Goal + XP Gradient Card with circular ring
            item {
                val goalRatio = (metrics.todayXp.toFloat() / dailyGoalXp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                SullamGradientCard(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.surface,
                            palette.accent.copy(alpha = if (palette.isDark) 0.16f else 0.08f),
                        ),
                    ),
                    borderColor = palette.accent.copy(alpha = 0.28f),
                    showDecorations = false,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SullamCircularProgressRing(
                            progress = goalRatio,
                            size = 60.dp,
                            strokeWidth = 6.dp,
                            trackColor = palette.surfaceHigh,
                            fillColor = palette.accent,
                            endFillColor = palette.info,
                        ) {
                            Text(
                                text = "${(goalRatio * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = stringResource(R.string.home_daily_goal),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = "${metrics.todayXp} / $dailyGoalXp XP",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accent,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            SullamProgressBar(
                                progress = goalRatio,
                                height = 8.dp,
                                fillColor = palette.accent,
                                endFillColor = palette.info,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "إجمالي النقاط: ${metrics.totalXp} XP",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                                Text(
                                    text = "مكتملة: ${metrics.completedLessons}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // Continue where you left off (Rich Gradient Card)
            if (resumeLesson != null) {
                item {
                    val lp = progressMap[resumeLesson.id]
                    val lessonRatio = if (lp != null && lp.totalPages > 0) {
                        lp.completedPages.toFloat() / lp.totalPages.toFloat()
                    } else 0f

                    SullamGradientCard(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = if (palette.isDark) 0.30f else 0.18f),
                                palette.info.copy(alpha = if (palette.isDark) 0.20f else 0.10f),
                                palette.surface,
                            ),
                        ),
                        borderColor = palette.accent.copy(alpha = 0.48f),
                        decorationColor = palette.accent.copy(alpha = 0.16f),
                        contentPadding = PaddingValues(18.dp),
                    ) {
                        SullamBadge(
                            text = stringResource(
                                if (lp == null) R.string.home_start_first else R.string.home_continue_title
                            ),
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = resumeLesson.title.resolve(),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        if (resumeCourse != null) {
                            Text(
                                text = resumeCourse.title.resolve(),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                        if (lessonRatio > 0f) {
                            Spacer(modifier = Modifier.height(10.dp))
                            SullamProgressBar(
                                progress = lessonRatio,
                                trackColor = palette.surface.copy(alpha = 0.7f),
                                fillColor = palette.accent,
                                endFillColor = palette.info,
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        SullamPrimaryButton(
                            text = stringResource(if (lp == null) R.string.action_start else R.string.action_continue),
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { onOpenLesson(resumeLesson.id) },
                            modifier = Modifier.fillMaxWidth().testTag("home_continue_button"),
                        )
                    }
                }
            }

            // Real Word of the Day Card pulled from Juz Amma DB (Warm Gradient)
            if (wordOfDay != null) {
                item {
                    SullamGradientCard(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                palette.warning.copy(alpha = if (palette.isDark) 0.20f else 0.12f),
                                palette.surface,
                                palette.accent.copy(alpha = if (palette.isDark) 0.14f else 0.06f),
                            ),
                        ),
                        borderColor = palette.warning.copy(alpha = 0.36f),
                        decorationColor = palette.warning.copy(alpha = 0.14f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SullamBadge(
                                    text = buildString {
                                        append("كلمة اليوم")
                                        if (wordOfDay.surahName.isNotBlank()) {
                                            append(" · سورة ")
                                            append(wordOfDay.surahName)
                                        }
                                    },
                                    containerColor = palette.warning.copy(alpha = 0.18f),
                                    contentColor = palette.textPrimary,
                                )
                                Text(
                                    text = wordOfDay.title,
                                    style = quranWordTextStyle(fontScale),
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = wordOfDay.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        onSaveWordToFlashcard(
                                            wordOfDay.title,
                                            wordOfDay.summary,
                                            "",
                                            wordOfDay.ayahRef.ifBlank { "سورة ${wordOfDay.surahName}" },
                                        )
                                        wordSaved = true
                                    },
                                shape = CircleShape,
                                color = if (wordSaved) palette.success.copy(alpha = 0.20f) else palette.accent.copy(alpha = 0.15f),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (wordSaved) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                                        contentDescription = "حفظ كلمة اليوم في البطاقات",
                                        tint = if (wordSaved) palette.success else palette.accent,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Daily FSRS Review Gradient Card
            item {
                SullamGradientCard(
                    brush = Brush.horizontalGradient(
                        listOf(
                            palette.surface,
                            palette.info.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
                        ),
                    ),
                    onClick = onOpenReview,
                    borderColor = palette.info.copy(alpha = 0.30f),
                    showDecorations = false,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.info.copy(alpha = 0.18f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Replay, contentDescription = null, tint = palette.info)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.home_review_due_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (dueReviewsCount > 0) {
                                    stringResource(R.string.home_review_due_count, dueReviewsCount)
                                } else {
                                    stringResource(R.string.home_review_all_done)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.home_review_start),
                            tint = palette.info,
                        )
                    }
                }
            }

            // Quick Links Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.home_quick_links),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickLinkTile(
                            label = stringResource(R.string.home_bookmarks),
                            icon = Icons.Rounded.Bookmark,
                            onClick = onOpenBookmarks,
                            modifier = Modifier.weight(1f),
                        )
                        QuickLinkTile(
                            label = stringResource(R.string.home_progress),
                            icon = Icons.Rounded.Insights,
                            onClick = onOpenProgress,
                            modifier = Modifier.weight(1f),
                        )
                        QuickLinkTile(
                            label = "البطاقات",
                            icon = Icons.Rounded.Style,
                            onClick = onOpenTafsirLibrary,
                            modifier = Modifier.weight(1f),
                        )
                        QuickLinkTile(
                            label = stringResource(R.string.home_themes),
                            icon = Icons.Rounded.Palette,
                            onClick = onOpenAppearance,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Courses Section
            item {
                Text(
                    text = stringResource(R.string.home_courses_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }

            items(courses, key = { it.id }) { course ->
                val courseLessons = allLessons.filter { it.courseId == course.id }
                val ratio = UserProgressRepository.computeRatio(courseLessons, progressMap)
                val percent = (ratio * 100).toInt()
                SullamGradientCard(
                    brush = Brush.linearGradient(
                        listOf(
                            palette.accent.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
                            palette.surface,
                        ),
                    ),
                    onClick = { onOpenCourse(course.id) },
                    borderColor = palette.accent.copy(alpha = 0.32f),
                    decorationColor = palette.accent.copy(alpha = 0.12f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.accent,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = palette.onAccent)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = course.title.resolve(),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = course.subtitle.resolve(),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        SullamBadge(
                            text = stringResource(R.string.percent_format, percent),
                            containerColor = palette.accent.copy(alpha = 0.15f),
                            contentColor = palette.accent,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SullamProgressBar(progress = ratio, fillColor = palette.accent, endFillColor = palette.info)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.course_units_count, course.unitCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                        Text(
                            text = stringResource(R.string.course_lessons_count, course.lessonCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                        Text(
                            text = stringResource(R.string.course_minutes, course.estimatedMinutes),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            }

            // Real next lessons strip from Juz Amma
            if (nextLessons.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "دروس مقترحة لك",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(nextLessons, key = { "next_${it.id}" }) { lesson ->
                                SullamGradientCard(
                                    modifier = Modifier.width(198.dp),
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            palette.accent.copy(alpha = if (palette.isDark) 0.16f else 0.08f),
                                            palette.surface,
                                        ),
                                    ),
                                    onClick = { onOpenLesson(lesson.id) },
                                    borderColor = palette.accent.copy(alpha = 0.24f),
                                    showDecorations = false,
                                    cornerRadius = 18.dp,
                                    contentPadding = PaddingValues(13.dp),
                                ) {
                                    SullamBadge(
                                        text = if (progressMap[lesson.id] != null) "جاري" else "درس جديد",
                                        containerColor = palette.accent.copy(alpha = 0.15f),
                                        contentColor = palette.accent,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = lesson.title.resolve(),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${lesson.pageCount} صفحات · ${stringResource(R.string.course_minutes, lesson.estimatedMinutes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickLinkTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppThemePalette.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent.copy(alpha = 0.22f)),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.accent.copy(alpha = if (palette.isDark) 0.18f else 0.10f),
                            palette.surface,
                        ),
                    ),
                )
                .padding(vertical = 13.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = CircleShape,
                color = palette.accent.copy(alpha = 0.15f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(19.dp))
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
