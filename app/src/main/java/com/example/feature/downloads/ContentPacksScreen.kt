package com.example.feature.downloads

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.components.SullamBadge
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.components.SullamPrimaryButton
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.SullamSpacing
import com.example.core.model.ContentPackInfo
import com.example.core.model.ImportPreviewResult

@Composable
fun ContentPacksScreen(
    packs: List<ContentPackInfo>,
    importPreview: ImportPreviewResult?,
    importBusy: Boolean,
    onBack: () -> Unit,
    onPickPackFile: (android.net.Uri, String) -> Unit,
    onConfirmImport: (ImportPreviewResult.Valid) -> Unit,
    onDismissPreview: () -> Unit,
    onDeletePack: (String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val context = LocalContext.current
    var packPendingDelete by remember { mutableStateOf<ContentPackInfo?>(null) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            var displayName = "package.sullam"
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && c.moveToFirst()) {
                        displayName = c.getString(idx) ?: displayName
                    }
                }
            }
            onPickPackFile(uri, displayName)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(palette.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = SullamSpacing.maxReadingWidth),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = palette.textPrimary,
                        )
                    }
                    Text(
                        text = stringResource(R.string.packs_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                }
            }

            item {
                SullamCard(
                    backgroundColor = palette.accent.copy(alpha = 0.08f),
                    borderColor = palette.accent.copy(alpha = 0.4f),
                ) {
                    Text(
                        text = stringResource(R.string.packs_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SullamPrimaryButton(
                        text = stringResource(R.string.packs_import_button),
                        icon = Icons.Rounded.AddCircleOutline,
                        enabled = !importBusy,
                        onClick = {
                            openDocLauncher.launch(arrayOf("application/json", "application/zip", "application/octet-stream", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (importBusy) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = palette.accent, strokeWidth = 2.dp)
                            Text(stringResource(R.string.packs_validate_title), style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.packs_installed_header),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }

            items(packs, key = { it.packId }) { pack ->
                SullamCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = palette.accent.copy(alpha = 0.14f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = palette.accent)
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = pack.title.resolve(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                SullamBadge(
                                    text = stringResource(
                                        if (pack.isBuiltIn) R.string.packs_builtin_badge else R.string.packs_imported_badge
                                    ),
                                    containerColor = palette.surfaceHigh,
                                    contentColor = palette.accent,
                                )
                            }
                            if (pack.description.resolve().isNotBlank()) {
                                Text(
                                    text = pack.description.resolve(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                            Text(
                                text = "${stringResource(R.string.packs_version, pack.version)} · ${stringResource(R.string.packs_schema, pack.schemaVersion)} · ${pack.courseCount} كورسات · ${pack.lessonCount} دروس",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                        }
                        if (!pack.isBuiltIn) {
                            IconButton(onClick = { packPendingDelete = pack }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = palette.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Validation & Preview Dialog
    when (importPreview) {
        is ImportPreviewResult.Valid -> {
            val p = importPreview.pack.packInfo
            AlertDialog(
                onDismissRequest = onDismissPreview,
                containerColor = palette.surface,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.success)
                        Text(stringResource(R.string.packs_preview_title), color = palette.textPrimary)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(p.title.resolve(), style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                        Text("الإصدار: ${p.version} (العقد ${p.schemaVersion})", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        Text("المحتوى: ${p.courseCount} كورسات · ${p.unitCount} وحدات · ${p.lessonCount} دروس", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        if (importPreview.isUpdate) {
                            Text(
                                "تحديث للحزمة المثبّتة (${importPreview.existingVersion} ← ${p.version})",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.info,
                            )
                        }
                        if (importPreview.pack.warnings.isNotEmpty()) {
                            Text(
                                "تحذيرات غير حاجزة (${importPreview.pack.warnings.size}): ستُعرض العناصر غير المعروفة بأمان.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.warning,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { onConfirmImport(importPreview) }) {
                        Text(stringResource(R.string.packs_install_confirm), color = palette.accent, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissPreview) {
                        Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
                    }
                },
            )
        }

        is ImportPreviewResult.Invalid -> {
            AlertDialog(
                onDismissRequest = onDismissPreview,
                containerColor = palette.surface,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = palette.error)
                        Text(stringResource(R.string.packs_install_error), color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        importPreview.errors.take(5).forEach { issue ->
                            Text("• ${issue.path}: ${issue.message}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDismissPreview) {
                        Text(stringResource(R.string.action_close), color = palette.accent)
                    }
                },
            )
        }

        null -> Unit
    }

    val toDelete = packPendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { packPendingDelete = null },
            containerColor = palette.surface,
            title = { Text(stringResource(R.string.packs_delete_confirm_title), color = palette.textPrimary) },
            text = { Text(stringResource(R.string.packs_delete_confirm_body), color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePack(toDelete.packId)
                    packPendingDelete = null
                }) {
                    Text(stringResource(R.string.action_delete), color = palette.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { packPendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
                }
            },
        )
    }
}
