package com.example.feature.search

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.UthmanicQuranFontFamily
import com.example.core.quran.QuranSearchHit
import com.example.core.quran.QuranSearchScope

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuranSearchScreen(
    query: String,
    scope: QuranSearchScope,
    results: List<QuranSearchHit>,
    isSearching: Boolean,
    showOrnamentation: Boolean,
    onQueryChange: (String) -> Unit,
    onScopeChange: (QuranSearchScope) -> Unit,
    onOpenAyah: (surah: Int, ayah: Int) -> Unit,
    onOpenWord: (wordId: String) -> Unit,
) {
    val palette = LocalAppThemePalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "البحث",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary,
            )
            Text(
                text = "بحث فوري بدون تشكيل في الآيات والكلمات والتفاسير المدمجة والمنزّلة",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )

            if (showOrnamentation) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(palette.border.copy(alpha = 0.8f)))
                    Text(" ✦ ", color = palette.accent.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(palette.border.copy(alpha = 0.8f)))
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quran_search_input"),
                placeholder = { Text("مثال: الصمد، كفوا، رحمة، السماء…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.accent) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                ),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuranSearchScope.entries.forEach { s ->
                    FilterChip(
                        selected = scope == s,
                        onClick = { onScopeChange(s) },
                        modifier = Modifier.testTag("search_scope_${s.name.lowercase()}"),
                        label = { Text(s.labelAr, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent,
                            selectedLabelColor = palette.onAccent,
                        ),
                    )
                }
            }
        }

        when {
            query.trim().length < 2 -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "كلمات مقترحة للتجربة",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("الصمد", "كفوا", "رحمة", "الصراط", "الفلق", "الضحى").forEach { suggestion ->
                            AssistChip(
                                onClick = { onQueryChange(suggestion) },
                                label = { Text(suggestion) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "تلميح: لا تحتاج لكتابة التشكيل أو الهمزات؛ سيجد البحث الآية والكلمة تلقائياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }

            isSearching -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = palette.accent)
                }
            }

            results.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "لا توجد نتائج مطابقة لـ «$query» في ${scope.labelAr}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary,
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "results_count") {
                        Text(
                            text = "${results.size} نتيجة",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent,
                        )
                    }
                    items(results, key = { it.id }) { hit ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    if (hit.wordId != null) onOpenWord(hit.wordId)
                                    else onOpenAyah(hit.surah, hit.ayah)
                                }
                                .testTag("search_hit_${hit.id}"),
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = hit.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (!hit.sourceName.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = hit.sourceName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Text(
                                    text = hit.snippet,
                                    fontFamily = if (hit.scope == QuranSearchScope.AYAHS) UthmanicQuranFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                    fontSize = if (hit.scope == QuranSearchScope.AYAHS) 20.sp else 14.sp,
                                    lineHeight = if (hit.scope == QuranSearchScope.AYAHS) 38.sp else 22.sp,
                                    color = palette.textPrimary,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
