package com.example.feature.tafsirroom

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.FlashcardEntity
import com.example.core.database.NoteCategoryEntity
import com.example.core.database.ReflectionNoteEntity
import com.example.core.designsystem.components.IslamicStarMotif
import com.example.core.designsystem.components.SullamBadge
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.components.SullamPrimaryButton
import com.example.core.designsystem.components.SullamProgressBar
import com.example.core.designsystem.components.SullamSecondaryButton
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.LocalQuranFontScale
import com.example.core.designsystem.theme.SullamSpacing
import com.example.core.designsystem.theme.UthmanicQuranFontFamily
import com.example.core.designsystem.theme.quranVerseTextStyle
import com.example.core.designsystem.theme.quranWordTextStyle

/**
 * Full-screen Note Editor page (replaces popup dialog).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    existingNote: ReflectionNoteEntity?,
    noteCategories: List<NoteCategoryEntity>,
    initialCategory: String? = null,
    onSave: (id: String, title: String, noteText: String, category: String, linkedText: String, linkedRef: String) -> Unit,
    onAddCategory: (String) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val fontScale = LocalQuranFontScale.current
    BackHandler { onBack() }

    val availableCats = remember(noteCategories) {
        noteCategories.map { it.name }.ifEmpty { listOf("تدبّر", "فوائد لغوية", "أسئلة", "تطبيق عملي") }
    }
    var title by remember(existingNote) { mutableStateOf(existingNote?.title.orEmpty()) }
    var body by remember(existingNote) { mutableStateOf(existingNote?.noteText.orEmpty()) }
    var selectedCategory by remember(existingNote, initialCategory, availableCats) {
        mutableStateOf(
            existingNote?.category?.ifBlank { null }
                ?: initialCategory?.ifBlank { null }
                ?: availableCats.first()
        )
    }
    var newCategoryName by remember { mutableStateOf("") }
    var showNewCatField by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top Header Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = palette.surface,
            tonalElevation = 0.dp,
            border = BorderStroke(0.5.dp, palette.border.copy(alpha = 0.55f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = SullamSpacing.maxReadingWidth)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = palette.textPrimary,
                        )
                    }
                    Surface(
                        modifier = Modifier.size(34.dp),
                        shape = CircleShape,
                        color = palette.accent.copy(alpha = 0.14f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (existingNote == null) "ملاحظة تدبّرية جديدة" else "تعديل الملاحظة",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                val canSave = body.trim().isNotEmpty()
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = canSave) {
                            val noteId = existingNote?.id ?: "note_${System.currentTimeMillis()}"
                            onSave(
                                noteId,
                                title.trim().ifBlank { "خاطرة تدبّرية" },
                                body.trim(),
                                selectedCategory,
                                existingNote?.linkedText.orEmpty(),
                                existingNote?.linkedRef.orEmpty(),
                            )
                            onBack()
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (canSave) palette.accent else palette.surfaceHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "حفظ",
                            tint = if (canSave) palette.onAccent else palette.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "حفظ",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (canSave) palette.onAccent else palette.textSecondary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = SullamSpacing.maxReadingWidth)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // If linked to a Quranic verse or lesson passage, display it beautifully
            if (existingNote != null && existingNote.linkedText.isNotBlank()) {
                SullamCard(
                    backgroundColor = palette.accent.copy(alpha = 0.08f),
                    borderColor = palette.accent.copy(alpha = 0.35f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = existingNote.linkedRef.ifBlank { "نص مرتبط بالملاحظة" },
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = existingNote.linkedText,
                        style = quranVerseTextStyle(fontScale).copy(fontSize = 21.sp, lineHeight = 40.sp),
                        color = palette.textPrimary,
                    )
                }
            }

            // Title input
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "عنوان الملاحظة",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("مثلاً: وقفة مع نعمة الهداية...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.surface,
                        unfocusedContainerColor = palette.surface,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Category picker chips + inline add new category
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "التصنيف",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showNewCatField = !showNewCatField },
                        shape = RoundedCornerShape(12.dp),
                        color = palette.accent.copy(alpha = 0.12f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "تصنيف جديد",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableCats.forEach { cat ->
                        val selected = selectedCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = cat,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent,
                                selectedLabelColor = palette.onAccent,
                                containerColor = palette.surface,
                                labelColor = palette.textPrimary,
                            ),
                        )
                    }
                }

                if (showNewCatField) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newCategoryName,
                            onValueChange = { newCategoryName = it },
                            placeholder = { Text("اكتب اسم التصنيف الجديد") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.surface,
                                unfocusedContainerColor = palette.surface,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        SullamPrimaryButton(
                            text = "إضافة",
                            onClick = {
                                val clean = newCategoryName.trim()
                                if (clean.isNotEmpty()) {
                                    onAddCategory(clean)
                                    selectedCategory = clean
                                    newCategoryName = ""
                                    showNewCatField = false
                                }
                            },
                        )
                    }
                }
            }

            // Large body editor
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "نص التدبّر أو الملاحظة",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    placeholder = { Text("دوّن تأملك أو سؤالك أو الفائدة اللغوية التي استوقفتك...") },
                    minLines = 8,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.surface,
                        unfocusedContainerColor = palette.surface,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/**
 * Full-screen Flashcard Creator / Editor page (replaces popup dialog).
 */
