package com.example.feature.tafsirroom

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.core.data.DeveloperContact
import com.example.core.data.TafsirBookItem
import com.example.core.data.TafsirBooksCatalog
import com.example.core.database.FlashcardEntity
import com.example.core.database.NoteCategoryEntity
import com.example.core.database.ReflectionNoteEntity
import com.example.core.designsystem.components.IslamicStarMotif
import com.example.core.designsystem.components.SullamBadge
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.components.SullamEmptyState
import com.example.core.designsystem.components.SullamPrimaryButton
import com.example.core.designsystem.components.SullamSecondaryButton
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.LocalQuranFontScale
import com.example.core.designsystem.theme.SullamSpacing
import com.example.core.designsystem.theme.UthmanicQuranFontFamily
import com.example.core.designsystem.theme.quranVerseTextStyle

@Composable
fun TafsirRoomScreen(
    notes: List<ReflectionNoteEntity>,
    noteCategories: List<NoteCategoryEntity>,
    flashcards: List<FlashcardEntity>,
    onOpenNewNote: (initialCategory: String?) -> Unit,
    onEditNote: (ReflectionNoteEntity) -> Unit,
    onDeleteNote: (String) -> Unit,
    onAddCategory: (String) -> Unit,
    onOpenNewFlashcard: () -> Unit,
    onOpenFlashcardReview: () -> Unit,
    onDeleteFlashcard: (String) -> Unit,
    initialSection: Int = 0,
) {
    val palette = LocalAppThemePalette.current
    var activeSection by remember { mutableIntStateOf(initialSection) } // 0=التفسير (كتب), 1=ملاحظاتي, 2=البطاقات

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Screen Header + Segmented Section Switcher
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = SullamSpacing.maxReadingWidth)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.tafsir_library_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "كتب التفسير · ملاحظاتي · البطاقات التعليمية",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
                IslamicStarMotif(color = palette.accent.copy(alpha = 0.65f), modifier = Modifier.size(26.dp))
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.surfaceHigh,
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val tabs = listOf(
                        Triple(0, "التفسير", Icons.Rounded.MenuBook),
                        Triple(1, "ملاحظاتي (${notes.size})", Icons.Rounded.EditNote),
                        Triple(2, "البطاقات (${flashcards.size})", Icons.Rounded.Style),
                    )
                    tabs.forEach { (idx, label, icon) ->
                        val selected = activeSection == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { activeSection = idx },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) palette.accent else palette.surfaceHigh,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) palette.onAccent else palette.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.onAccent else palette.textPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeSection) {
            0 -> TafsirBooksSection()
            1 -> NotesSection(
                notes = notes,
                noteCategories = noteCategories,
                onOpenNewNote = onOpenNewNote,
                onEditNote = onEditNote,
                onDeleteNote = onDeleteNote,
                onAddCategory = onAddCategory,
            )
            else -> FlashcardsSection(
                flashcards = flashcards,
                onOpenNewFlashcard = onOpenNewFlashcard,
                onOpenFlashcardReview = onOpenFlashcardReview,
                onDeleteFlashcard = onDeleteFlashcard,
            )
        }
    }
}

@Composable
private fun TafsirBooksSection() {
    val palette = LocalAppThemePalette.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }

    val filteredBooks = remember(query, selectedCategory) {
        TafsirBooksCatalog.books.filter { book ->
            val matchesCat = selectedCategory == "الكل" || book.category == selectedCategory
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                book.title.contains(q, ignoreCase = true) ||
                book.author.contains(q, ignoreCase = true) ||
                book.description.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = SullamSpacing.maxReadingWidth),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث عن كتاب تفسير أو مؤلف...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TafsirBooksCatalog.categories) { cat ->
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
        }

        item {
            SullamCard(
                backgroundColor = palette.accent.copy(alpha = 0.08f),
                borderColor = palette.accent.copy(alpha = 0.3f),
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = palette.accent)
                    Text(
                        text = "أشهر كتب التفسير المعتمدة: يمكنك تحميل نسخة PDF من مكتبة نور أو طلب النسخة الورقية عبر واتساب.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary,
                    )
                }
            }
        }

        items(filteredBooks, key = { it.id }) { book ->
            TafsirBookCard(
                book = book,
                onDownloadPdf = { DeveloperContact.openUrl(context, book.pdfUrl) },
                onBuyWhatsApp = {
                    DeveloperContact.openWhatsApp(
                        context = context,
                        message = "السلام عليكم، أرغب في شراء النسخة الورقية من كتاب «${book.title}» (${book.author}).",
                    )
                },
            )
        }
    }
}

