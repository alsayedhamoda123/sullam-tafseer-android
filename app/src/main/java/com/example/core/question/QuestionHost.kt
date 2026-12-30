package com.example.core.question

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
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
import com.example.core.designsystem.theme.onColorFor
import com.example.core.designsystem.theme.tafsirBodyTextStyle
import com.example.core.model.QuestionDefinition

fun isQuestionReadyToSubmit(question: QuestionDefinition, response: QuestionResponse): Boolean = when (response) {
    QuestionResponse.Empty -> false
    is QuestionResponse.SingleOption -> response.optionId.isNotBlank()
    is QuestionResponse.MultipleOptions -> response.optionIds.isNotEmpty()
    is QuestionResponse.TextAnswer -> response.text.isNotBlank()
    is QuestionResponse.MatchingAnswer -> response.pairMap.size == question.matchingPairs.size && question.matchingPairs.isNotEmpty()
    is QuestionResponse.OrderedList -> response.items.isNotEmpty()
    is QuestionResponse.WordBankAnswer -> {
        val required = question.blankAnswers.size.coerceAtLeast(1)
        response.selectedWords.size >= required
    }
    is QuestionResponse.CategorizedAnswer -> response.itemToCategory.size == question.categoryItems.size && question.categoryItems.isNotEmpty()
    is QuestionResponse.SelfAssessment -> true
}

/**
 * Unified Question Host for all 15+ V1 & V2 question types.
 * Keeps header, prompt, media, hint, feedback, and primary action consistent across the entire app.
 */
