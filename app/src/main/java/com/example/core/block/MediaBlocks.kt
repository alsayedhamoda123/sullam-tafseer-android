package com.example.core.block

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.core.designsystem.components.SullamBadge
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.components.SullamSecondaryButton
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.onColorFor
import com.example.core.model.ContentBlock

@Composable
fun AudioBlockView(
    block: ContentBlock,
    isOnline: Boolean,
) {
    val palette = LocalAppThemePalette.current
    var showTranscript by remember(block.id) { mutableStateOf(false) }
    var isPlaying by remember(block.id) { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(block.id) {
        onDispose {
            runCatching {
                player?.stop()
                player?.release()
            }
            player = null
        }
    }

    val canStream = block.audioUrl.isNotBlank() && isOnline

    SullamCard(backgroundColor = palette.surfaceHigh) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canStream) {
                        if (isPlaying) {
                            runCatching { player?.stop(); player?.release() }
                            player = null
                            isPlaying = false
                        } else {
                            runCatching {
                                val mp = MediaPlayer().apply {
                                    setDataSource(block.audioUrl)
                                    setOnPreparedListener { it.start(); isPlaying = true }
                                    setOnCompletionListener { isPlaying = false }
                                    setOnErrorListener { _, _, _ -> isPlaying = false; true }
                                    prepareAsync()
                                }
                                player = mp
                            }.onFailure { isPlaying = false }
                        }
                    },
                shape = CircleShape,
                color = if (canStream) palette.accent else palette.border,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.Headphones,
                        contentDescription = if (isPlaying) stringResource(R.string.q_audio_stop) else stringResource(R.string.q_audio_play),
                        tint = onColorFor(if (canStream) palette.accent else palette.border),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = block.title.ifBlank { "مقطع تلاوة صوتية" },
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                )
                Text(
                    text = if (canStream) "اضغط للاستماع (بدون تشغيل تلقائي)"
                    else stringResource(R.string.block_audio_demo_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        }
        if (block.transcript.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = { showTranscript = !showTranscript },
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(
                    text = stringResource(R.string.block_audio_transcript),
                    color = palette.accent,
                    style = MaterialTheme.typography.labelLarge,
                )
                Icon(
                    imageVector = if (showTranscript) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = palette.accent,
                )
            }
            AnimatedVisibility(visible = showTranscript) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                ) {
                    Text(
                        text = block.transcript,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun YoutubeFacadeBlockView(
    block: ContentBlock,
    isOnline: Boolean,
) {
    val palette = LocalAppThemePalette.current
    val context = LocalContext.current

    SullamCard(backgroundColor = palette.surfaceHigh) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (isOnline) palette.accent else palette.border,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isOnline) Icons.Rounded.PlayArrow else Icons.Rounded.WifiOff,
                        contentDescription = stringResource(R.string.block_youtube_label),
                        tint = onColorFor(if (isOnline) palette.accent else palette.border),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                SullamBadge(
                    text = stringResource(R.string.block_youtube_label),
                    containerColor = palette.info.copy(alpha = 0.14f),
                    contentColor = palette.info,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = block.title.ifBlank { "مادة مرئية تعليمية" },
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                )
                if (!isOnline) {
                    Text(
                        text = stringResource(R.string.block_offline_media),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.warning,
                    )
                } else if (block.youtubeVideoId.isBlank()) {
                    Text(
                        text = "لا يتضمن هذا الدرس التجريبي رابط فيديو خارجياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
        }
        if (isOnline && block.youtubeVideoId.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            SullamSecondaryButton(
                text = stringResource(R.string.action_open_external),
                onClick = {
                    val uri = Uri.parse("https://www.youtube.com/watch?v=${block.youtubeVideoId}")
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                },
                icon = Icons.Rounded.OpenInNew,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun ImageBlockView(
    block: ContentBlock,
    isOnline: Boolean,
) {
    val palette = LocalAppThemePalette.current
    var zoomOpen by remember { mutableStateOf(false) }

    SullamCard(contentPadding = PaddingValues(12.dp)) {
        if (!isOnline && block.imageUrl.startsWith("http")) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceHigh, RoundedCornerShape(12.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = palette.textSecondary)
                Text(
                    text = block.altText.ifBlank { stringResource(R.string.block_offline_media) },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        } else {
            AsyncImage(
                model = block.imageUrl,
                contentDescription = block.altText.ifBlank { block.caption },
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 260.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { zoomOpen = true },
            )
        }
        if (block.caption.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = block.caption,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (zoomOpen) {
        Dialog(onDismissRequest = { zoomOpen = false }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    AsyncImage(
                        model = block.imageUrl,
                        contentDescription = block.altText,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    if (block.caption.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            block.caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TableBlockView(block: ContentBlock) {
    val palette = LocalAppThemePalette.current
    SullamCard(contentPadding = PaddingValues(12.dp)) {
        if (block.title.isNotBlank()) {
            Text(
                text = block.title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            if (block.tableHeaders.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .background(palette.accent.copy(alpha = 0.14f), RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                ) {
                    block.tableHeaders.forEach { header ->
                        Text(
                            text = header,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(120.dp).padding(horizontal = 6.dp),
                        )
                    }
                }
            }
            block.tableRows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .background(if (idx % 2 == 0) palette.surface else palette.surfaceHigh.copy(alpha = 0.55f))
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                ) {
                    row.forEach { cell ->
                        Text(
                            text = cell,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.width(120.dp).padding(horizontal = 6.dp),
                        )
                    }
                }
                if (idx < block.tableRows.lastIndex) {
                    HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
fun ComparisonBlockView(block: ContentBlock) {
    val palette = LocalAppThemePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (block.title.isNotBlank()) {
            Text(
                text = block.title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SullamCard(
                modifier = Modifier.weight(1f),
                backgroundColor = palette.accent.copy(alpha = 0.08f),
                borderColor = palette.accent.copy(alpha = 0.4f),
                contentPadding = PaddingValues(12.dp),
            ) {
                Text(
                    text = block.leftLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                block.leftItems.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            SullamCard(
                modifier = Modifier.weight(1f),
                backgroundColor = palette.info.copy(alpha = 0.08f),
                borderColor = palette.info.copy(alpha = 0.4f),
                contentPadding = PaddingValues(12.dp),
            ) {
                Text(
                    text = block.rightLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.info,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                block.rightItems.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}
