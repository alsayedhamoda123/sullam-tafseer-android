package com.example.feature.bookmarks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.database.BookmarkEntity
import com.example.core.database.ReflectionNoteEntity
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.components.SullamEmptyState
import com.example.core.designsystem.components.SullamSecondaryButton
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.LocalQuranFontScale
import com.example.core.designsystem.theme.SullamSpacing
import com.example.core.designsystem.theme.quranVerseTextStyle

@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkEntity>,
    notes: List<ReflectionNoteEntity>,
    onBack: () -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    quranBookmarks: List<com.example.core.database.QuranBookmarkEntity> = emptyList(),
    surahNames: Map<Int, String> = emptyMap(),
    onOpenQuranAyah: (surah: Int, ayah: Int) -> Unit = { _, _ -> },
    onDeleteQuranBookmark: (String) -> Unit = {},
    onOpenTafsirLibrary: () -> Unit = {},
    showBackButton: Boolean = true,
) {
    val palette = LocalAppThemePalette.current
    val fontScale = LocalQuranFontScale.current
    var tab by remember { mutableIntStateOf(0) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = palette.textPrimary,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.bookmarks_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(start = if (showBackButton) 0.dp else 8.dp),
                    )
                }
                androidx.compose.material3.TextButton(onClick = onOpenTafsirLibrary) {
                    Text("مكتبة الملاحظات والبطاقات", color = palette.accent)
                }
            }
            TabRow(
                selectedTabIndex = tab,
                containerColor = palette.surface,
                contentColor = palette.accent,
                indicator = { positions ->
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[tab]),
                        color = palette.accent,
                    )
                },
                modifier = Modifier.padding(horizontal = 4.dp).clip(RoundedCornerShape(14.dp)),
            ) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text("الآيات (${quranBookmarks.size})") },
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text("${stringResource(R.string.bookmarks_tab_saved)} (${bookmarks.size})") },
                )
                Tab(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    text = { Text("${stringResource(R.string.bookmarks_tab_notes)} (${notes.size})") },
                )
            }
        }

        when (tab) {
            0 -> {
                if (quranBookmarks.isEmpty()) {
                    SullamEmptyState(
                        icon = Icons.Rounded.BookmarkBorder,
                        title = "لا توجد آيات محفوظة بعد",
                        body = "اضغط على أيقونة الحفظ داخل قارئ المصحف لتجمع الآيات المفضلة هنا.",
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = SullamSpacing.maxReadingWidth),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(quranBookmarks, key = { it.id }) { qb ->
                            val sName = surahNames[qb.surah] ?: "سورة ${qb.surah}"
                            SullamCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "سورة $sName — الآية ${qb.ayah}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { onDeleteQuranBookmark(qb.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.action_delete),
                                            tint = palette.textSecondary,
                                        )
                                    }
                                }
                                if (qb.noteText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(qb.noteText, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                SullamSecondaryButton(
                                    text = "افتح الآية والتفسير",
                                    onClick = { onOpenQuranAyah(qb.surah, qb.ayah) },
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                if (bookmarks.isEmpty()) {
                    SullamEmptyState(
                        icon = Icons.Rounded.BookmarkBorder,
                        title = stringResource(R.string.bookmarks_empty_title),
                        body = stringResource(R.string.bookmarks_empty_body),
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = SullamSpacing.maxReadingWidth),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(bookmarks, key = { it.id }) { bm ->
                            SullamCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = bm.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = palette.textSecondary)
                                    }
                                }
                                if (bm.arabicText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "﴿ ${bm.arabicText} ﴾",
                                        style = quranVerseTextStyle(fontScale),
                                        color = palette.textPrimary,
                                    )
                                }
                                if (bm.tafsirText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(bm.tafsirText, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                }
                                if (bm.lessonId.isNotBlank() && !bm.lessonId.startsWith("room_")) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    SullamSecondaryButton(
                                        text = "فتح الدرس",
                                        onClick = { onOpenLesson(bm.lessonId) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (notes.isEmpty()) {
                    SullamEmptyState(
                        icon = Icons.Rounded.EditNote,
                        title = "لا توجد ملاحظات تدبرية بعد",
                        body = "اكتب تأملاتك في الدروس أو داخل مكتبة التفسير لتبقى محفوظة هنا.",
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = SullamSpacing.maxReadingWidth),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(notes, key = { it.id }) { note ->
                            SullamCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = note.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = palette.textSecondary)
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(note.noteText, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