@Composable
private fun TafsirBookCard(
    book: TafsirBookItem,
    onDownloadPdf: () -> Unit,
    onBuyWhatsApp: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    SullamCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Online cover image via Coil with clean static Islamic cover fallback when offline/unavailable
            Surface(
                modifier = Modifier
                    .width(86.dp)
                    .height(122.dp),
                shape = RoundedCornerShape(14.dp),
                color = palette.accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                shadowElevation = 2.dp,
            ) {
                if (!book.coverUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = book.coverUrl,
                        contentDescription = book.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = { StaticBookCoverFallback(book.shortTitleForCover) },
                        error = { StaticBookCoverFallback(book.shortTitleForCover) },
                    )
                } else {
                    StaticBookCoverFallback(book.shortTitleForCover)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SullamBadge(
                        text = book.category,
                        containerColor = palette.accent.copy(alpha = 0.13f),
                        contentColor = palette.accent,
                    )
                    Text(
                        text = book.volumes,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = book.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SullamSecondaryButton(
                text = "تحميل PDF",
                icon = Icons.Rounded.Download,
                onClick = onDownloadPdf,
                modifier = Modifier.weight(1f),
            )
            SullamPrimaryButton(
                text = "شراء ورقي",
                icon = Icons.Rounded.Chat,
                onClick = onBuyWhatsApp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StaticBookCoverFallback(shortTitle: String) {
    val palette = LocalAppThemePalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.90f),
                        palette.accent.copy(alpha = 0.68f),
                    ),
                ),
            )
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IslamicStarMotif(color = palette.onAccent.copy(alpha = 0.72f), modifier = Modifier.size(22.dp))
            Text(
                text = shortTitle,
                fontFamily = UthmanicQuranFontFamily,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = palette.onAccent,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun NotesSection(
    notes: List<ReflectionNoteEntity>,
    noteCategories: List<NoteCategoryEntity>,
    onOpenNewNote: (initialCategory: String?) -> Unit,
    onEditNote: (ReflectionNoteEntity) -> Unit,
    onDeleteNote: (String) -> Unit,
    onAddCategory: (String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val fontScale = LocalQuranFontScale.current
    var selectedCategory by remember { mutableStateOf("الكل") }
    var showAddCategoryRow by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }

    val allCats = remember(noteCategories) {
        listOf("الكل") + noteCategories.map { it.name }.ifEmpty { listOf("تدبّر", "فوائد لغوية", "أسئلة", "تطبيق عملي") }
    }
    val filteredNotes = remember(notes, selectedCategory) {
        if (selectedCategory == "الكل") notes else notes.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = SullamSpacing.maxReadingWidth),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Primary action row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SullamPrimaryButton(
                    text = "ملاحظة جديدة",
                    icon = Icons.Rounded.Add,
                    onClick = { onOpenNewNote(selectedCategory.takeIf { it != "الكل" }) },
                    modifier = Modifier.weight(1.4f),
                )
                SullamSecondaryButton(
                    text = "تصنيف",
                    icon = Icons.Rounded.Add,
                    onClick = { showAddCategoryRow = !showAddCategoryRow },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (showAddCategoryRow) {
            item {
                SullamCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newCategoryName,
                            onValueChange = { newCategoryName = it },
                            placeholder = { Text("اسم التصنيف الجديد") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        SullamPrimaryButton(
                            text = "حفظ",
                            onClick = {
                                val clean = newCategoryName.trim()
                                if (clean.isNotEmpty()) {
                                    onAddCategory(clean)
                                    selectedCategory = clean
                                    newCategoryName = ""
                                    showAddCategoryRow = false
                                }
                            },
                        )
                    }
                }
            }
        }

        // Category tabs row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(allCats) { cat ->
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
        }

        if (filteredNotes.isEmpty()) {
            item {
                SullamEmptyState(
                    icon = Icons.Rounded.EditNote,
                    title = "لا توجد ملاحظات في هذا التصنيف",
                    body = "افتح صفحة كتابة ملاحظة جديدة لتدوين تأملك، أو اضغط ضغطاً مطولاً على أي آية أو شرح داخل الدرس.",
                    actionText = "كتابة ملاحظة جديدة",
                    onAction = { onOpenNewNote(selectedCategory.takeIf { it != "الكل" }) },
                )
            }
        } else {
            items(filteredNotes, key = { it.id }) { note ->
                SullamCard(
                    onClick = { onEditNote(note) },
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SullamBadge(
                            text = note.category.ifBlank { "تدبّر" },
                            containerColor = palette.accent.copy(alpha = 0.14f),
                            contentColor = palette.accent,
                        )
                        IconButton(onClick = { onDeleteNote(note.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف الملاحظة",
                                tint = palette.textSecondary,
                            )
                        }
                    }
                    if (note.linkedText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceHigh,
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                if (note.linkedRef.isNotBlank()) {
                                    Text(
                                        text = note.linkedRef,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = note.linkedText,
                                    style = quranVerseTextStyle(fontScale).copy(fontSize = 18.sp, lineHeight = 34.sp),
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = note.title.ifBlank { "ملاحظة تدبّرية" },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = note.noteText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashcardsSection(
    flashcards: List<FlashcardEntity>,
    onOpenNewFlashcard: () -> Unit,
    onOpenFlashcardReview: () -> Unit,
    onDeleteFlashcard: (String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val fontScale = LocalQuranFontScale.current
    var typeFilter by remember { mutableIntStateOf(0) } // 0=الكل, 1=معاني, 2=مرادفات

    val filteredCards = remember(flashcards, typeFilter) {
        when (typeFilter) {
            1 -> flashcards.filter { !it.isSynonym }
            2 -> flashcards.filter { it.isSynonym }
            else -> flashcards
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = SullamSpacing.maxReadingWidth),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Prominent Review All CTA + Add New Card
        item {
            SullamCard(
                backgroundColor = palette.accent.copy(alpha = 0.10f),
                borderColor = palette.accent.copy(alpha = 0.4f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "بطاقات المفردات والمرادفات",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (flashcards.isEmpty()) "احفظ الكلمات من الدروس أو أضف بطاقتك الأولى" else "لديك ${flashcards.size} بطاقة جاهزة للمراجعة والتثبيت",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = palette.accent,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Style, contentDescription = null, tint = palette.onAccent)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SullamPrimaryButton(
                        text = "مراجعة الكل",
                        icon = Icons.Rounded.PlayArrow,
                        enabled = flashcards.isNotEmpty(),
                        onClick = onOpenFlashcardReview,
                        modifier = Modifier.weight(1.3f),
                    )
                    SullamSecondaryButton(
                        text = "بطاقة جديدة",
                        icon = Icons.Rounded.Add,
                        onClick = onOpenNewFlashcard,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Filter Chips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("الكل (${flashcards.size})", "معاني", "مرادفات").forEachIndexed { idx, label ->
                    val selected = typeFilter == idx
                    FilterChip(
                        selected = selected,
                        onClick = { typeFilter = idx },
                        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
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
        }

        if (filteredCards.isEmpty()) {
            item {
                SullamEmptyState(
                    icon = Icons.Rounded.Style,
                    title = "لا توجد بطاقات تعليمية بعد",
                    body = "أضف كلمات قرآنية أو مرادفات من صفحة إضافة البطاقة، أو احفظها مباشرة أثناء دراسة جزء عمّ.",
                    actionText = "إضافة بطاقة جديدة",
                    onAction = onOpenNewFlashcard,
                )
            }
        } else {
            items(filteredCards, key = { it.id }) { card ->
                LargeFlipFlashcard(
                    card = card,
                    fontScale = fontScale,
                    onDelete = { onDeleteFlashcard(card.id) },
                )
            }
        }
    }
}

@Composable
private fun LargeFlipFlashcard(
    card: FlashcardEntity,
    fontScale: com.example.core.designsystem.theme.QuranFontScale,
    onDelete: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    var flipped by remember(card.id) { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "card_flip_${card.id}",
    )
    val showBack = rotation > 90f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clickable { flipped = !flipped },
        shape = RoundedCornerShape(24.dp),
        color = if (showBack) palette.accent.copy(alpha = 0.08f) else palette.surface,
        border = BorderStroke(1.2.dp, if (showBack) palette.accent.copy(alpha = 0.45f) else palette.border),
        shadowElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { if (showBack) rotationY = 180f }
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SullamBadge(
                        text = if (card.isSynonym) "مرادف" else "معنى كلمة",
                        containerColor = palette.accent.copy(alpha = 0.14f),
                        contentColor = palette.accent,
                    )
                    if (card.root.isNotBlank()) {
                        SullamBadge(
                            text = card.root,
                            containerColor = palette.surfaceHigh,
                            contentColor = palette.textSecondary,
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف البطاقة",
                        tint = palette.textSecondary,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!showBack) {
                    Text(
                        text = card.word,
                        fontFamily = UthmanicQuranFontFamily,
                        fontSize = (34f * fontScale.multiplier).sp,
                        lineHeight = (54f * fontScale.multiplier).sp,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    if (card.contextRef.isNotBlank() || card.surahName.isNotBlank()) {
                        Text(
                            text = card.contextRef.ifBlank { "سورة ${card.surahName}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accent,
                        )
                    }
                } else {
                    Text(
                        text = card.meaning,
                        style = MaterialTheme.typography.titleLarge.copy(lineHeight = 30.sp),
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Row(
                modifier = Modifier.align(Alignment.BottomCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.Flip, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                Text(
                    text = if (showBack) "اضغط للعودة إلى الكلمة" else "اضغط لقلب البطاقة وإظهار المعنى",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
            }
        }
    }
}
