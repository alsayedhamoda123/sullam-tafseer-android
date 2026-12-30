package com.example.feature.quran

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.QuranFontScale
import com.example.core.designsystem.theme.UthmanicQuranFontFamily
import com.example.core.designsystem.theme.tafsirBodyTextStyle
import com.example.core.quran.QuranRepository
import com.example.core.quran.WordDetailData

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordDetailScreen(
    wordId: String,
    defaultTafsirId: String,
    fontScale: QuranFontScale,
    quranViewModel: QuranViewModel,
    onBack: () -> Unit,
    onOpenWord: (String) -> Unit,
    onOpenAyahTafsir: (surah: Int, ayah: Int) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalAppThemePalette.current
    var detail by remember(wordId) { mutableStateOf<WordDetailData?>(null) }
    var loading by remember(wordId) { mutableStateOf(true) }

    LaunchedEffect(wordId, defaultTafsirId) {
        loading = true
        detail = quranViewModel.loadWordDetail(wordId, defaultTafsirId)
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top Bar
        Surface(
            color = palette.surface,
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
                    modifier = Modifier.testTag("word_detail_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "رجوع",
                        tint = palette.textPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "معنى الكلمة",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = detail?.let { "سورة ${it.surahName} · آية ${it.word.ayah} · موضع ${it.word.wordPosition}" }
                            ?: wordId,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
            }
        }

        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent)
            }
            return@Column
        }

        val data = detail
        if (data == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = QuranRepository.UNAVAILABLE_LABEL,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textSecondary,
                )
            }
            return@Column
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Featured Word Card (clean background, Amiri Quran)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = data.word.wordText,
                        fontFamily = UthmanicQuranFontFamily,
                        fontSize = (42f * fontScale.multiplier).sp,
                        lineHeight = (68f * fontScale.multiplier).sp,
                        color = palette.accent,
                        textAlign = TextAlign.Center,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accent.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = "المعرّف الثابت: ${data.word.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Ayah Context with Target Word Highlighted
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "الكلمة في سياق الآية",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        data.ayahWords.forEach { w ->
                            val isTarget = w.id == data.word.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isTarget) palette.accent.copy(alpha = 0.22f) else palette.surface.copy(alpha = 0f),
                                border = if (isTarget) BorderStroke(1.dp, palette.accent) else null,
                            ) {
                                Text(
                                    text = w.wordText,
                                    fontFamily = UthmanicQuranFontFamily,
                                    fontSize = (22f * fontScale.multiplier).sp,
                                    lineHeight = (40f * fontScale.multiplier).sp,
                                    color = if (isTarget) palette.accent else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = if (isTarget) 8.dp else 2.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Meaning Card (strictly verbatim — never invented!)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "المعنى في المصدر",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold,
                    )

                    if (data.word.hasSourceMeaning) {
                        Text(
                            text = data.word.meaning.orEmpty(),
                            style = tafsirBodyTextStyle(fontScale),
                            color = palette.textPrimary,
                        )
                        if (!data.word.meaningPhrase.isNullOrBlank() && data.word.meaningPhrase != data.word.wordText) {
                            Text(
                                text = "المدخل في المصدر: ${data.word.meaningPhrase}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                        }
                        Text(
                            text = "المصدر: ${data.word.meaningSource ?: "السراج في بيان غريب القرآن"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = { quranViewModel.saveWordToFlashcard(data.word, data.surahName) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("save_word_flashcard_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("احفظها في البطاقات التعليمية")
                        }
                    } else {
                        // Exact required message when uncovered by gharib source
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.accent.copy(alpha = 0.08f),
                        ) {
                            Text(
                                text = QuranRepository.NO_SINGLE_WORD_MEANING,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                        if (!data.ayahTafsirFallback.isNullOrBlank()) {
                            Text(
                                text = "تفسير الآية الكاملة (${data.ayahTafsirSourceName ?: "التفسير الميسّر"}):",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent,
                            )
                            Text(
                                text = data.ayahTafsirFallback,
                                style = tafsirBodyTextStyle(fontScale),
                                color = palette.textPrimary,
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { onOpenAyahTafsir(data.word.surah, data.word.ayah) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("افتح تفسير الآية الكاملة")
            }
        }

        // Previous / Next Word Bar
        Surface(
            color = palette.surface,
            border = BorderStroke(0.5.dp, palette.border.copy(alpha = 0.6f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { data.previousWord?.let { onOpenWord(it.id) } },
                    enabled = data.previousWord != null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("prev_word_btn"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = data.previousWord?.wordText ?: "السابقة",
                        fontFamily = UthmanicQuranFontFamily,
                        fontSize = 16.sp,
                        maxLines = 1,
                    )
                }
                OutlinedButton(
                    onClick = { data.nextWord?.let { onOpenWord(it.id) } },
                    enabled = data.nextWord != null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("next_word_btn"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        text = data.nextWord?.wordText ?: "التالية",
                        fontFamily = UthmanicQuranFontFamily,
                        fontSize = 16.sp,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