@Composable
fun QuestionHost(
    question: QuestionDefinition,
    response: QuestionResponse,
    evaluation: EvaluationResult?,
    isOnline: Boolean,
    showHintInitial: Boolean = false,
    showInlineActions: Boolean = true,
    onResponseChange: (QuestionResponse) -> Unit,
    onSubmit: (QuestionResponse, Boolean) -> Unit,
    onRetry: () -> Unit,
    onOpenRemediation: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppThemePalette.current
    val fontScale = LocalQuranFontScale.current
    var showHint by remember(question.id) { mutableStateOf(showHintInitial) }
    var audioPlaying by remember(question.id) { mutableStateOf(false) }

    val qType = QuestionEvaluatorRegistry.normalizeType(question.type)
    val isSelfAssessed = qType == "flashcard" || qType == "recall"
    val locked = evaluation != null
    val isReadyToSubmit = isQuestionReadyToSubmit(question, response)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Question type pill + points
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SullamBadge(
                text = questionTypeLabel(qType),
                containerColor = palette.surfaceHigh,
                contentColor = palette.accent,
            )
            Text(
                text = "${question.points} XP",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Prompt Area
        Text(
            text = question.prompt,
            style = tafsirBodyTextStyle(fontScale).copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
        )
        if (question.subPrompt.isNotBlank()) {
            Text(
                text = question.subPrompt,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }

        // Audio Area (for audio_choice)
        if (qType == "audio_choice") {
            AudioChoicePromptCard(
                label = question.audioLabel,
                isOnline = isOnline,
                audioUrl = question.audioUrl,
                isPlaying = audioPlaying,
                onTogglePlay = { audioPlaying = !audioPlaying },
            )
        }

        // Interactive Area selected from QuestionRendererRegistry
        when (qType) {
            "single_choice", "audio_choice" -> SingleChoiceRenderer(
                question = question,
                response = response,
                evaluation = evaluation,
                enabled = !locked,
                onSelect = { onResponseChange(QuestionResponse.SingleOption(it)) },
            )

            "true_false" -> TrueFalseRenderer(
                question = question,
                response = response,
                evaluation = evaluation,
                enabled = !locked,
                onSelect = { onResponseChange(QuestionResponse.SingleOption(it)) },
            )

            "multiple_choice" -> MultipleChoiceRenderer(
                question = question,
                response = response,
                enabled = !locked,
                onToggle = { id ->
                    val current = (response as? QuestionResponse.MultipleOptions)?.optionIds ?: emptySet()
                    val next = if (id in current) current - id else current + id
                    onResponseChange(QuestionResponse.MultipleOptions(next))
                },
            )

            "matching" -> MatchingRenderer(
                question = question,
                response = response,
                enabled = !locked,
                onChange = { onResponseChange(QuestionResponse.MatchingAnswer(it)) },
            )

            "ordering" -> OrderingRenderer(
                question = question,
                response = response,
                enabled = !locked,
                onResponseChange = onResponseChange,
            )

            "word_bank", "drag_words" -> WordBankRenderer(
                question = question,
                response = response,
                enabled = !locked,
                onResponseChange = onResponseChange,
            )

            "categorization" -> CategorizationRenderer(
                question = question,
                response = response,
                enabled = !locked,
                onResponseChange = onResponseChange,
            )

            "fill_blank", "short_answer" -> ShortAnswerRenderer(
                question = question,
                response = response,
                enabled = !locked,
                onResponseChange = onResponseChange,
            )

            "flashcard", "recall" -> FlashcardAndRecallRenderer(
                question = question,
                response = response,
                enabled = !locked,
                isRecall = qType == "recall",
                onSelfAssess = { knew, note ->
                    val resp = QuestionResponse.SelfAssessment(knew, note)
                    onResponseChange(resp)
                    onSubmit(resp, showHint)
                },
            )

            else -> UnsupportedQuestionCard(questionType = question.type)
        }

        // Hint Area
        if (question.hint.isNotBlank() && !locked) {
            Column {
                TextButton(
                    onClick = { showHint = !showHint },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = palette.warning,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(if (showHint) R.string.action_hide_hint else R.string.action_show_hint),
                        color = palette.warning,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                AnimatedVisibility(visible = showHint) {
                    SullamCard(
                        backgroundColor = palette.warning.copy(alpha = 0.12f),
                        borderColor = palette.warning.copy(alpha = 0.4f),
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Text(
                            text = question.hint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                        )
                    }
                }
            }
        }

        // Submit button (for non-self-assessed active questions when inline actions enabled)
        if (showInlineActions && !locked && !isSelfAssessed && qType in setOf(
                "single_choice", "audio_choice", "true_false", "multiple_choice",
                "matching", "ordering", "word_bank", "drag_words", "categorization",
                "fill_blank", "short_answer",
            )
        ) {
            SullamPrimaryButton(
                text = stringResource(R.string.action_check),
                enabled = isReadyToSubmit,
                onClick = { onSubmit(response, showHint) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Feedback Area (when inline actions enabled — LessonPlayer renders a pinned bottom sheet instead!)
        if (showInlineActions) {
            AnimatedVisibility(
                visible = evaluation != null,
                enter = fadeIn() + expandVertically(),
            ) {
                if (evaluation != null) {
                    FeedbackCard(
                        result = evaluation,
                        retryAllowed = question.retryAllowed && evaluation.status != EvaluationStatus.CORRECT,
                        linkedLessonId = question.linkedLessonId,
                        onRetry = onRetry,
                        onOpenRemediation = onOpenRemediation,
                    )
                }
            }
        }
    }
}

@Composable
private fun SingleChoiceRenderer(
    question: QuestionDefinition,
    response: QuestionResponse,
    evaluation: EvaluationResult?,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val selectedId = (response as? QuestionResponse.SingleOption)?.optionId
    val options = remember(question.id) {
        if (question.randomizeOptions) question.options.shuffled() else question.options
    }

    val arabicLetters = remember { listOf("أ", "ب", "ج", "د", "هـ", "و") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEachIndexed { idx, opt ->
            val isSelected = selectedId == opt.id
            val isCorrectOpt = opt.isCorrect || opt.id == question.correctAnswer
            val borderColor = when {
                evaluation != null && isCorrectOpt -> palette.success
                evaluation != null && isSelected && !isCorrectOpt -> palette.warning
                isSelected -> palette.accent
                else -> palette.border
            }
            val bgColor = when {
                evaluation != null && isCorrectOpt -> palette.success.copy(alpha = 0.14f)
                evaluation != null && isSelected && !isCorrectOpt -> palette.warning.copy(alpha = 0.12f)
                isSelected -> palette.accent.copy(alpha = 0.10f)
                else -> palette.surface
            }
            val badgeBg = when {
                evaluation != null && isCorrectOpt -> palette.success
                evaluation != null && isSelected && !isCorrectOpt -> palette.warning
                isSelected -> palette.accent
                else -> palette.surfaceHigh
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = enabled) { onSelect(opt.id) },
                shape = RoundedCornerShape(18.dp),
                color = bgColor,
                border = BorderStroke(if (isSelected || (evaluation != null && isCorrectOpt)) 2.dp else 1.dp, borderColor),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(34.dp),
                        shape = CircleShape,
                        color = badgeBg,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                evaluation != null && isCorrectOpt -> Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = onColorFor(badgeBg),
                                    modifier = Modifier.size(20.dp),
                                )
                                evaluation != null && isSelected && !isCorrectOpt -> Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = onColorFor(badgeBg),
                                    modifier = Modifier.size(20.dp),
                                )
                                else -> Text(
                                    text = arabicLetters.getOrElse(idx) { "${idx + 1}" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) onColorFor(badgeBg) else palette.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    Text(
                        text = opt.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TrueFalseRenderer(
    question: QuestionDefinition,
    response: QuestionResponse,
    evaluation: EvaluationResult?,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val selected = (response as? QuestionResponse.SingleOption)?.optionId
    val items = listOf(
        "true" to stringResource(R.string.q_true),
        "false" to stringResource(R.string.q_false),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items.forEach { (id, label) ->
            val isSelected = selected == id
            val isCorrect = question.correctAnswer.equals(id, ignoreCase = true) ||
                question.options.any { it.id == id && it.isCorrect }
            val border = when {
                evaluation != null && isCorrect -> palette.success
                evaluation != null && isSelected && !isCorrect -> palette.error
                isSelected -> palette.accent
                else -> palette.border
            }
            val bg = when {
                evaluation != null && isCorrect -> palette.success.copy(alpha = 0.14f)
                evaluation != null && isSelected && !isCorrect -> palette.error.copy(alpha = 0.12f)
                isSelected -> palette.accent.copy(alpha = 0.12f)
                else -> palette.surface
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = enabled) { onSelect(id) },
                shape = RoundedCornerShape(16.dp),
                color = bg,
                border = BorderStroke(if (isSelected || (evaluation != null && isCorrect)) 2.dp else 1.dp, border),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun MultipleChoiceRenderer(
    question: QuestionDefinition,
    response: QuestionResponse,
    enabled: Boolean,
    onToggle: (String) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val selected = (response as? QuestionResponse.MultipleOptions)?.optionIds ?: emptySet()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.q_select_all),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )
        question.options.forEach { opt ->
            val checked = opt.id in selected
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = enabled) { onToggle(opt.id) },
                shape = RoundedCornerShape(14.dp),
                color = if (checked) palette.accent.copy(alpha = 0.10f) else palette.surface,
                border = BorderStroke(if (checked) 2.dp else 1.dp, if (checked) palette.accent else palette.border),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = if (enabled) { { onToggle(opt.id) } } else null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = palette.accent,
                            checkmarkColor = palette.onAccent,
                            uncheckedColor = palette.textSecondary,
                        ),
                    )
                    Text(
                        text = opt.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchingRenderer(
    question: QuestionDefinition,
    response: QuestionResponse,
    enabled: Boolean,
    onChange: (Map<String, String>) -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val currentMap = (response as? QuestionResponse.MatchingAnswer)?.pairMap ?: emptyMap()
    var activeLeft by remember(question.id) { mutableStateOf<String?>(null) }
    val rightsShuffled = remember(question.id) { question.matchingPairs.map { it.right }.shuffled() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.q_matching_instruction),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.weight(1f),
            )
            if (currentMap.isNotEmpty() && enabled) {
                TextButton(onClick = { onChange(emptyMap()); activeLeft = null }) {
                    Text(stringResource(R.string.q_matching_reset), color = palette.accent)
                }
            }
        }

        val rows = maxOf(question.matchingPairs.size, rightsShuffled.size)
        for (i in 0 until rows) {
            val left = question.matchingPairs.getOrNull(i)?.left
            val right = rightsShuffled.getOrNull(i)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (left != null) {
                    val matched = left in currentMap
                    val isSelected = activeLeft == left
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = enabled) {
                                if (matched) {
                                    onChange(currentMap - left)
                                } else {
                                    activeLeft = if (isSelected) null else left
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            matched -> palette.accent.copy(alpha = 0.14f)
                            isSelected -> palette.accent
                            else -> palette.surface
                        },
                        border = BorderStroke(
                            if (isSelected || matched) 2.dp else 1.dp,
                            if (isSelected || matched) palette.accent else palette.border,
                        ),
                    ) {
                        Box(
                            modifier = Modifier.padding(10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = left,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) palette.onAccent else palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                if (right != null) {
                    val matchedLeft = currentMap.entries.firstOrNull { it.value == right }?.key
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = enabled && (activeLeft != null || matchedLeft != null)) {
                                if (matchedLeft != null) {
                                    onChange(currentMap - matchedLeft)
                                } else if (activeLeft != null) {
                                    onChange(currentMap + (activeLeft!! to right))
                                    activeLeft = null
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (matchedLeft != null) palette.info.copy(alpha = 0.14f) else palette.surfaceHigh,
                        border = BorderStroke(1.dp, if (matchedLeft != null) palette.info else palette.border),
                    ) {
                        Box(
                            modifier = Modifier.padding(10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (matchedLeft != null) "🔗 $right" else right,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedbackCard(
    result: EvaluationResult,
    retryAllowed: Boolean,
    linkedLessonId: String?,
    onRetry: () -> Unit,
    onOpenRemediation: ((String) -> Unit)?,
) {
    val palette = LocalAppThemePalette.current
    val accentColor = when (result.status) {
        EvaluationStatus.CORRECT -> palette.success
        EvaluationStatus.PARTIAL -> palette.warning
        EvaluationStatus.INCORRECT -> palette.error
    }
    val icon = when (result.status) {
        EvaluationStatus.CORRECT -> Icons.Rounded.CheckCircle
        EvaluationStatus.PARTIAL -> Icons.Rounded.Info
        EvaluationStatus.INCORRECT -> Icons.Rounded.ErrorOutline
    }
    val title = when (result.status) {
        EvaluationStatus.CORRECT -> stringResource(R.string.feedback_correct_title)
        EvaluationStatus.PARTIAL -> stringResource(R.string.feedback_partial_title)
        EvaluationStatus.INCORRECT -> stringResource(R.string.feedback_incorrect_title)
    }

    SullamCard(
        backgroundColor = accentColor.copy(alpha = 0.10f),
        borderColor = accentColor,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier.size(30.dp),
                shape = CircleShape,
                color = accentColor,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = onColorFor(accentColor),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = result.message,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
        )
        if (result.explanation.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${stringResource(R.string.feedback_explanation_label)}: ${result.explanation}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
        }
        if (retryAllowed || (linkedLessonId != null && onOpenRemediation != null)) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (retryAllowed) {
                    SullamSecondaryButton(
                        text = stringResource(R.string.action_retry),
                        onClick = onRetry,
                        icon = Icons.Rounded.Refresh,
                    )
                }
                if (linkedLessonId != null && onOpenRemediation != null) {
                    SullamSecondaryButton(
                        text = "راجع الدرس المرتبط",
                        onClick = { onOpenRemediation(linkedLessonId) },
                        icon = Icons.Rounded.Link,
                    )
                }
            }
        }
    }
}

@Composable
private fun UnsupportedQuestionCard(questionType: String) {
    val palette = LocalAppThemePalette.current
    SullamCard(
        backgroundColor = palette.warning.copy(alpha = 0.12f),
        borderColor = palette.warning,
    ) {
        Text(
            text = stringResource(R.string.block_unsupported_title),
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.block_unsupported_body, questionType),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
        )
    }
}

private fun questionTypeLabel(type: String): String = when (type) {
    "single_choice" -> "اختيار من متعدد"
    "multiple_choice" -> "أكثر من إجابة"
    "true_false" -> "صحيح أم خطأ"
    "matching" -> "مطابقة المعاني"
    "ordering" -> "ترتيب"
    "fill_blank" -> "إكمال الفراغ"
    "word_bank" -> "بنك الكلمات"
    "drag_words" -> "تركيب الكلمات"
    "categorization" -> "تصنيف"
    "short_answer" -> "إجابة قصيرة"
    "flashcard" -> "بطاقة استرجاع"
    "recall" -> "استدعاء ذاتي"
    "audio_choice" -> "اختيار صوتي"
    else -> "تدريب تفاعلي"
}
