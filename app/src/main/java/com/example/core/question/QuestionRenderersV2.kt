package com.example.core.question

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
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
import com.example.core.designsystem.components.SullamBadge
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.components.SullamPrimaryButton
import com.example.core.designsystem.components.SullamSecondaryButton
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.LocalQuranFontScale
import com.example.core.designsystem.theme.NotoNaskhArabicFontFamily
import com.example.core.designsystem.theme.onColorFor
import com.example.core.designsystem.theme.tafsirBodyTextStyle
import com.example.core.model.QuestionDefinition

@Composable
fun OrderingRenderer(
    question: QuestionDefinition,
    response: QuestionResponse,
    enabled: Boolean,
    onResponseChange: (QuestionResponse) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val initialShuffled = remember(question.id) {
        val src = question.orderingItems
        if (src.size <= 1) src else src.reversed().let {
            if (it == src) src.shuffled() else it
        }
    }
    val currentList = (response as? QuestionResponse.OrderedList)?.items ?: initialShuffled
    val initialized = response is QuestionResponse.OrderedList

    // Keep state synced on first interaction
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.q_ordering_instruction),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.weight(1f),
            )
            if (!initialized && enabled && currentList.isNotEmpty()) {
                TextButton(
                    onClick = { onResponseChange(QuestionResponse.OrderedList(currentList)) },
                ) {
                    Text(stringResource(R.string.action_confirm), color = palette.accent)
                }
            }
        }

        currentList.forEachIndexed { index, item ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier.size(30.dp),
                        shape = CircleShape,
                        color = palette.accent.copy(alpha = 0.14f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = item,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (enabled) {
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    val next = currentList.toMutableList()
                                    val tmp = next[index - 1]
                                    next[index - 1] = next[index]
                                    next[index] = tmp
                                    onResponseChange(QuestionResponse.OrderedList(next))
                                }
                            },
                            enabled = index > 0,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "تحريك للأعلى",
                                tint = if (index > 0) palette.accent else palette.textSecondary.copy(alpha = 0.4f),
                            )
                        }
                        IconButton(
                            onClick = {
                                if (index < currentList.lastIndex) {
                                    val next = currentList.toMutableList()
                                    val tmp = next[index + 1]
                                    next[index + 1] = next[index]
                                    next[index] = tmp
                                    onResponseChange(QuestionResponse.OrderedList(next))
                                }
                            },
                            enabled = index < currentList.lastIndex,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = "تحريك للأسفل",
                                tint = if (index < currentList.lastIndex) palette.accent else palette.textSecondary.copy(alpha = 0.4f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordBankRenderer(
    question: QuestionDefinition,
    response: QuestionResponse,
    enabled: Boolean,
    onResponseChange: (QuestionResponse) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val fontScale = LocalQuranFontScale.current
    val selected = (response as? QuestionResponse.WordBankAnswer)?.selectedWords ?: emptyList()
    val blankCount = question.blankAnswers.size.coerceAtLeast(
        Regex("\\{\\{\\d+}}").findAll(question.template).count().coerceAtLeast(1)
    )
    val availableBank = remember(question.id) { question.wordBank.shuffled() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = stringResource(R.string.q_word_bank_instruction),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )

        // Template card with live slots
        SullamCard(
            backgroundColor = palette.surfaceHigh,
            borderColor = palette.border,
        ) {
            val parts = question.template.split(Regex("\\{\\{\\d+}}"))
            val displayText = buildString {
                parts.forEachIndexed { idx, part ->
                    append(part)
                    if (idx < blankCount) {
                        val filled = selected.getOrNull(idx)
                        append(if (filled != null) " 【 $filled 】 " else "  ________  ")
                    }
                }
            }
            Text(
                text = displayText,
                style = tafsirBodyTextStyle(fontScale),
                color = palette.textPrimary,
                textAlign = TextAlign.Start,
            )
        }

        // Selected pills (tap to remove)
        if (selected.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                selected.forEachIndexed { idx, word ->
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = enabled) {
                                val next = selected.toMutableList().apply { removeAt(idx) }
                                onResponseChange(QuestionResponse.WordBankAnswer(next))
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = palette.accent,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = word,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onAccent,
                            )
                            if (enabled) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "إزالة",
                                    tint = palette.onAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Word bank pool
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            availableBank.forEach { word ->
                val alreadyUsed = selected.count { it == word } >= availableBank.count { it == word }
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = enabled && !alreadyUsed && selected.size < blankCount) {
                            onResponseChange(QuestionResponse.WordBankAnswer(selected + word))
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = if (alreadyUsed) palette.surfaceHigh else palette.surface,
                    border = BorderStroke(1.dp, if (alreadyUsed) palette.border.copy(alpha = 0.4f) else palette.border),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = word,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (alreadyUsed) palette.textSecondary.copy(alpha = 0.5f) else palette.textPrimary,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategorizationRenderer(
    question: QuestionDefinition,
    response: QuestionResponse,
    enabled: Boolean,
    onResponseChange: (QuestionResponse) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val assigned = (response as? QuestionResponse.CategorizedAnswer)?.itemToCategory ?: emptyMap()
    var activeItemId by remember(question.id) { mutableStateOf<String?>(null) }
    val items = remember(question.id) { question.categoryItems.shuffled() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.q_categorize_instruction),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )

        // Unassigned items pool
        val unassigned = items.filter { it.id !in assigned }
        if (unassigned.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                unassigned.forEach { item ->
                    val isSelected = activeItemId == item.id
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = enabled) {
                                activeItemId = if (isSelected) null else item.id
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) palette.accent else palette.surface,
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) palette.accent else palette.border),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) palette.onAccent else palette.textPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Category buckets
        question.categories.forEach { cat ->
            val catItems = items.filter { assigned[it.id] == cat }
            val canReceive = enabled && activeItemId != null
            SullamCard(
                onClick = if (canReceive) {
                    {
                        val idToAdd = activeItemId
                        if (idToAdd != null) {
                            onResponseChange(QuestionResponse.CategorizedAnswer(assigned + (idToAdd to cat)))
                            activeItemId = null
                        }
                    }
                } else null,
                backgroundColor = if (canReceive) palette.accent.copy(alpha = 0.08f) else palette.surfaceHigh,
                borderColor = if (canReceive) palette.accent else palette.border,
                contentPadding = PaddingValues(12.dp),
            ) {
                Text(
                    text = cat,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (catItems.isEmpty()) {
                    Text(
                        text = if (canReceive) "اضغط هنا لوضع العنصر" else "لا توجد عناصر بعد",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        catItems.forEach { ci ->
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = enabled) {
                                        onResponseChange(QuestionResponse.CategorizedAnswer(assigned - ci.id))
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(ci.text, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                    if (enabled) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "إزالة",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShortAnswerRenderer(
    question: QuestionDefinition,
    response: QuestionResponse,
    enabled: Boolean,
    onResponseChange: (QuestionResponse) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val text = (response as? QuestionResponse.TextAnswer)?.text ?: ""

    OutlinedTextField(
        value = text,
        onValueChange = { onResponseChange(QuestionResponse.TextAnswer(it)) },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        minLines = if (question.type.contains("short")) 2 else 1,
        maxLines = 4,
        shape = RoundedCornerShape(14.dp),
        placeholder = {
            Text(
                text = stringResource(R.string.q_short_answer_placeholder),
                color = palette.textSecondary,
            )
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.border,
            focusedContainerColor = palette.surface,
            unfocusedContainerColor = palette.surface,
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.accent,
        ),
    )
}

@Composable
fun FlashcardAndRecallRenderer(
    question: QuestionDefinition,
    response: QuestionResponse,
    enabled: Boolean,
    isRecall: Boolean,
    onSelfAssess: (Boolean, String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val fontScale = LocalQuranFontScale.current
    var revealed by remember(question.id) { mutableStateOf(response is QuestionResponse.SelfAssessment) }
    var recallDraft by remember(question.id) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isRecall) {
            OutlinedTextField(
                value = recallDraft,
                onValueChange = { recallDraft = it },
                enabled = enabled && !revealed,
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                placeholder = { Text(stringResource(R.string.q_recall_prompt), color = palette.textSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                ),
            )
        }

        SullamCard(
            onClick = if (!revealed) { { revealed = true } } else null,
            backgroundColor = if (revealed) palette.accent.copy(alpha = 0.08f) else palette.surfaceHigh,
            borderColor = if (revealed) palette.accent else palette.border,
            contentPadding = PaddingValues(20.dp),
        ) {
            if (!revealed) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.q_flashcard_front),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    SullamPrimaryButton(
                        text = stringResource(R.string.action_reveal),
                        onClick = { revealed = true },
                    )
                }
            } else {
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn() + expandVertically(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        SullamBadge(
                            text = "الإجابة الصحيحة",
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = question.correctAnswer.ifBlank { question.explanation },
                            style = tafsirBodyTextStyle(fontScale).copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        if (revealed && enabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SullamSecondaryButton(
                    text = stringResource(R.string.q_flashcard_didnt),
                    onClick = { onSelfAssess(false, recallDraft) },
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Refresh,
                )
                SullamPrimaryButton(
                    text = stringResource(R.string.q_flashcard_knew),
                    onClick = { onSelfAssess(true, recallDraft) },
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.CheckCircle,
                    containerColor = palette.success,
                )
            }
        }
    }
}

@Composable
fun AudioChoicePromptCard(
    label: String,
    isOnline: Boolean,
    audioUrl: String,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    SullamCard(
        backgroundColor = palette.surfaceHigh,
        borderColor = palette.accent.copy(alpha = 0.4f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = audioUrl.isNotBlank() && isOnline, onClick = onTogglePlay),
                shape = CircleShape,
                color = if (audioUrl.isNotBlank() && isOnline) palette.accent else palette.border,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.Headphones,
                        contentDescription = if (isPlaying) stringResource(R.string.q_audio_stop) else stringResource(R.string.q_audio_play),
                        tint = onColorFor(if (audioUrl.isNotBlank() && isOnline) palette.accent else palette.border),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label.ifBlank { stringResource(R.string.q_audio_play_prompt) },
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = NotoNaskhArabicFontFamily),
                    color = palette.textPrimary,
                )
                if (audioUrl.isBlank() || !isOnline) {
                    Text(
                        text = stringResource(R.string.block_audio_demo_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
        }
    }
}
