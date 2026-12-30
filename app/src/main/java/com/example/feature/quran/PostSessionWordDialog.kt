package com.example.feature.quran

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.QuranFontScale
import com.example.core.designsystem.theme.UthmanicQuranFontFamily
import com.example.core.designsystem.theme.tafsirBodyTextStyle
import com.example.core.quran.PostSessionWordCandidate

/**
 * Post-session single card («معنى جديد»):
 * Shown once at the end of any learning/review/word-lesson session with:
 * - «تم»
 * - «احفظها»
 * - «افتح التفسير»
 * - «تخطي»
 * Backed by persisted `seen_words` + `lastShownSessionKey` so it never repeats
 * words until the pool is exhausted and never re-shows on screen rotation!
 */
@Composable
fun PostSessionWordDialog(
    word: PostSessionWordCandidate,
    fontScale: QuranFontScale,
    onDone: () -> Unit,
    onSave: () -> Unit,
    onOpenTafsir: (surah: Int, ayah: Int) -> Unit,
    onSkip: () -> Unit,
) {
    val palette = LocalAppThemePalette.current

    Dialog(onDismissRequest = onSkip) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("post_session_word_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.accent.copy(alpha = 0.14f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "معنى جديد",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent,
                        )
                    }
                }

                Text(
                    text = word.wordText,
                    fontFamily = UthmanicQuranFontFamily,
                    fontSize = (38f * fontScale.multiplier).sp,
                    lineHeight = (62f * fontScale.multiplier).sp,
                    color = palette.accent,
                    textAlign = TextAlign.Center,
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.background,
                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = word.ayahText,
                            fontFamily = UthmanicQuranFontFamily,
                            fontSize = (18f * fontScale.multiplier).sp,
                            lineHeight = (34f * fontScale.multiplier).sp,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "سورة ${word.surahName} — الآية ${word.ayah}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                    }
                }

                Text(
                    text = word.meaning,
                    style = tafsirBodyTextStyle(fontScale),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "المصدر: ${word.meaningSource}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onDone,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("post_session_done_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تم")
                    }

                    OutlinedButton(
                        onClick = onSave,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("post_session_save_btn"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("احفظها")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { onOpenTafsir(word.surah, word.ayah) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("post_session_open_tafsir_btn"),
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("افتح التفسير")
                    }
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("post_session_skip_btn"),
                    ) {
                        Text("تخطي", color = palette.textSecondary)
                    }
                }
            }
        }
    }
}
