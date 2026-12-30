package com.example.core.block

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.components.IslamicStarMotif
import com.example.core.designsystem.components.SullamBadge
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.components.SullamSecondaryButton
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.LocalQuranFontScale
import com.example.core.designsystem.theme.quranVerseTextStyle
import com.example.core.designsystem.theme.quranWordTextStyle
import com.example.core.designsystem.theme.tafsirBodyTextStyle
import com.example.core.model.ContentBlock
import com.example.core.model.WordFocusEntry

/**
 * Central Block Registry dispatching Core & Tafsir blocks.
 * Unknown block types safely render UnsupportedBlockCard instead of crashing.
 */
@Composable
fun BlockRenderer(
    block: ContentBlock,
    showTafsirByDefault: Boolean,
    isOnline: Boolean,
    isBookmarked: Boolean = false,
    reflectionNote: String = "",
    onToggleBookmark: ((ContentBlock) -> Unit)? = null,
    onSaveReflection: ((ContentBlock, String) -> Unit)? = null,
    onLongPressText: ((text: String, ref: String) -> Unit)? = null,
    onSaveWordToFlashcard: ((word: String, meaning: String, root: String, ref: String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        when (block.type) {
            "text" -> TextBlockView(block, onLongPressText)
            "richText" -> RichTextBlockView(block)
            "heading" -> HeadingBlockView(block)
            "list" -> ListBlockView(block)
            "surah_theme" -> SurahThemeBlockView(block)
            "quranText", "quran_verse" -> QuranVerseBlockView(
                block = block,
                defaultExpanded = showTafsirByDefault,
                isBookmarked = isBookmarked,
                onToggleBookmark = onToggleBookmark,
                onLongPressText = onLongPressText,
            )
            "quran_passage" -> QuranPassageBlockView(block, showTafsirByDefault)
            "quran_word_focus" -> QuranWordFocusBlockView(
                block = block,
                onSaveWordToFlashcard = onSaveWordToFlashcard,
                onLongPressText = onLongPressText,
            )
            "language_note" -> LanguageNoteBlockView(block, onLongPressText)
            "tafsir_excerpt" -> TafsirExcerptBlockView(block, onLongPressText)
            "audio" -> AudioBlockView(block, isOnline)
            "youtube" -> YoutubeFacadeBlockView(block, isOnline)
            "image" -> ImageBlockView(block, isOnline)
            "quote" -> QuoteBlockView(block)
            "callout" -> CalloutBlockView(block)
            "reflection", "reflection_prompt" -> ReflectionBlockView(
                block = block,
                initialText = reflectionNote,
                onSave = { text -> onSaveReflection?.invoke(block, text) },
            )
            "summary" -> SummaryBlockView(block)
            "divider" -> DividerBlockView()
            "table" -> TableBlockView(block)
            "comparison" -> ComparisonBlockView(block)
            else -> UnsupportedBlockCard(block)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TextBlockView(
    block: ContentBlock,
    onLongPressText: ((String, String) -> Unit)? = null,
) {
    val palette = LocalAppThemePalette.current
    val scale = LocalQuranFontScale.current
    Text(
        text = block.text,
        style = tafsirBodyTextStyle(scale),
        color = palette.textPrimary,
        modifier = if (onLongPressText != null) {
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .combinedClickable(
                    onClick = {},
                    onLongClick = { onLongPressText(block.text, block.title.ifBlank { "فقرة من الدرس" }) },
                )
        } else Modifier,
    )
}

@Composable
private fun RichTextBlockView(block: ContentBlock) {
    val palette = LocalAppThemePalette.current
    val scale = LocalQuranFontScale.current
    // Safe stripped rendering without untrusted WebView execution
    val clean = remember(block.richTextHtml) {
        block.richTextHtml
            .replace(Regex("(?i)<script.*?>.*?</script>"), "")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</p>|</li>|</h3>|</h4>"), "\n")
            .replace(Regex("(?i)<li>"), "• ")
            .replace(Regex("<[^>]*>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }
    Text(
        text = clean.ifBlank { block.text },
        style = tafsirBodyTextStyle(scale),
        color = palette.textPrimary,
    )
}

@Composable
private fun HeadingBlockView(block: ContentBlock) {
    val palette = LocalAppThemePalette.current
    Text(
        text = block.text.ifBlank { block.title },
        style = if (block.level <= 2) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
        color = palette.accent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
private fun ListBlockView(block: ContentBlock) {
    val palette = LocalAppThemePalette.current
    val scale = LocalQuranFontScale.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (block.title.isNotBlank()) {
            Text(
                text = block.title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
        block.items.forEachIndexed { index, item ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    modifier = Modifier.padding(top = 6.dp).size(if (block.ordered) 24.dp else 8.dp),
                    shape = CircleShape,
                    color = palette.accent.copy(alpha = if (block.ordered) 0.16f else 1f),
                ) {
                    if (block.ordered) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Text(
                    text = item,
                    style = tafsirBodyTextStyle(scale),
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuranVerseBlockView(
    block: ContentBlock,
    defaultExpanded: Boolean,
    isBookmarked: Boolean,
    onToggleBookmark: ((ContentBlock) -> Unit)?,
    onLongPressText: ((String, String) -> Unit)? = null,
) {
    val palette = LocalAppThemePalette.current
    val scale = LocalQuranFontScale.current
    var tafsirExpanded by remember(block.id, defaultExpanded) { mutableStateOf(defaultExpanded) }
    val refText = buildString {
        append(block.surahName.ifBlank { "آية كريمة" })
        if (block.ayahRange.isNotBlank()) append(" • آية ${block.ayahRange}")
    }

    SullamCard(
        backgroundColor = palette.surface,
        borderColor = palette.accent.copy(alpha = 0.40f),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(18.dp),
    ) {
        // Header row: Surah + Ayah chip + Bookmark action
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IslamicStarMotif(
                    color = palette.accent.copy(alpha = 0.65f),
                    modifier = Modifier.size(22.dp),
                )
                SullamBadge(
                    text = refText,
                    containerColor = palette.accent.copy(alpha = 0.12f),
                    contentColor = palette.accent,
                )
            }
            if (onToggleBookmark != null) {
                IconButton(onClick = { onToggleBookmark(block) }) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = stringResource(
                            if (isBookmarked) R.string.action_remove_bookmark else R.string.action_add_bookmark
                        ),
                        tint = if (isBookmarked) palette.accent else palette.textSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quranic text in Amiri calligraphy with long-press note/flashcard support
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(
                    onClick = {},
                    onLongClick = { onLongPressText?.invoke(block.arabicText, refText) },
                ),
            shape = RoundedCornerShape(16.dp),
            color = palette.surfaceHigh.copy(alpha = 0.72f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "﴿ ${block.arabicText} ﴾",
                    style = quranVerseTextStyle(scale),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                )
                if (onLongPressText != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "اضغط مطوّلاً لإضافة تدبّر أو حفظ في البطاقات",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary.copy(alpha = 0.8f),
                    )
                }
            }
        }

        if (block.tafsirText.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            TextButton(
                onClick = { tafsirExpanded = !tafsirExpanded },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(if (tafsirExpanded) R.string.action_hide_tafsir else R.string.action_show_tafsir),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent,
                )
                Icon(
                    imageVector = if (tafsirExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = palette.accent,
                )
            }
            AnimatedVisibility(
                visible = tafsirExpanded,
                enter = fadeIn() + expandVertically(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                ) {
                    HorizontalDivider(color = palette.border)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.block_tafsir_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = block.tafsirText,
                        style = tafsirBodyTextStyle(scale),
                        color = palette.textPrimary,
                    )
                    if (block.source.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "المصدر: ${block.source}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranPassageBlockView(block: ContentBlock, showTafsir: Boolean) {
    val palette = LocalAppThemePalette.current
    val scale = LocalQuranFontScale.current
    SullamCard(borderColor = palette.accent.copy(alpha = 0.4f)) {
        SullamBadge(
            text = block.surahName.ifBlank { "مقطع قرآني" },
            containerColor = palette.accent.copy(alpha = 0.12f),
            contentColor = palette.accent,
        )
        Spacer(modifier = Modifier.height(12.dp))
        block.passageAyahs.forEach { ayah ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (ayah.isHighlighted) palette.accent.copy(alpha = 0.12f) else palette.surfaceHigh.copy(alpha = 0.5f),
                border = if (ayah.isHighlighted) BorderStroke(1.dp, palette.accent) else null,
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "${ayah.arabicText} ﴿${ayah.number}﴾",
                        style = quranVerseTextStyle(scale),
                        color = palette.textPrimary,
                        textAlign = TextAlign.Start,
                    )
                    if (showTafsir && ayah.tafsirText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = ayah.tafsirText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun SurahThemeBlockView(block: ContentBlock) {
    val palette = LocalAppThemePalette.current
    SullamCard(
        backgroundColor = palette.accent.copy(alpha = 0.08f),
        borderColor = palette.accent.copy(alpha = 0.35f),
        cornerRadius = 22.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IslamicStarMotif(color = palette.accent, modifier = Modifier.size(22.dp))
            Text(
                text = "محور السورة",
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = block.theme.ifBlank { block.text },
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textPrimary,
            fontWeight = FontWeight.SemiBold,
        )
        if (block.keyTopics.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                block.keyTopics.forEach { topic ->
                    SullamBadge(
                        text = topic,
                        containerColor = palette.surface,
                        contentColor = palette.accent,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LanguageNoteBlockView(
    block: ContentBlock,
    onLongPressText: ((String, String) -> Unit)? = null,
) {
    val palette = LocalAppThemePalette.current
    val body = block.note.ifBlank { block.text }
    SullamCard(
        backgroundColor = palette.info.copy(alpha = 0.09f),
        borderColor = palette.info.copy(alpha = 0.35f),
        modifier = if (onLongPressText != null) {
            Modifier.combinedClickable(
                onClick = {},
                onLongClick = { onLongPressText(body, block.title.ifBlank { "لطيفة بيانية" }) },
            )
        } else Modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.Translate, contentDescription = null, tint = palette.info, modifier = Modifier.size(20.dp))
            Text(
                text = block.title.ifBlank { "لطيفة بيانية" },
                style = MaterialTheme.typography.titleSmall,
                color = palette.info,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TafsirExcerptBlockView(
    block: ContentBlock,
    onLongPressText: ((String, String) -> Unit)? = null,
) {
    val palette = LocalAppThemePalette.current
    val scale = LocalQuranFontScale.current
    val refLabel = listOf(block.scholar, block.sourceBook.ifBlank { block.source })
        .filter { it.isNotBlank() }
        .joinToString(" • ")
    SullamCard(
        backgroundColor = palette.surfaceHigh.copy(alpha = 0.65f),
        borderColor = palette.border,
        modifier = if (onLongPressText != null) {
            Modifier.combinedClickable(
                onClick = {},
                onLongClick = { onLongPressText(block.text, refLabel.ifBlank { "مقتطف تفسيري" }) },
            )
        } else Modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
            Text(
                text = refLabel.ifBlank { "مقتطف تفسيري" },
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = block.text,
            style = tafsirBodyTextStyle(scale),
            color = palette.textPrimary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun QuranWordFocusBlockView(
    block: ContentBlock,
    onSaveWordToFlashcard: ((word: String, meaning: String, root: String, ref: String) -> Unit)? = null,
    onLongPressText: ((String, String) -> Unit)? = null,
) {
    val palette = LocalAppThemePalette.current
    val scale = LocalQuranFontScale.current

    // Mode A: Single word card from Juz Amma JSON (`word`, `wordRoot`, `revealedMeaning`, `contextAyah`)
    if (block.word.isNotBlank() && block.focusWords.isEmpty()) {
        val meaningText = block.revealedMeaning.ifBlank { block.tafsirText.ifBlank { block.text } }
        var savedOnce by remember(block.id) { mutableStateOf(false) }

        SullamCard(
            backgroundColor = palette.surface,
            borderColor = palette.accent.copy(alpha = 0.40f),
            cornerRadius = 22.dp,
            modifier = if (onLongPressText != null) {
                Modifier.combinedClickable(
                    onClick = {},
                    onLongClick = {
                        onLongPressText("${block.word} — $meaningText", block.contextAyah.ifBlank { "مفردة قرآنية" })
                    },
                )
            } else Modifier,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SullamBadge(
                        text = block.contextAyah.ifBlank { "مفردة قرآنية" },
                        containerColor = palette.surfaceHigh,
                        contentColor = palette.textSecondary,
                    )
                    if (block.wordRoot.isNotBlank()) {
                        SullamBadge(
                            text = "الجذر: ${block.wordRoot}",
                            containerColor = palette.accent.copy(alpha = 0.12f),
                            contentColor = palette.accent,
                        )
                    }
                }
                if (onSaveWordToFlashcard != null) {
                    IconButton(
                        onClick = {
                            onSaveWordToFlashcard(
                                block.word,
                                meaningText,
                                block.wordRoot,
                                block.contextAyah,
                            )
                            savedOnce = true
                        },
                    ) {
                        Icon(
                            imageVector = if (savedOnce) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                            contentDescription = "حفظ الكلمة في البطاقات التعليمية",
                            tint = if (savedOnce) palette.success else palette.accent,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.warning.copy(alpha = 0.16f),
            ) {
                Text(
                    text = block.word,
                    style = quranWordTextStyle(scale),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
            if (meaningText.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "المعنى في السياق:",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = meaningText,
                    style = tafsirBodyTextStyle(scale),
                    color = palette.textPrimary,
                )
            }
        }
        return
    }

    // Mode B: Verse with interactive selectable focusWords list (Al-Fatiha / Demo pack)
    var selectedWord by remember(block.id) { mutableStateOf<WordFocusEntry?>(block.focusWords.firstOrNull()) }
    var savedWord by remember(block.id) { mutableStateOf<String?>(null) }

    SullamCard(borderColor = palette.accent.copy(alpha = 0.4f), cornerRadius = 22.dp) {
        if (block.arabicText.isNotBlank()) {
            Text(
                text = "﴿ ${block.arabicText} ﴾",
                style = quranVerseTextStyle(scale),
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
        Text(
            text = stringResource(R.string.block_word_focus_hint),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            block.focusWords.forEach { fw ->
                val active = selectedWord?.word == fw.word
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { selectedWord = fw },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) palette.accent else palette.surfaceHigh,
                    border = BorderStroke(1.dp, if (active) palette.accent else palette.border),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = fw.word,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (active) palette.onAccent else palette.textPrimary,
                        )
                    }
                }
            }
        }
        AnimatedVisibility(visible = selectedWord != null) {
            selectedWord?.let { fw ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accent.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fw.word,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = fw.meaning,
                                style = tafsirBodyTextStyle(scale),
                                color = palette.textPrimary,
                            )
                            if (fw.note.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = fw.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                        if (onSaveWordToFlashcard != null) {
                            IconButton(
                                onClick = {
                                    onSaveWordToFlashcard(fw.word, fw.meaning, "", block.surahName)
                                    savedWord = fw.word
                                },
                            ) {
                                Icon(
                                    imageVector = if (savedWord == fw.word) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                                    contentDescription = "حفظ الكلمة في البطاقات التعليمية",
                                    tint = if (savedWord == fw.word) palette.success else palette.accent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuoteBlockView(block: ContentBlock) {
    val palette = LocalAppThemePalette.current
    val scale = LocalQuranFontScale.current
    SullamCard(
        backgroundColor = palette.surfaceHigh.copy(alpha = 0.7f),
        borderColor = palette.border,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                imageVector = Icons.Rounded.FormatQuote,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = block.text,
                    style = tafsirBodyTextStyle(scale),
                    color = palette.textPrimary,
                )
                if (block.source.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "— ${block.source}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun CalloutBlockView(block: ContentBlock) {
    val palette = LocalAppThemePalette.current
    val (accent, icon, defaultTitle) = when (block.variant) {
        "warning" -> Triple(palette.warning, Icons.Rounded.WarningAmber, stringResource(R.string.block_callout_warning))
        "tip" -> Triple(palette.success, Icons.Rounded.Lightbulb, stringResource(R.string.block_callout_tip))
        else -> Triple(palette.info, Icons.Rounded.Info, stringResource(R.string.block_callout_info))
    }

    SullamCard(
        backgroundColor = accent.copy(alpha = 0.10f),
        borderColor = accent.copy(alpha = 0.45f),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(
                text = block.title.ifBlank { defaultTitle },
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = block.text,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
        )
    }
}

@Composable
private fun ReflectionBlockView(
    block: ContentBlock,
    initialText: String,
    onSave: (String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val scale = LocalQuranFontScale.current
    var draft by remember(block.id, initialText) { mutableStateOf(initialText) }
    var savedBanner by remember { mutableStateOf(false) }

    SullamCard(
        backgroundColor = palette.accent.copy(alpha = 0.06f),
        borderColor = palette.accent.copy(alpha = 0.35f),
    ) {
        SullamBadge(
            text = stringResource(R.string.lesson_reflection_badge),
            containerColor = palette.accent.copy(alpha = 0.15f),
            contentColor = palette.accent,
            icon = Icons.Rounded.SelfImprovement,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = block.prompt.ifBlank { block.text },
            style = tafsirBodyTextStyle(scale).copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary,
        )
        if (block.subtext.isNotBlank() || block.guidance.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = block.guidance.ifBlank { block.subtext },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.lesson_reflection_note),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it; savedBanner = false },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            shape = RoundedCornerShape(14.dp),
            placeholder = {
                Text(stringResource(R.string.lesson_reflection_placeholder), color = palette.textSecondary)
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.border,
                focusedContainerColor = palette.surface,
                unfocusedContainerColor = palette.surface,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
            ),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (savedBanner) {
                Text(
                    text = stringResource(R.string.tafsir_note_saved),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.success,
                )
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }
            SullamSecondaryButton(
                text = stringResource(R.string.action_save),
                onClick = { onSave(draft); savedBanner = true },
            )
        }
    }
}

@Composable
private fun SummaryBlockView(block: ContentBlock) {
    val palette = LocalAppThemePalette.current
    SullamCard(
        backgroundColor = palette.success.copy(alpha = 0.08f),
        borderColor = palette.success.copy(alpha = 0.4f),
    ) {
        Text(
            text = block.title.ifBlank { stringResource(R.string.block_summary_title) },
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        block.bullets.forEach { bullet ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.padding(vertical = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = palette.success,
                    modifier = Modifier.padding(top = 2.dp).size(18.dp),
                )
                Text(
                    text = bullet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun DividerBlockView() {
    val palette = LocalAppThemePalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = palette.border)
        IslamicStarMotif(color = palette.accent.copy(alpha = 0.45f), modifier = Modifier.size(16.dp))
        HorizontalDivider(modifier = Modifier.weight(1f), color = palette.border)
    }
}

@Composable
private fun UnsupportedBlockCard(block: ContentBlock) {
    val palette = LocalAppThemePalette.current
    SullamCard(
        backgroundColor = palette.warning.copy(alpha = 0.10f),
        borderColor = palette.warning.copy(alpha = 0.5f),
    ) {
        Text(
            text = stringResource(R.string.block_unsupported_title),
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = block.fallbackText.ifBlank { stringResource(R.string.block_unsupported_body, block.type) },
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )
    }
}
