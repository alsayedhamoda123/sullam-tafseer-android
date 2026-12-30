package com.example.feature.path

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.data.DeveloperContact
import com.example.core.database.LessonProgressEntity
import com.example.core.designsystem.components.IslamicStarMotif
import com.example.core.designsystem.components.SullamBadge
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.components.SullamCircularProgressRing
import com.example.core.designsystem.components.SullamGradientCard
import com.example.core.designsystem.components.SullamHeroGradientBanner
import com.example.core.designsystem.components.SullamPrimaryButton
import com.example.core.designsystem.components.SullamProgressBar
import com.example.core.designsystem.components.SullamSecondaryButton
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.SullamSpacing
import com.example.core.designsystem.theme.onColorFor
import com.example.core.learning.UserProgressRepository
import com.example.core.model.CourseSummary
import com.example.core.model.LessonSummary
import com.example.core.model.UnitSummary

private data class UpcomingTrackCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val level: String,
    val sectionId: String,
)

private val upcomingTracks = listOf(
    UpcomingTrackCard("up_tabarak", "مفردات جزء تبارك", "الجزء التاسع والعشرون كاملاً", "مبتدئ", "juz"),
    UpcomingTrackCard("up_qad_samia", "مفردات جزء قد سمع", "الجزء الثامن والعشرون كاملاً", "متوسط", "juz"),
    UpcomingTrackCard("up_muyassar", "التفسير الميسّر", "تفسير مبسّط لقصار السور", "مبتدئ", "books"),
    UpcomingTrackCard("up_saadi", "مختارات تفسير السعدي", "فوائد تربوية وإيمانية عميقة", "متوسط", "books"),
    UpcomingTrackCard("up_ibn_kathir", "دروس من ابن كثير", "التفسير بالمأثور بأسلوب متدرج", "متقدم", "books"),
    UpcomingTrackCard("up_usul", "أصول التفسير", "قواعد وضوابط فهم النص القرآني", "متقدم", "advanced"),
    UpcomingTrackCard("up_balagha", "البلاغة القرآنية", "لطائف النظم والبيان والتصوير", "متقدم", "advanced"),
    UpcomingTrackCard("up_short_vocab", "أشهر ألفاظ القرآن", "الكلمات الأكثر تكراراً في المصحف", "مبتدئ", "beginners"),
)