@Composable
fun FlashcardEditorScreen(
    onSave: (word: String, meaning: String, root: String, ref: String, surahName: String, isSynonym: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val fontScale = LocalQuranFontScale.current
    BackHandler { onBack() }

    var word by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    var root by remember { mutableStateOf("") }
    var surahName by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf("") }
    var isSynonym by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = palette.surface,
            tonalElevation = 0.dp,
            border = BorderStroke(0.5.dp, palette.border.copy(alpha = 0.55f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = SullamSpacing.maxReadingWidth)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = palette.textPrimary,
                        )
                    }
                    Surface(
                        modifier = Modifier.size(34.dp),
                        shape = CircleShape,
                        color = palette.accent.copy(alpha = 0.14f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Style,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "إضافة بطاقة تعليمية",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                val canSave = word.trim().isNotEmpty() && meaning.trim().isNotEmpty()
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = canSave) {
                            onSave(
                                word.trim(),
                                meaning.trim(),
                                root.trim(),
                                ref.trim(),
                                surahName.trim(),
                                isSynonym,
                            )
                            onBack()
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (canSave) palette.accent else palette.surfaceHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "حفظ",
                            tint = if (canSave) palette.onAccent else palette.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "حفظ",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (canSave) palette.onAccent else palette.textSecondary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = SullamSpacing.maxReadingWidth)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Live Preview Card in Uthmanic Script!
            SullamCard(
                backgroundColor = palette.accent.copy(alpha = 0.08f),
                borderColor = palette.accent.copy(alpha = 0.35f),
                contentPadding = PaddingValues(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SullamBadge(
                        text = if (isSynonym) "مرادف قرآني" else "معنى كلمة",
                        containerColor = palette.accent.copy(alpha = 0.16f),
                        contentColor = palette.accent,
                    )
                    IslamicStarMotif(color = palette.accent.copy(alpha = 0.45f), modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = word.ifBlank { "معاينة الكلمة بالرسم العثماني" },
                    style = quranWordTextStyle(fontScale).copy(
                        fontSize = if (word.isBlank()) 20.sp else 30.sp,
                    ),
                    color = if (word.isBlank()) palette.textSecondary else palette.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (meaning.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = meaning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Type toggle: معنى / مرادف
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "نوع البطاقة",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TypeTogglePill(
                        label = "معنى كلمة",
                        selected = !isSynonym,
                        onClick = { isSynonym = false },
                        modifier = Modifier.weight(1f),
                    )
                    TypeTogglePill(
                        label = "مرادف قرآني",
                        selected = isSynonym,
                        onClick = { isSynonym = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            OutlinedTextField(
                value = word,
                onValueChange = { word = it },
                label = { Text("الكلمة أو اللفظ القرآني") },
                placeholder = { Text("مثال: الْقَارِعَةُ أو غَاسِقٍ") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = meaning,
                onValueChange = { meaning = it },
                label = { Text(if (isSynonym) "المرادف أو المقابل في المعنى" else "المعنى التفسيري المبسّط") },
                placeholder = { Text("اكتب الشرح الواضح الذي يسهل تذكّره") },
                minLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = root,
                    onValueChange = { root = it },
                    label = { Text("الجذر (اختياري)") },
                    placeholder = { Text("ق-ر-ع") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.surface,
                        unfocusedContainerColor = palette.surface,
                    ),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = surahName,
                    onValueChange = { surahName = it },
                    label = { Text("السورة (اختياري)") },
                    placeholder = { Text("القارعة") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.surface,
                        unfocusedContainerColor = palette.surface,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = ref,
                onValueChange = { ref = it },
                label = { Text("الموضع أو الآية (اختياري)") },
                placeholder = { Text("سورة القارعة • الآية ١") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            SullamPrimaryButton(
                text = "حفظ البطاقة في مكتبتي",
                icon = Icons.Rounded.Check,
                enabled = word.trim().isNotEmpty() && meaning.trim().isNotEmpty(),
                onClick = {
                    onSave(
                        word.trim(),
                        meaning.trim(),
                        root.trim(),
                        ref.trim(),
                        surahName.trim(),
                        isSynonym,
                    )
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TypeTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppThemePalette.current
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) palette.accent else palette.surface,
        border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) palette.onAccent else palette.textPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}

/**
 * Dedicated full-screen Flashcard Review Session cycling through ALL saved flashcards.
 */
@Composable
fun FlashcardReviewSessionScreen(
    flashcards: List<FlashcardEntity>,
    onExit: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val fontScale = LocalQuranFontScale.current
    BackHandler { onExit() }

    var index by remember(flashcards.size) { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }

    val safeIndex = index.coerceIn(0, (flashcards.size - 1).coerceAtLeast(0))
    val currentCard = flashcards.getOrNull(safeIndex)
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "flashcard_review_flip",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top header + progress
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = SullamSpacing.maxReadingWidth),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onExit) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "إنهاء المراجعة",
                    tint = palette.textPrimary,
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "مراجعة البطاقات",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                if (flashcards.isNotEmpty() && !completed) {
                    Text(
                        text = "${safeIndex + 1} من ${flashcards.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                    )
                }
            }
            Spacer(modifier = Modifier.size(48.dp))
        }

        if (flashcards.isNotEmpty() && !completed) {
            Spacer(modifier = Modifier.height(6.dp))
            SullamProgressBar(
                progress = (safeIndex + 1).toFloat() / flashcards.size.toFloat(),
                height = 7.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = SullamSpacing.maxReadingWidth),
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (flashcards.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(48.dp))
                    Text("لا توجد بطاقات للمراجعة بعد", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    SullamSecondaryButton(text = "رجوع", onClick = onExit)
                }
            }
        } else if (completed) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                SullamCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = SullamSpacing.maxReadingWidth),
                    backgroundColor = palette.success.copy(alpha = 0.08f),
                    borderColor = palette.success.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(28.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(64.dp),
                            shape = CircleShape,
                            color = palette.success,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.onSuccess, modifier = Modifier.size(34.dp))
                            }
                        }
                        Text(
                            text = "أتممت مراجعة جميع البطاقات!",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "راجعت ${flashcards.size} بطاقة من مفرداتك ومرادفاتك المحفوظة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SullamPrimaryButton(
                            text = "إعادة المراجعة",
                            onClick = {
                                index = 0
                                flipped = false
                                completed = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SullamSecondaryButton(
                            text = "العودة إلى البطاقات",
                            onClick = onExit,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        } else if (currentCard != null) {
            // Large Tactile Flip Card
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = SullamSpacing.maxReadingWidth),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .graphicsLayer {
                            rotationY = rotation
                            cameraDistance = 14f * density
                        }
                        .clickable { flipped = !flipped },
                    shape = RoundedCornerShape(28.dp),
                    color = if (rotation > 90f) palette.accent.copy(alpha = 0.08f) else palette.surface,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.5.dp, palette.accent.copy(alpha = 0.45f)),
                ) {
                    val showBack = rotation > 90f
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { if (showBack) rotationY = 180f }
                            .padding(28.dp),
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.TopStart),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SullamBadge(
                                text = if (currentCard.isSynonym) "مرادف" else "معنى كلمة",
                                containerColor = palette.accent.copy(alpha = 0.14f),
                                contentColor = palette.accent,
                            )
                            if (currentCard.root.isNotBlank()) {
                                SullamBadge(
                                    text = "الجذر: ${currentCard.root}",
                                    containerColor = palette.surfaceHigh,
                                    contentColor = palette.textSecondary,
                                )
                            }
                        }

                        IslamicStarMotif(
                            color = palette.accent.copy(alpha = 0.35f),
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.TopEnd),
                        )

                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (!showBack) {
                                Text(
                                    text = currentCard.word,
                                    fontFamily = UthmanicQuranFontFamily,
                                    fontSize = (42f * fontScale.multiplier).sp,
                                    lineHeight = (68f * fontScale.multiplier).sp,
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center,
                                )
                                if (currentCard.contextRef.isNotBlank() || currentCard.surahName.isNotBlank()) {
                                    Text(
                                        text = currentCard.contextRef.ifBlank { "سورة ${currentCard.surahName}" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.accent,
                                    )
                                }
                            } else {
                                Text(
                                    text = currentCard.word,
                                    fontFamily = UthmanicQuranFontFamily,
                                    fontSize = (24f * fontScale.multiplier).sp,
                                    color = palette.accent,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = currentCard.meaning,
                                    style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 34.sp),
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (showBack) "اضغط للعودة للكلمة" else "اضغط لقلب البطاقة وإظهار المعنى",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = SullamSpacing.maxReadingWidth),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SullamSecondaryButton(
                    text = "السابقة",
                    enabled = safeIndex > 0,
                    onClick = {
                        index = (safeIndex - 1).coerceAtLeast(0)
                        flipped = false
                    },
                    modifier = Modifier.weight(1f),
                )
                SullamPrimaryButton(
                    text = if (safeIndex < flashcards.lastIndex) "التالية" else "إنهاء المراجعة",
                    icon = if (safeIndex < flashcards.lastIndex) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Check,
                    onClick = {
                        if (safeIndex < flashcards.lastIndex) {
                            index = safeIndex + 1
                            flipped = false
                        } else {
                            completed = true
                        }
                    },
                    modifier = Modifier.weight(1.4f),
                )
            }
        }
    }
}
