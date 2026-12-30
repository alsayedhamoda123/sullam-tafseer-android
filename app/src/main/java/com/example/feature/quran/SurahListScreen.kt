package com.example.feature.quran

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.common.ArabicNormalizer
import com.example.core.designsystem.components.SullamGradientCard
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.UthmanicQuranFontFamily
import com.example.core.quran.SurahInfo

@Composable
fun SurahListScreen(
    surahs: List<SurahInfo>,
    lastSurah: Int,
    lastAyah: Int,
    showOrnamentation: Boolean,
    onOpenSurah: (surahId: Int, startAyah: Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenTafsirLibrary: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    var filterQuery by remember { mutableStateOf("") }
    var revFilter by remember { mutableStateOf("الكل") }

    val filteredSurahs = remember(surahs, filterQuery, revFilter) {
        val normQ = ArabicNormalizer.normalize(filterQuery)
        surahs.filter { s ->
            val matchesRev = revFilter == "الكل" || s.revelationType == revFilter
            val matchesQ = normQ.isBlank() ||
                ArabicNormalizer.normalize(s.nameAr).contains(normQ) ||
                s.id.toString() == filterQuery.trim()
            matchesRev && matchesQ
        }
    }

    val lastSurahInfo = remember(surahs, lastSurah) {
        surahs.firstOrNull { it.id == lastSurah }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "المصحف والتفسير",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Text(
                    text = "١١٤ سورة · ٦٢٣٦ آية · تصفّح هادئ مع معاني الكلمات",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
            IconButton(
                onClick = onOpenTafsirLibrary,
                modifier = Modifier.testTag("open_tafsir_notes_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = "مكتبة الملاحظات والبطاقات",
                    tint = palette.accent,
                )
            }
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("surah_list_search_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "بحث في القرآن والتفاسير",
                    tint = palette.accent,
                )
            }
        }

        // Subtle Islamic decorative accent rule (never behind ayahs!)
        if (showOrnamentation) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(palette.border.copy(alpha = 0.8f)),
                )
                Text(
                    text = " ✦ ",
                    color = palette.accent.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(palette.border.copy(alpha = 0.8f)),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Resume last reading card
            if (lastSurahInfo != null) {
                item(key = "resume_card") {
                    SullamGradientCard(
                        brush = androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = 0.14f),
                                palette.surface,
                            ),
                        ),
                        onClick = { onOpenSurah(lastSurahInfo.id, lastAyah) },
                        showDecorations = showOrnamentation,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("resume_quran_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                modifier = Modifier.size(46.dp),
                                shape = CircleShape,
                                color = palette.accent.copy(alpha = 0.16f),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "متابعة القراءة من حيث توقفت",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "سورة ${lastSurahInfo.nameAr} — الآية $lastAyah",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "فتح السورة",
                                tint = palette.accent,
                            )
                        }
                    }
                }
            }

            // Quick filter field
            item(key = "filter_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("surah_filter_input"),
                        placeholder = {
                            Text(
                                text = "ابحث باسم السورة أو رقمها (مثال: الكهف أو 18)",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = palette.textSecondary,
                            )
                        },
                        trailingIcon = {
                            if (filterQuery.isNotEmpty()) {
                                IconButton(onClick = { filterQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "مسح البحث",
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedContainerColor = palette.surface,
                            unfocusedContainerColor = palette.surface,
                        ),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("الكل", "مكية", "مدنية").forEach { label ->
                            FilterChip(
                                selected = revFilter == label,
                                onClick = { revFilter = label },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent.copy(alpha = 0.16f),
                                    selectedLabelColor = palette.accent,
                                ),
                            )
                        }
                    }
                }
            }

            items(filteredSurahs, key = { it.id }) { surah ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenSurah(surah.id, 1) }
                        .testTag("surah_item_${surah.id}"),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Surah Number Medallion
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.accent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.28f)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = surah.id.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "سورة ${surah.nameAr}",
                                fontFamily = UthmanicQuranFontFamily,
                                fontSize = 20.sp,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${surah.revelationType} · ${surah.ayahCount} آية",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = "قراءة سورة ${surah.nameAr}",
                            tint = palette.accent.copy(alpha = 0.75f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