@Composable
fun PathsAndCoursesScreen(
    courses: List<CourseSummary>,
    allLessons: List<LessonSummary>,
    progressList: List<LessonProgressEntity>,
    onOpenCourse: (String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val context = LocalContext.current
    val progressMap = remember(progressList) { progressList.associateBy { it.lessonId } }

    var searchQuery by remember { mutableStateOf("") }
    var selectedChip by remember { mutableIntStateOf(0) } // 0=الكل, 1=المبتدئين, 2=أجزاء القرآن, 3=كتب التفسير, 4=المتقدمة

    val featuredCourse = courses.firstOrNull()
    val filteredCourses = remember(courses, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) courses else courses.filter {
            it.title.resolve().contains(q, ignoreCase = true) ||
                it.description.resolve().contains(q, ignoreCase = true)
        }
    }

    val categories = listOf(
        Triple(0, "الكل", Icons.Rounded.MenuBook),
        Triple(1, "المبتدئين", Icons.Rounded.School),
        Triple(2, "الأجزاء", Icons.Rounded.AutoStories),
        Triple(3, "كتب التفسير", Icons.Rounded.AutoAwesome),
        Triple(4, "المتقدمة", Icons.Rounded.Star),
    )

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Serene gradient hero banner
            item {
                SullamHeroGradientBanner(
                    imageRes = R.drawable.img_hero_tafsir,
                    height = 178.dp,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = palette.accent,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = palette.onAccent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Text(
                            text = "المسارات",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "رحلات تعليمية متدرجة لفهم مفردات وتفسير القرآن الكريم",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث عن مسار معين...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.surface,
                        unfocusedContainerColor = palette.surface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }

            // Icon Category Chips (Horizontal)
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(categories) { (idx, label, icon) ->
                        val selected = selectedChip == idx
                        val chipBrush = if (selected) {
                            Brush.linearGradient(listOf(palette.accent, palette.info))
                        } else {
                            Brush.linearGradient(listOf(palette.surface, palette.surfaceHigh.copy(alpha = 0.65f)))
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { selectedChip = idx },
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Transparent,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.accent else palette.border,
                            ),
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(chipBrush)
                                    .widthIn(min = 80.dp)
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.size(30.dp),
                                    shape = CircleShape,
                                    color = if (selected) palette.onAccent.copy(alpha = 0.22f) else palette.accent.copy(alpha = 0.12f),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (selected) palette.onAccent else palette.accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.onAccent else palette.textPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Featured Real Course Card ("مُقترح لك")
            if (featuredCourse != null && selectedChip in listOf(0, 1, 2)) {
                item {
                    val fLessons = allLessons.filter { it.courseId == featuredCourse.id }
                    val fRatio = UserProgressRepository.computeRatio(fLessons, progressMap)
                    val completedCount = fLessons.count { progressMap[it.id]?.isCompleted == true }
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            Text(
                                text = "مُقترح لك · المتاح الآن",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        SullamGradientCard(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    palette.accent.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                                    palette.info.copy(alpha = if (palette.isDark) 0.22f else 0.10f),
                                    palette.surface,
                                ),
                            ),
                            onClick = { onOpenCourse(featuredCourse.id) },
                            borderColor = palette.accent.copy(alpha = 0.48f),
                            decorationColor = palette.accent.copy(alpha = 0.16f),
                            contentPadding = PaddingValues(18.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    SullamBadge(
                                        text = "متاح كاملاً",
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent,
                                        icon = Icons.Rounded.AutoAwesome,
                                    )
                                    Text(
                                        text = featuredCourse.title.resolve(),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Text(
                                        text = featuredCourse.description.resolve(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                SullamCircularProgressRing(
                                    progress = fRatio,
                                    size = 68.dp,
                                    strokeWidth = 7.dp,
                                    trackColor = palette.surface.copy(alpha = 0.7f),
                                    fillColor = palette.accent,
                                    endFillColor = palette.info,
                                ) {
                                    Text(
                                        text = "${(fRatio * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.accent,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            SullamProgressBar(
                                progress = fRatio,
                                height = 9.dp,
                                trackColor = palette.surface.copy(alpha = 0.75f),
                                fillColor = palette.accent,
                                endFillColor = palette.info,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${featuredCourse.unitCount} سورة · $completedCount / ${fLessons.size} درس",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary,
                                )
                                SullamPrimaryButton(
                                    text = if (completedCount > 0) "متابعة" else "ابدأ الآن",
                                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                    onClick = { onOpenCourse(featuredCourse.id) },
                                )
                            }
                        }
                    }
                }
            }

            // Section 1: مسارات المبتدئين
            if (selectedChip == 0 || selectedChip == 1) {
                item {
                    HorizontalTrackSection(
                        title = "مسارات المبتدئين",
                        subtitle = "مدخل ميسّر لفهم مفردات القرآن الكريم",
                        realCourses = filteredCourses,
                        allLessons = allLessons,
                        progressMap = progressMap,
                        upcoming = upcomingTracks.filter { it.sectionId == "beginners" },
                        onOpenCourse = onOpenCourse,
                        onContribute = { trackTitle ->
                            DeveloperContact.openWhatsApp(
                                context,
                                "السلام عليكم، أود المساهمة في تطوير مسار «$trackTitle» ضمن تطبيق سُلَّم التفسير.",
                            )
                        },
                    )
                }
            }

            // Section 2: أجزاء كاملة من القرآن
            if (selectedChip == 0 || selectedChip == 2) {
                item {
                    HorizontalTrackSection(
                        title = "أجزاء كاملة من القرآن",
                        subtitle = "جزء عمّ جاهز بالكامل وبقية الأجزاء قيد التطوير",
                        realCourses = filteredCourses,
                        allLessons = allLessons,
                        progressMap = progressMap,
                        upcoming = upcomingTracks.filter { it.sectionId == "juz" },
                        onOpenCourse = onOpenCourse,
                        onContribute = { trackTitle ->
                            DeveloperContact.openWhatsApp(
                                context,
                                "السلام عليكم، أود المساهمة في تطوير مسار «$trackTitle» ضمن تطبيق سُلَّم التفسير.",
                            )
                        },
                    )
                }
            }

            // Section 3: كتب التفسير الحقيقية
            if (selectedChip == 0 || selectedChip == 3) {
                item {
                    HorizontalTrackSection(
                        title = "مسارات كتب التفسير",
                        subtitle = "قريباً: دروس تفاعلية مبنية على أمهات كتب التفسير",
                        realCourses = emptyList(),
                        allLessons = allLessons,
                        progressMap = progressMap,
                        upcoming = upcomingTracks.filter { it.sectionId == "books" },
                        onOpenCourse = onOpenCourse,
                        onContribute = { trackTitle ->
                            DeveloperContact.openWhatsApp(
                                context,
                                "السلام عليكم، أود المساهمة في إعداد مسار «$trackTitle» ضمن تطبيق سُلَّم التفسير.",
                            )
                        },
                    )
                }
            }

            // Section 4: مسارات المتقدمين
            if (selectedChip == 0 || selectedChip == 4) {
                item {
                    HorizontalTrackSection(
                        title = "مسارات المتقدمين",
                        subtitle = "أصول التفسير والبلاغة وعلوم القرآن",
                        realCourses = emptyList(),
                        allLessons = allLessons,
                        progressMap = progressMap,
                        upcoming = upcomingTracks.filter { it.sectionId == "advanced" },
                        onOpenCourse = onOpenCourse,
                        onContribute = { trackTitle ->
                            DeveloperContact.openWhatsApp(
                                context,
                                "السلام عليكم، أود المساهمة في تطوير مسار «$trackTitle» ضمن تطبيق سُلَّم التفسير.",
                            )
                        },
                    )
                }
            }

            // Developer Contribution Card (WhatsApp 01208969671)
            item {
                SullamGradientCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.success.copy(alpha = if (palette.isDark) 0.24f else 0.14f),
                            palette.accent.copy(alpha = if (palette.isDark) 0.16f else 0.08f),
                            palette.surface,
                        ),
                    ),
                    borderColor = palette.success.copy(alpha = 0.42f),
                    decorationColor = palette.success.copy(alpha = 0.16f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(50.dp),
                            shape = CircleShape,
                            color = Color.Transparent,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.linearGradient(listOf(palette.success, palette.accent))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, tint = palette.onSuccess)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ساهم معنا في بناء المسارات القادمة",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "تواصل مع المطوّر عبر واتساب: ${DeveloperContact.WHATSAPP_DISPLAY}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    SullamPrimaryButton(
                        text = "تواصل عبر واتساب للمساهمة",
                        icon = Icons.Rounded.Chat,
                        containerColor = palette.success,
                        onClick = {
                            DeveloperContact.openWhatsApp(
                                context,
                                "السلام عليكم، أود التواصل للمساهمة في المحتوى أو تطوير تطبيق سُلَّم التفسير.",
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizontalTrackSection(
    title: String,
    subtitle: String,
    realCourses: List<CourseSummary>,
    allLessons: List<LessonSummary>,
    progressMap: Map<String, LessonProgressEntity>,
    upcoming: List<UpcomingTrackCard>,
    onOpenCourse: (String) -> Unit,
    onContribute: (String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
            IslamicStarMotif(color = palette.accent.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(realCourses, key = { it.id }) { course ->
                val cLessons = allLessons.filter { it.courseId == course.id }
                val ratio = UserProgressRepository.computeRatio(cLessons, progressMap)
                SullamGradientCard(
                    modifier = Modifier.width(256.dp),
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = if (palette.isDark) 0.24f else 0.14f),
                            palette.info.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                            palette.surface,
                        ),
                    ),
                    onClick = { onOpenCourse(course.id) },
                    borderColor = palette.accent.copy(alpha = 0.44f),
                    decorationColor = palette.accent.copy(alpha = 0.14f),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SullamBadge(
                            text = "${(ratio * 100).toInt()}% مكتمل",
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        )
                        Surface(
                            modifier = Modifier.size(34.dp),
                            shape = CircleShape,
                            color = palette.accent.copy(alpha = 0.15f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = course.title.resolve(),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = course.description.resolve(),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SullamProgressBar(
                        progress = ratio,
                        height = 7.dp,
                        fillColor = palette.accent,
                        endFillColor = palette.info,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${course.unitCount} وحدة · ${course.lessonCount} درس",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
            }

            itemsIndexed(upcoming, key = { _, it -> it.id }) { idx, item ->
                val tint = when (idx % 3) {
                    0 -> palette.warning
                    1 -> palette.info
                    else -> palette.accent
                }
                SullamGradientCard(
                    modifier = Modifier.width(240.dp),
                    brush = Brush.linearGradient(
                        colors = listOf(
                            tint.copy(alpha = if (palette.isDark) 0.16f else 0.09f),
                            palette.surfaceHigh.copy(alpha = 0.55f),
                            palette.surface,
                        ),
                    ),
                    onClick = { onContribute(item.title) },
                    borderColor = tint.copy(alpha = 0.28f),
                    decorationColor = tint.copy(alpha = 0.12f),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SullamBadge(
                            text = "قيد التطوير",
                            containerColor = palette.warning.copy(alpha = 0.16f),
                            contentColor = palette.warning,
                            icon = Icons.Rounded.Construction,
                        )
                        Text(
                            text = item.level,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tint.copy(alpha = 0.13f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.Chat, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                            Text(
                                text = "ساهم عبر واتساب",
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CourseDetailScreen(
    course: CourseSummary?,
    units: List<UnitSummary>,
    lessons: List<LessonSummary>,
    progressList: List<LessonProgressEntity>,
    onBack: () -> Unit,
    onOpenUnit: (String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val progressMap = remember(progressList) { progressList.associateBy { it.lessonId } }
    val courseRatio = UserProgressRepository.computeRatio(lessons, progressMap)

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = palette.textPrimary,
                        )
                    }
                    Text(
                        text = course?.title?.resolve() ?: stringResource(R.string.loading),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (course != null) {
                item {
                    SullamCard(
                        backgroundColor = palette.accent.copy(alpha = 0.08f),
                        borderColor = palette.accent.copy(alpha = 0.35f),
                    ) {
                        Text(
                            text = course.description.resolve(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${stringResource(R.string.course_author_prefix)} ${course.author}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SullamProgressBar(progress = courseRatio, height = 10.dp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "نسبة الإنجاز: ${stringResource(R.string.percent_format, (courseRatio * 100).toInt())}",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent,
                        )
                    }
                }
            }

            itemsIndexed(units, key = { _, u -> u.id }) { idx, unit ->
                val uLessons = lessons.filter { it.unitId == unit.id }
                val uRatio = UserProgressRepository.computeRatio(uLessons, progressMap)
                SullamCard(onClick = { onOpenUnit(unit.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                            color = if (uRatio >= 1f && uLessons.isNotEmpty()) palette.success else palette.accent.copy(alpha = 0.14f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (uRatio >= 1f && uLessons.isNotEmpty()) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.onSuccess)
                                } else {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = unit.title.resolve(),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = unit.description.resolve(),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.accent)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SullamProgressBar(progress = uRatio)
                }
            }
        }
    }
}

@Composable
fun UnitDetailScreen(
    unit: UnitSummary?,
    lessons: List<LessonSummary>,
    progressList: List<LessonProgressEntity>,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val progressMap = remember(progressList) { progressList.associateBy { it.lessonId } }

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = palette.textPrimary,
                        )
                    }
                    Text(
                        text = unit?.title?.resolve() ?: stringResource(R.string.unit_lessons_header),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (unit != null && unit.description.resolve().isNotBlank()) {
                item {
                    Text(
                        text = unit.description.resolve(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }

            itemsIndexed(lessons, key = { _, l -> l.id }) { _, lesson ->
                val lp = progressMap[lesson.id]
                val completed = lp?.isCompleted == true
                val inProgress = lp != null && !completed
                val nodeColor = when {
                    completed -> palette.success
                    inProgress -> palette.accent
                    else -> palette.surfaceHigh
                }
                val icon = when {
                    completed -> Icons.Rounded.CheckCircle
                    inProgress -> Icons.Rounded.PlayArrow
                    else -> Icons.Rounded.RadioButtonUnchecked
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = nodeColor,
                        border = BorderStroke(1.5.dp, if (completed || inProgress) nodeColor else palette.border),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = when {
                                    completed -> palette.onSuccess
                                    inProgress -> palette.onAccent
                                    else -> palette.textSecondary
                                },
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    SullamCard(
                        onClick = { onOpenLesson(lesson.id) },
                        modifier = Modifier.weight(1f),
                        borderColor = if (inProgress) palette.accent else palette.border,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = lesson.title.resolve(),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            SullamBadge(
                                text = when {
                                    completed -> stringResource(R.string.course_status_completed)
                                    inProgress -> stringResource(R.string.course_status_in_progress)
                                    else -> stringResource(R.string.course_status_new)
                                },
                                containerColor = when {
                                    completed -> palette.success.copy(alpha = 0.16f)
                                    inProgress -> palette.accent.copy(alpha = 0.14f)
                                    else -> palette.surfaceHigh
                                },
                                contentColor = when {
                                    completed -> palette.success
                                    inProgress -> palette.accent
                                    else -> palette.textSecondary
                                },
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = stringResource(R.string.course_minutes, lesson.estimatedMinutes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${lesson.pageCount} صفحات",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                            if (completed && lp != null && lp.accuracyPercent > 0) {
                                Text(
                                    text = "الدقة ${lp.accuracyPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.success,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
