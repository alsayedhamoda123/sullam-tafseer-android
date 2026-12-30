package com.example.feature.progress

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.core.database.AchievementEntity
import com.example.core.database.LessonProgressEntity
import com.example.core.designsystem.components.IslamicStarMotif
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.components.SullamCircularProgressRing
import com.example.core.designsystem.components.SullamGradientCard
import com.example.core.designsystem.components.SullamHeroGradientBanner
import com.example.core.designsystem.components.SullamProgressBar
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.SullamSpacing
import com.example.core.designsystem.theme.UthmanicQuranFontFamily
import com.example.core.designsystem.theme.onColorFor
import com.example.core.learning.ProgressMetrics
import com.example.core.learning.UserProgressRepository
import com.example.core.model.CourseSummary
import com.example.core.model.LessonSummary
import com.example.core.model.TrackCatalog

@Composable
fun ProgressScreen(
    metrics: ProgressMetrics,
    courses: List<CourseSummary>,
    allLessons: List<LessonSummary>,
    progressList: List<LessonProgressEntity>,
    achievements: List<AchievementEntity>,
    onBack: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val progressMap = remember(progressList) { progressList.associateBy { it.lessonId } }

    val (levelTitle, levelGoalXp) = remember(metrics.totalXp) {
        when {
            metrics.totalXp >= 1000 -> "متدبّر" to 2500
            metrics.totalXp >= 300 -> "طالب علم" to 1000
            else -> "مبتدئ" to 300
        }
    }
    val levelProgress = (metrics.totalXp.toFloat() / levelGoalXp.toFloat()).coerceIn(0f, 1f)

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
            contentPadding = PaddingValues(bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top serene gradient banner header
            item {
                SullamHeroGradientBanner(
                    imageRes = R.drawable.img_hero_tafsir,
                    height = 178.dp,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = palette.textPrimary,
                            )
                        }
                        Text(
                            text = stringResource(R.string.progress_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Text(
                        text = "كل خطوة تخطوها تقرّبك من فهم كتاب الله",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    )
                }
            }

            // Elevated gradient Level card with circular ring + Quranic verse quote
            item {
                SullamGradientCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = if (palette.isDark) 0.24f else 0.13f),
                            palette.warning.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                            palette.surface,
                        ),
                    ),
                    borderColor = palette.accent.copy(alpha = 0.38f),
                    decorationColor = palette.warning.copy(alpha = 0.14f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SullamCircularProgressRing(
                            progress = levelProgress,
                            size = 68.dp,
                            strokeWidth = 7.dp,
                            trackColor = palette.surface.copy(alpha = 0.8f),
                            fillColor = palette.accent,
                            endFillColor = palette.warning,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = palette.warning,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "المستوى الحالي",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                            )
                            Text(
                                text = levelTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            SullamProgressBar(
                                progress = levelProgress,
                                height = 8.dp,
                                trackColor = palette.surface.copy(alpha = 0.75f),
                                fillColor = palette.accent,
                                endFillColor = palette.warning,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${metrics.totalXp} / $levelGoalXp نقطة",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            palette.accent.copy(alpha = 0.16f),
                                            palette.info.copy(alpha = 0.10f),
                                        ),
                                    ),
                                )
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "﴿ وَمَا تَوْفِيقِي\nإِلَّا بِاللَّهِ ﴾",
                                    fontFamily = UthmanicQuranFontFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 23.sp,
                                    color = palette.accent,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "هود · ٨٨",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // 4-tile compact stats row
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "إحصائياتك العامة",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CompactStatTile(
                            icon = Icons.Rounded.MenuBook,
                            value = "${metrics.completedLessons}",
                            label = "الدروس",
                            tint = palette.success,
                            modifier = Modifier.weight(1f),
                        )
                        CompactStatTile(
                            icon = Icons.Rounded.Star,
                            value = "${metrics.totalXp}",
                            label = "النقاط",
                            tint = palette.accent,
                            modifier = Modifier.weight(1f),
                        )
                        CompactStatTile(
                            icon = Icons.Rounded.TrackChanges,
                            value = "${metrics.accuracyPercent}%",
                            label = "الدقة",
                            tint = palette.info,
                            modifier = Modifier.weight(1f),
                        )
                        CompactStatTile(
                            icon = Icons.Rounded.LocalFireDepartment,
                            value = "${metrics.streakDays}",
                            label = "الاستمرار",
                            tint = palette.warning,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Horizontal tracks & courses progress carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "تقدمك في المسارات",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "تابع رحلتك في الكورسات التي اخترتها",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                        IslamicStarMotif(
                            color = palette.accent.copy(alpha = 0.6f),
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(courses, key = { it.id }) { course ->
                            val lessons = allLessons.filter { it.courseId == course.id }
                            val completedCount = lessons.count { progressMap[it.id]?.isCompleted == true }
                            val ratio = UserProgressRepository.computeRatio(lessons, progressMap)
                            val trackId = TrackCatalog.resolveTrackId(course)
                            val tint = when (trackId) {
                                "juz-amma" -> palette.accent
                                "tafsir-books" -> palette.info
                                else -> palette.success
                            }
                            val icon = when (trackId) {
                                "juz-amma" -> Icons.Rounded.MenuBook
                                "tafsir-books" -> Icons.Rounded.AutoStories
                                else -> Icons.Rounded.School
                            }
                            SullamGradientCard(
                                modifier = Modifier.width(206.dp),
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        tint.copy(alpha = if (palette.isDark) 0.24f else 0.14f),
                                        palette.surface,
                                    ),
                                ),
                                borderColor = tint.copy(alpha = 0.36f),
                                decorationColor = tint.copy(alpha = 0.14f),
                                contentPadding = PaddingValues(16.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    SullamCircularProgressRing(
                                        progress = ratio,
                                        size = 58.dp,
                                        strokeWidth = 6.dp,
                                        trackColor = palette.surfaceHigh.copy(alpha = 0.8f),
                                        fillColor = tint,
                                        endFillColor = palette.accent,
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(40.dp),
                                            shape = CircleShape,
                                            color = tint,
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = onColorFor(tint),
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = course.title.resolve(),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = course.subtitle.resolve().ifBlank { "مسار قرآني" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    SullamProgressBar(progress = ratio, height = 7.dp, fillColor = tint, endFillColor = palette.info)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${(ratio * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tint,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "$completedCount / ${lessons.size} درس",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Compact Weekly Activity Bar Chart with Gradient Bars
            item {
                SullamGradientCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.surface,
                            palette.info.copy(alpha = if (palette.isDark) 0.10f else 0.05f),
                        ),
                    ),
                    borderColor = palette.border,
                    showDecorations = false,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.progress_weekly_activity),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${metrics.todayXp} XP اليوم",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    val data = metrics.last7DaysXp
                    val maxXp = (data.maxOfOrNull { it.second } ?: 10).coerceAtLeast(10)
                    val accentColor = palette.accent
                    val infoColor = palette.info
                    val trackColor = palette.surfaceHigh
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                    ) {
                        if (data.isNotEmpty()) {
                            val slotW = size.width / data.size
                            val barW = slotW * 0.44f
                            data.forEachIndexed { idx, (_, xp) ->
                                val x = idx * slotW + (slotW - barW) / 2f
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barW, size.height),
                                    cornerRadius = CornerRadius(14f, 14f),
                                )
                                if (xp > 0) {
                                    val barH = (xp.toFloat() / maxXp.toFloat() * size.height).coerceAtLeast(16f)
                                    val topY = size.height - barH
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(infoColor, accentColor),
                                            startY = topY,
                                            endY = size.height,
                                        ),
                                        topLeft = Offset(x, topY),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(14f, 14f),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        data.forEach { (label, _) ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            // Achievements badge carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = stringResource(R.string.progress_achievements_header),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "مكافآت هادئة على رحلتك في التدبّر والفهم",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(achievements, key = { it.id }) { ach ->
                            val unlocked = ach.unlockedAt != null
                            val icon = when (ach.iconKey) {
                                "book" -> Icons.Rounded.MenuBook
                                "flame" -> Icons.Rounded.LocalFireDepartment
                                "edit" -> Icons.Rounded.EditNote
                                "school" -> Icons.Rounded.School
                                "check" -> Icons.Rounded.CheckCircle
                                else -> Icons.Rounded.Star
                            }
                            val badgeColor = if (unlocked) palette.accent else palette.textSecondary.copy(alpha = 0.45f)
                            SullamGradientCard(
                                modifier = Modifier.width(134.dp),
                                brush = if (unlocked) {
                                    Brush.linearGradient(
                                        listOf(
                                            palette.accent.copy(alpha = if (palette.isDark) 0.24f else 0.14f),
                                            palette.warning.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                                            palette.surface,
                                        ),
                                    )
                                } else {
                                    Brush.verticalGradient(listOf(palette.surfaceHigh.copy(alpha = 0.75f), palette.surface))
                                },
                                borderColor = if (unlocked) palette.accent.copy(alpha = 0.45f) else palette.border,
                                showDecorations = unlocked,
                                decorationColor = palette.accent.copy(alpha = 0.14f),
                                contentPadding = PaddingValues(13.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Surface(
                                        modifier = Modifier.size(48.dp),
                                        shape = CircleShape,
                                        color = Color.Transparent,
                                        border = BorderStroke(1.5.dp, badgeColor.copy(alpha = 0.5f)),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    if (unlocked) {
                                                        Brush.linearGradient(listOf(palette.accent, palette.info))
                                                    } else {
                                                        Brush.linearGradient(listOf(palette.surfaceHigh, palette.surfaceHigh))
                                                    },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = if (unlocked) icon else Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = if (unlocked) palette.onAccent else palette.textSecondary,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = ach.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (unlocked) palette.textPrimary else palette.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = ach.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom serene gradient streak banner with Quranic verse
            item {
                SullamGradientCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.success.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                            palette.info.copy(alpha = if (palette.isDark) 0.18f else 0.10f),
                            palette.surface,
                        ),
                    ),
                    borderColor = palette.success.copy(alpha = 0.44f),
                    decorationColor = palette.success.copy(alpha = 0.18f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.size(34.dp),
                                    shape = CircleShape,
                                    color = palette.warning.copy(alpha = 0.18f),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = palette.warning,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "سلسلة التعلّم: ${metrics.streakDays} يوم",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            Text(
                                text = "أنت في سلسلة متواصلة، واصل بثبات وهدوء",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "﴿ وَمَن يَتَّقِ اللَّهَ\nيَجْعَل لَّهُ مَخْرَجًا ﴾",
                                fontFamily = UthmanicQuranFontFamily,
                                fontSize = 15.sp,
                                lineHeight = 23.sp,
                                color = palette.success,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "الطلاق · ٢",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStatTile(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppThemePalette.current
    SullamGradientCard(
        modifier = modifier,
        brush = Brush.verticalGradient(
            colors = listOf(
                tint.copy(alpha = if (palette.isDark) 0.22f else 0.14f),
                palette.surface,
            ),
        ),
        borderColor = tint.copy(alpha = 0.32f),
        showDecorations = false,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Surface(
                modifier = Modifier.size(32.dp),
                shape = CircleShape,
                color = tint.copy(alpha = 0.18f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
