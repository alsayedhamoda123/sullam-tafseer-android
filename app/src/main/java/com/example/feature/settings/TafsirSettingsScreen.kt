package com.example.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.database.DownloadedTafsirPackEntity
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.preferences.UserPreferences
import com.example.core.quran.QuranRepository
import com.example.core.quran.TafsirSourceInfo

/**
 * Full management screen for:
 * 1. Choosing the default tafsir shown under each ayah
 * 2. Reordering tafsir tabs inside the «تفاسير أخرى وتدبر» bottom sheet
 * 3. Hiding / showing tabs
 * 4. Downloading / pausing / resuming / deleting large on-demand tafsir packs via WorkManager
 */
@Composable
fun TafsirSettingsScreen(
    sources: List<TafsirSourceInfo>,
    downloadedPacks: List<DownloadedTafsirPackEntity>,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSetDefault: (String) -> Unit,
    onMoveTab: (sourceId: String, moveUp: Boolean) -> Unit,
    onToggleVisibility: (sourceId: String, visible: Boolean) -> Unit,
    onDownload: (TafsirSourceInfo) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeletePack: (TafsirSourceInfo) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalAppThemePalette.current
    val packMap = remember(downloadedPacks) { downloadedPacks.associateBy { it.sourceId } }

    val orderedIds = remember(preferences.tafsirTabOrderCsv, sources) {
        val known = sources.map { it.id } + QuranRepository.TADABBUR_TAB_ID
        val inPref = preferences.tafsirTabOrder.filter { it in known }
        val rest = known.filter { it !in inPref }
        inPref + rest
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("tafsir_settings_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "رجوع", tint = palette.textPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "التفاسير والتنزيلات",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "اختر التفسير الافتراضي ورتّب التبويبات وأدر تنزيلات الأوفلاين",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "section_hint") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accent.copy(alpha = 0.10f),
                ) {
                    Text(
                        text = "التفاسير المدمجة (الميسّر، المختصر، السراج) تعمل فوراً بدون إنترنت. التفاسير المطوّلة تُنزَّل عند الطلب وتعمل أوفلاين بالكامل بعد تنزيلها.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            itemsIndexed(orderedIds, key = { _, id -> id }) { idx, tabId ->
                val isTadabbur = tabId == QuranRepository.TADABBUR_TAB_ID
                val src = sources.firstOrNull { it.id == tabId }
                val title = if (isTadabbur) "التدبر الشخصي" else (src?.nameAr ?: tabId)
                val subtitle = if (isTadabbur) {
                    "ملاحظاتك الخاصة بكل آية (منفصلة عن التفسير)"
                } else {
                    src?.authorAr.orEmpty()
                }
                val isHidden = tabId in preferences.hiddenTafsirTabs
                val isDefault = preferences.defaultTafsirId == tabId
                val pack = packMap[tabId]
                val isDownloading = pack?.status == "downloading"
                val isDownloaded = pack?.status == "completed"

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    border = BorderStroke(
                        width = if (isDefault) 1.5.dp else 1.dp,
                        color = if (isDefault) palette.accent else palette.border.copy(alpha = 0.7f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (src?.isBundled == true) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = palette.accent.copy(alpha = 0.14f),
                                        ) {
                                            Text(
                                                text = "مدمج",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    } else if (isDownloaded) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = palette.success.copy(alpha = 0.15f),
                                        ) {
                                            Text(
                                                text = "منزّل",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.success,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }

                            IconButton(
                                onClick = { onToggleVisibility(tabId, isHidden) },
                                modifier = Modifier.testTag("toggle_tab_vis_$tabId"),
                            ) {
                                Icon(
                                    imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (isHidden) "إظهار التبويب" else "إخفاء التبويب",
                                    tint = if (isHidden) palette.textSecondary else palette.accent,
                                )
                            }
                            IconButton(
                                onClick = { onMoveTab(tabId, true) },
                                enabled = idx > 0,
                                modifier = Modifier.testTag("move_tab_up_$tabId"),
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "رفع الترتيب")
                            }
                            IconButton(
                                onClick = { onMoveTab(tabId, false) },
                                enabled = idx < orderedIds.lastIndex,
                                modifier = Modifier.testTag("move_tab_down_$tabId"),
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "خفض الترتيب")
                            }
                        }

                        if (!isTadabbur && src != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (src.isBundled || isDownloaded) {
                                    OutlinedButton(
                                        onClick = { onSetDefault(src.id) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isDefault) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isDefault) "الافتراضي" else "تعيين كافتراضي")
                                    }
                                }

                                if (!src.isBundled) {
                                    when {
                                        isDownloading -> {
                                            OutlinedButton(
                                                onClick = { onCancelDownload(src.id) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp),
                                                shape = RoundedCornerShape(12.dp),
                                            ) {
                                                Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("إيقاف (${pack?.progressPercent ?: 0}%)")
                                            }
                                        }

                                        isDownloaded -> {
                                            OutlinedButton(
                                                onClick = { onDeletePack(src) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                shape = RoundedCornerShape(12.dp),
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.error, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("حذف", color = palette.error)
                                            }
                                        }

                                        else -> {
                                            Button(
                                                onClick = { onDownload(src) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("download_tafsir_${src.id}"),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = palette.accent,
                                                    contentColor = palette.onAccent,
                                                ),
                                            ) {
                                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    if (pack?.status == "paused" || pack?.status == "failed")
                                                        "استئناف (${pack.downloadedSurahs}/114)"
                                                    else
                                                        "تنزيل (~${src.approxSizeMb} م.ب)",
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (isDownloading && pack != null) {
                                Spacer(modifier = Modifier.height(2.dp))
                                LinearProgressIndicator(
                                    progress = { pack.progressPercent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = palette.accent,
                                    trackColor = palette.border,
                                )
                                Text(
                                    text = "تم تنزيل ${pack.downloadedSurahs} من ١١٤ سورة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
