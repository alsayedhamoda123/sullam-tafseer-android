package com.example.feature.review

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.database.QuestionAttemptEntity
import com.example.core.database.ReviewStateEntity
import com.example.core.designsystem.components.SullamBadge
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.components.SullamEmptyState
import com.example.core.designsystem.components.SullamGradientCard
import com.example.core.designsystem.components.SullamHeroGradientBanner
import com.example.core.designsystem.components.SullamPrimaryButton
import com.example.core.designsystem.components.SullamProgressBar
import com.example.core.designsystem.components.SullamSecondaryButton
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.LocalQuranFontScale
import com.example.core.designsystem.theme.SullamSpacing
import com.example.core.designsystem.theme.UthmanicQuranFontFamily
import com.example.core.designsystem.theme.onColorFor
import com.example.core.designsystem.theme.tafsirBodyTextStyle
import com.example.core.learning.ProgressMetrics
import com.example.core.review.FsrsReviewScheduler

@Composable
fun ReviewScreen(
    dueReviews: List<ReviewStateEntity>,
    allReviews: List<ReviewStateEntity>,
    mistakes: List<QuestionAttemptEntity>,
    flashcardsCount: Int,
    metrics: ProgressMetrics,
    onRateItem: (ReviewStateEntity, FsrsReviewScheduler.Rating) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenFlashcards: () -> Unit,
    onExploreCourses: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val fontScale = LocalQuranFontScale.current
    var selectedSection by remember { mutableIntStateOf(0) } // 0=المراجعة, 1=أخطائي, 2=متقن
    var sessionActive by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(false) }

    val masteredReviews = remember(allReviews) {
        allReviews.filter { it.reps >= 2 && it.intervalDays >= 3 }
    }
    val reviewedCount = remember(allReviews) { allReviews.count { it.reps > 0 } }
    val weeklyGoal = 5
    val weeklyProgress = (reviewedCount.coerceAtMost(weeklyGoal)).toFloat() / weeklyGoal.toFloat()

    if (sessionActive && dueReviews.isNotEmpty()) {
        val item = dueReviews.first()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = SullamSpacing.maxReadingWidth),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SullamBadge(
                    text = "المتبقي: ${dueReviews.size}",
                    containerColor = palette.accent.copy(alpha = 0.14f),
                    contentColor = palette.accent,
                )
                SullamSecondaryButton(
                    text = stringResource(R.string.action_close),
                    onClick = { sessionActive = false; revealed = false },
                )
            }

            SullamCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = SullamSpacing.maxReadingWidth),
                backgroundColor = palette.surface,
                borderColor = palette.accent.copy(alpha = 0.4f),
                contentPadding = PaddingValues(26.dp),
            ) {
                Text(
                    text = item.title,
                    fontFamily = UthmanicQuranFontFamily,
                    fontSize = (36f * fontScale.multiplier).sp,
                    lineHeight = (58f * fontScale.multiplier).sp,
                    color = palette.accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = item.examplePrompt,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(18.dp))
                if (!revealed) {
                    SullamPrimaryButton(
                        text = stringResource(R.string.action_reveal),
                        onClick = { revealed = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    AnimatedVisibility(visible = revealed, enter = fadeIn() + expandVertically()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = item.exampleAnswer,
                                style = tafsirBodyTextStyle(fontScale).copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            if (item.summary != item.exampleAnswer && item.summary.isNotBlank()) {
                                Text(
                                    text = item.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }

            if (revealed) {
                Text(
                    text = "كيف كان تذكّرك لهذه المفردة؟",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = SullamSpacing.maxReadingWidth),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val ratings = listOf(
                        Triple(FsrsReviewScheduler.Rating.AGAIN, stringResource(R.string.review_rate_again), palette.error),
                        Triple(FsrsReviewScheduler.Rating.HARD, stringResource(R.string.review_rate_hard), palette.warning),
                        Triple(FsrsReviewScheduler.Rating.GOOD, stringResource(R.string.review_rate_good), palette.success),
                        Triple(FsrsReviewScheduler.Rating.EASY, stringResource(R.string.review_rate_easy), palette.info),
                    )
                    ratings.forEach { (rating, label, color) ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onRateItem(item, rating)
                                    revealed = false
                                    if (dueReviews.size <= 1) sessionActive = false
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = color,
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = onColorFor(color),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = SullamSpacing.maxReadingWidth),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Serene gradient header banner
            item {
                SullamHeroGradientBanner(
                    imageRes = R.drawable.img_hero_tafsir,
                    height = 176.dp,
                    accentOverlay = palette.info,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = palette.info,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Replay, contentDescription = null, tint = palette.onInfo, modifier = Modifier.size(20.dp))
                            }
                        }
                        Text(
                            text = stringResource(R.string.review_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "المراجعة هي طريق الإتقان .. عد دائماً لما تحتاجه",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }

            // Quote strip with subtle horizontal gradient
            item {
                SullamGradientCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    brush = Brush.horizontalGradient(
                        listOf(
                            palette.surface,
                            palette.accent.copy(alpha = if (palette.isDark) 0.16f else 0.08f),
                        ),
                    ),
                    borderColor = palette.accent.copy(alpha = 0.25f),
                    showDecorations = false,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = palette.accent.copy(alpha = 0.14f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(19.dp))
                            }
                        }
                        Column {
                            Text(
                                text = "كل مراجعة تقربك من إتقان كتاب الله",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "لا تتوقف .. فالعلم يُثبَّت بالمراجعة الهادئة المستمرة",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }

            // مراجعة اليوم Gradient Hero Card
            item {
                SullamGradientCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                            palette.info.copy(alpha = if (palette.isDark) 0.18f else 0.10f),
                            palette.surface,
                        ),
                    ),
                    borderColor = palette.accent.copy(alpha = 0.45f),
                    decorationColor = palette.accent.copy(alpha = 0.15f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مراجعة اليوم",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "جلسة سريعة لتثبيت مفردات جزء عمّ",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                        SullamBadge(
                            text = "${dueReviews.size} مستحقة",
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MiniReviewStat(value = "${dueReviews.size}", label = "كلمات للمراجعة", modifier = Modifier.weight(1f))
                        MiniReviewStat(value = "$flashcardsCount", label = "بطاقاتي", modifier = Modifier.weight(1f))
                        MiniReviewStat(value = "${mistakes.size}", label = "أخطائي", modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    SullamPrimaryButton(
                        text = if (dueReviews.isNotEmpty()) "ابدأ المراجعة الآن" else "استكشف دروس جزء عمّ",
                        icon = if (dueReviews.isNotEmpty()) Icons.Rounded.PlayArrow else Icons.Rounded.MenuBook,
                        onClick = {
                            if (dueReviews.isNotEmpty()) {
                                sessionActive = true
                                revealed = false
                            } else {
                                onExploreCourses()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // أقسام المراجعة (Horizontal cards with REAL counts)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = "أقسام المراجعة",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "اختر ما تريد مراجعته بشكل خاص",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            ReviewSectionCard(
                                title = "تحتاج مراجعة",
                                count = "${dueReviews.size} عنصر",
                                icon = Icons.Rounded.MenuBook,
                                tint = palette.accent,
                                selected = selectedSection == 0,
                                onClick = { selectedSection = 0 },
                            )
                        }
                        item {
                            ReviewSectionCard(
                                title = "أخطائي",
                                count = "${mistakes.size} خطأ",
                                icon = Icons.Rounded.ErrorOutline,
                                tint = palette.error,
                                selected = selectedSection == 1,
                                onClick = { selectedSection = 1 },
                            )
                        }
                        item {
                            ReviewSectionCard(
                                title = "البطاقات",
                                count = "$flashcardsCount بطاقة",
                                icon = Icons.Rounded.Style,
                                tint = palette.info,
                                selected = false,
                                onClick = onOpenFlashcards,
                            )
                        }
                        item {
                            ReviewSectionCard(
                                title = "متقن",
                                count = "${masteredReviews.size} عنصر",
                                icon = Icons.Rounded.Verified,
                                tint = palette.success,
                                selected = selectedSection == 2,
                                onClick = { selectedSection = 2 },
                            )
                        }
                    }
                }
            }

            // Weekly Challenge (real progress) with gradient backdrop
            item {
                SullamGradientCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.success.copy(alpha = if (palette.isDark) 0.24f else 0.14f),
                            palette.accent.copy(alpha = if (palette.isDark) 0.12f else 0.06f),
                            palette.surface,
                        ),
                    ),
                    borderColor = palette.success.copy(alpha = 0.36f),
                    decorationColor = palette.success.copy(alpha = 0.14f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                            color = palette.success.copy(alpha = 0.18f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.TrackChanges, contentDescription = null, tint = palette.success)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تحدي المراجعة الأسبوعي",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${reviewedCount.coerceAtMost(weeklyGoal)} من $weeklyGoal عناصر تمت مراجعتها",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SullamProgressBar(
                        progress = weeklyProgress,
                        height = 8.dp,
                        fillColor = palette.success,
                        endFillColor = palette.accent,
                    )
                }
            }

            // Real Review Stats row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReviewStatChip(
                        value = "${allReviews.size}",
                        label = "مُتابَعة",
                        icon = Icons.Rounded.CheckCircle,
                        tint = palette.success,
                        modifier = Modifier.weight(1f),
                    )
                    ReviewStatChip(
                        value = "${metrics.accuracyPercent}%",
                        label = "الدقة",
                        icon = Icons.Rounded.TrackChanges,
                        tint = palette.info,
                        modifier = Modifier.weight(1f),
                    )
                    ReviewStatChip(
                        value = "${metrics.streakDays}",
                        label = "أيام متتالية",
                        icon = Icons.Rounded.LocalFireDepartment,
                        tint = palette.warning,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Selected Section Content
            when (selectedSection) {
                0 -> {
                    if (dueReviews.isEmpty()) {
                        item {
                            SullamEmptyState(
                                icon = Icons.Rounded.CheckCircle,
                                title = stringResource(R.string.review_empty_title),
                                body = "ابدأ دروس جزء عمّ أو احفظ بطاقات جديدة لتظهر هنا في جدول المراجعة الذكية.",
                                actionText = "استكشاف المسارات",
                                onAction = onExploreCourses,
                            )
                        }
                    } else {
                        items(dueReviews, key = { it.knowledgeItemId }) { item ->
                            SullamCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = item.title,
                                        fontFamily = UthmanicQuranFontFamily,
                                        fontSize = 22.sp,
                                        color = palette.textPrimary,
                                    )
                                    SullamBadge(
                                        text = stringResource(R.string.review_due_label),
                                        containerColor = palette.warning.copy(alpha = 0.16f),
                                        contentColor = palette.warning,
                                    )
                                }
                                if (item.summary.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (item.relatedLessonId != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "فتح الدرس المرتبط",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable { onOpenLesson(item.relatedLessonId) },
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (mistakes.isEmpty()) {
                        item {
                            SullamEmptyState(
                                icon = Icons.Rounded.CheckCircle,
                                title = "سجل الأخطاء خالٍ حالياً",
                                body = "عند حدوث أي خطأ أثناء التدريب في دروس جزء عمّ سيظهر هنا مع رابط للدرس المرتبط.",
                            )
                        }
                    } else {
                        items(mistakes, key = { it.id }) { m ->
                            SullamCard(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                borderColor = palette.error.copy(alpha = 0.35f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = palette.error)
                                    Text(
                                        text = m.promptSnapshot,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (m.userResponse.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "إجابتك: ${m.userResponse}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                SullamSecondaryButton(
                                    text = "مراجعة الدرس",
                                    icon = Icons.Rounded.MenuBook,
                                    onClick = { onOpenLesson(m.lessonId) },
                                )
                            }
                        }
                    }
                }
                else -> {
                    if (masteredReviews.isEmpty()) {
                        item {
                            SullamEmptyState(
                                icon = Icons.Rounded.Verified,
                                title = "لا توجد مفردات متقنة بعد",
                                body = "مع تكرار المراجعة بنجاح ستنتقل المفردات تلقائياً إلى قائمة المتقَن.",
                            )
                        }
                    } else {
                        items(masteredReviews, key = { "m_${it.knowledgeItemId}" }) { item ->
                            SullamCard(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                borderColor = palette.success.copy(alpha = 0.35f),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = item.title,
                                        fontFamily = UthmanicQuranFontFamily,
                                        fontSize = 22.sp,
                                        color = palette.textPrimary,
                                    )
                                    SullamBadge(
                                        text = "متقن",
                                        containerColor = palette.success.copy(alpha = 0.16f),
                                        contentColor = palette.success,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.summary, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniReviewStat(value: String, label: String, modifier: Modifier = Modifier) {
    val palette = LocalAppThemePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = palette.accent, fontWeight = FontWeight.Bold)
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ReviewSectionCard(
    title: String,
    count: String,
    icon: ImageVector,
    tint: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    SullamGradientCard(
        modifier = Modifier.width(142.dp),
        brush = Brush.verticalGradient(
            colors = listOf(
                tint.copy(alpha = if (selected) (if (palette.isDark) 0.32f else 0.22f) else (if (palette.isDark) 0.18f else 0.10f)),
                palette.surface,
            ),
        ),
        onClick = onClick,
        borderColor = if (selected) tint else tint.copy(alpha = 0.30f),
        showDecorations = selected,
        decorationColor = tint.copy(alpha = 0.14f),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(13.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = if (selected) tint else tint.copy(alpha = 0.18f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (selected) onColorFor(tint) else tint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = count,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ReviewStatChip(
    value: String,
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppThemePalette.current
    SullamGradientCard(
        modifier = modifier,
        brush = Brush.verticalGradient(
            listOf(
                tint.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
                palette.surface,
            ),
        ),
        borderColor = tint.copy(alpha = 0.28f),
        showDecorations = false,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
        }
    }
}
