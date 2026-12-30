package com.example.feature.lesson

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.block.BlockRenderer
import com.example.core.common.FeedbackSoundPlayer
import com.example.core.database.BookmarkEntity
import com.example.core.database.NoteCategoryEntity
import com.example.core.database.ReflectionNoteEntity
import com.example.core.designsystem.components.IslamicStarMotif
import com.example.core.designsystem.components.SullamCard
import com.example.core.designsystem.components.SullamPrimaryButton
import com.example.core.designsystem.components.SullamSecondaryButton
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.LocalQuranFontScale
import com.example.core.designsystem.theme.SullamSpacing
import com.example.core.designsystem.theme.onColorFor
import com.example.core.designsystem.theme.quranVerseTextStyle
import com.example.core.model.ContentBlock
import com.example.core.model.LessonDetail
import com.example.core.question.EvaluationResult
import com.example.core.question.EvaluationStatus
import com.example.core.question.QuestionEvaluatorRegistry
import com.example.core.question.QuestionHost
import com.example.core.question.QuestionResponse
import com.example.core.question.isQuestionReadyToSubmit
import com.example.feature.main.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun LessonPlayerScreen(
    lessonId: String,
    viewModel: MainViewModel,
    showTafsirByDefault: Boolean,
    bookmarks: List<BookmarkEntity>,
    notes: List<ReflectionNoteEntity>,
    noteCategories: List<NoteCategoryEntity>,
    nextLessonId: String?,
    onExit: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenReview: () -> Unit,
    onSessionCompleted: (sessionKey: String) -> Unit = {},
) {
    val palette = LocalAppThemePalette.current
    val fontScale = LocalQuranFontScale.current
    val scope = rememberCoroutineScope()

    var lessonDetail by remember(lessonId) { mutableStateOf<LessonDetail?>(null) }
    var loading by remember(lessonId) { mutableStateOf(true) }
    var pageIndex by remember(lessonId) { mutableIntStateOf(0) }
    var completedSummary by remember(lessonId) { mutableStateOf<LessonCompleteData?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }

    // Long-press linked note / flashcard sheet state
    var pendingTextAction by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showLinkedNoteDialog by remember { mutableStateOf(false) }
    var showQuickFlashcardDialog by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("تدبّر") }
    var fcWordDraft by remember { mutableStateOf("") }
    var fcMeaningDraft by remember { mutableStateOf("") }

    val responses = remember(lessonId) { mutableStateMapOf<String, QuestionResponse>() }
    val evaluations = remember(lessonId) { mutableStateMapOf<String, EvaluationResult>() }

    LaunchedEffect(lessonId) {
        loading = true
        val detail = viewModel.loadLessonDetail(lessonId)
        val savedIdx = viewModel.getSavedPageIndex(lessonId)
        lessonDetail = detail
        if (detail != null && detail.pages.isNotEmpty()) {
            pageIndex = savedIdx.coerceIn(0, detail.pages.lastIndex)
        }
        loading = false
    }

    BackHandler {
        if (completedSummary != null) {
            onExit()
        } else {
            showExitConfirm = true
        }
    }

    if (loading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = palette.accent)
        }
        return
    }

    val detail = lessonDetail
    if (detail == null || detail.pages.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            SullamCard {
                Text("تعذّر فتح هذا الدرس.", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(12.dp))
                SullamPrimaryButton(text = stringResource(R.string.action_back), onClick = onExit)
            }
        }
        return
    }

    val complete = completedSummary
    if (complete != null) {
        LessonCompleteScreen(
            lessonTitle = detail.summary.title.resolve(),
            data = complete,
            hasNextLesson = nextLessonId != null,
            onNextLesson = { nextLessonId?.let(onOpenLesson) },
            onReviewMistakes = onOpenReview,
            onBackToUnit = onExit,
        )
        return
    }

    val currentPage = detail.pages[pageIndex]
    val totalPages = detail.pages.size
    val pageBookmarkId = "page_${detail.summary.id}_${currentPage.id}"
    val isPageBookmarked = bookmarks.any { it.id == pageBookmarkId }
    val isOnline = remember { viewModel.isOnline() }

    val q = currentPage.question
    val qType = q?.let { QuestionEvaluatorRegistry.normalizeType(it.type) }
    val isSelfAssessed = qType == "flashcard" || qType == "recall"
    val currentResponse = q?.let { responses[it.id] ?: QuestionResponse.Empty } ?: QuestionResponse.Empty
    val currentEvaluation = q?.let { evaluations[it.id] }
    val isReadyToCheck = q != null && isQuestionReadyToSubmit(q, currentResponse)
    val isLastPage = pageIndex >= totalPages - 1

    val submitCurrentQuestion: (QuestionResponse, Boolean) -> Unit = { resp, usedHint ->
        if (q != null) {
            val result = QuestionEvaluatorRegistry.evaluate(q, resp)
            evaluations[q.id] = result
            scope.launch {
                if (result.status == EvaluationStatus.CORRECT) {
                    FeedbackSoundPlayer.playCorrect()
                } else {
                    FeedbackSoundPlayer.playIncorrect()
                }
            }
            scope.launch {
                viewModel.recordQuestionAttempt(
                    questionId = q.id,
                    lessonId = detail.summary.id,
                    courseId = detail.summary.courseId,
                    knowledgeItemIds = q.knowledgeItemIds,
                    promptSnapshot = q.prompt,
                    userResponse = resp.summaryString(),
                    status = when (result.status) {
                        EvaluationStatus.CORRECT -> "correct"
                        EvaluationStatus.PARTIAL -> "partial"
                        EvaluationStatus.INCORRECT -> "incorrect"
                    },
                    score = result.score,
                    usedHint = usedHint,
                )
            }
        }
    }

    val advanceToNextPage: () -> Unit = {
        scope.launch {
            viewModel.saveLessonPosition(
                courseId = detail.summary.courseId,
                unitId = detail.summary.unitId,
                lessonId = detail.summary.id,
                pageId = currentPage.id,
                pageIndex = pageIndex,
                totalPages = totalPages,
            )
            if (!isLastPage) {
                pageIndex++
            } else {
                val totalQ = evaluations.size
                val avgScore = if (totalQ == 0) 100 else {
                    (evaluations.values.map { it.score }.average() * 100.0).toInt()
                }
                val correctQ = evaluations.values.count { it.status == EvaluationStatus.CORRECT }
                val candidateXp = 20 + (correctQ * 10)
                val awarded = viewModel.completeLesson(
                    lessonId = detail.summary.id,
                    courseId = detail.summary.courseId,
                    unitId = detail.summary.unitId,
                    totalPages = totalPages,
                    accuracyPercent = avgScore,
                    earnedXpCandidate = candidateXp,
                )
                completedSummary = LessonCompleteData(
                    accuracyPercent = avgScore,
                    awardedXp = awarded,
                    correctCount = correctQ,
                    totalQuestions = totalQ,
                )
                onSessionCompleted("classic_${detail.summary.id}_$totalPages")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .displayCutoutPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Serene Focus Header matching Mushaf Duolingo layout
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = SullamSpacing.maxReadingWidth)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { showExitConfirm = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = palette.textPrimary,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = detail.summary.title.resolve(),
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.lesson_page_progress, pageIndex + 1, totalPages),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(
                    onClick = {
                        viewModel.toggleBookmark(
                            id = pageBookmarkId,
                            type = "page",
                            title = "${detail.summary.title.resolve()} — ${currentPage.title.resolve()}",
                            arabicText = currentPage.blocks.firstOrNull { it.arabicText.isNotBlank() }?.arabicText ?: "",
                            tafsirText = currentPage.blocks.firstOrNull { it.tafsirText.isNotBlank() }?.tafsirText
                                ?: currentPage.blocks.firstOrNull { it.text.isNotBlank() }?.text ?: "",
                            courseId = detail.summary.courseId,
                            unitId = detail.summary.unitId,
                            lessonId = detail.summary.id,
                            pageId = currentPage.id,
                            currentlySaved = isPageBookmarked,
                        )
                    },
                ) {
                    Icon(
                        imageVector = if (isPageBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = stringResource(
                            if (isPageBookmarked) R.string.action_remove_bookmark else R.string.action_add_bookmark
                        ),
                        tint = if (isPageBookmarked) palette.accent else palette.textSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            // Segmented pill progress bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(totalPages) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    idx < pageIndex -> palette.success
                                    idx == pageIndex -> palette.accent
                                    else -> palette.border.copy(alpha = 0.7f)
                                }
                            ),
                    )
                }
            }
        }

        // Scrollable Lesson Content Area
        AnimatedContent(
            targetState = currentPage.id,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = SullamSpacing.maxReadingWidth),
            label = "lesson_page",
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (currentPage.title.resolve().isNotBlank()) {
                    Text(
                        text = currentPage.title.resolve(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // Content Blocks with Amiri font & long-press note/flashcard support
                currentPage.blocks.forEach { block: ContentBlock ->
                    val ayahBookmarkId = "ayah_${detail.summary.id}_${block.id}"
                    val ayahSaved = bookmarks.any { it.id == ayahBookmarkId }
                    val noteId = "note_${detail.summary.id}_${block.id}"
                    val existingNote = notes.firstOrNull { it.id == noteId }?.noteText ?: ""

                    BlockRenderer(
                        block = block,
                        showTafsirByDefault = showTafsirByDefault,
                        isOnline = isOnline,
                        isBookmarked = ayahSaved,
                        reflectionNote = existingNote,
                        onToggleBookmark = { b ->
                            viewModel.toggleBookmark(
                                id = ayahBookmarkId,
                                type = "ayah",
                                title = b.surahName.ifBlank { detail.summary.title.resolve() },
                                arabicText = b.arabicText,
                                tafsirText = b.tafsirText,
                                courseId = detail.summary.courseId,
                                unitId = detail.summary.unitId,
                                lessonId = detail.summary.id,
                                pageId = currentPage.id,
                                currentlySaved = ayahSaved,
                            )
                        },
                        onSaveReflection = { b, text ->
                            viewModel.saveReflectionNote(
                                id = noteId,
                                title = "تأمل: ${detail.summary.title.resolve()}",
                                noteText = text,
                                courseId = detail.summary.courseId,
                                unitId = detail.summary.unitId,
                                lessonId = detail.summary.id,
                                pageId = currentPage.id,
                                category = "تدبّر",
                                linkedText = b.arabicText.ifBlank { b.prompt.ifBlank { b.text } },
                                linkedRef = b.surahName.ifBlank { detail.summary.title.resolve() },
                            )
                        },
                        onLongPressText = { text, ref ->
                            pendingTextAction = text to ref
                        },
                        onSaveWordToFlashcard = { word, meaning, root, ref ->
                            viewModel.saveFlashcard(
                                id = "fc_${word.hashCode()}",
                                word = word,
                                meaning = meaning,
                                root = root,
                                contextRef = ref.ifBlank { detail.summary.title.resolve() },
                                surahName = detail.summary.title.resolve(),
                                isSynonym = false,
                                sourceLessonId = detail.summary.id,
                            )
                        },
                    )
                }

                // Exercise Question hosted without inline Check/Feedback — pinned at bottom instead!
                if (q != null) {
                    QuestionHost(
                        question = q,
                        response = currentResponse,
                        evaluation = currentEvaluation,
                        isOnline = isOnline,
                        showInlineActions = false,
                        onResponseChange = { responses[q.id] = it },
                        onSubmit = { resp, usedHint -> submitCurrentQuestion(resp, usedHint) },
                        onRetry = {
                            evaluations.remove(q.id)
                            responses.remove(q.id)
                        },
                        onOpenRemediation = onOpenLesson,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Pinned Bottom Action Bar OR Calm Feedback Sheet (Duolingo-style flow)
        AnimatedVisibility(
            visible = currentEvaluation != null,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
        ) {
            if (currentEvaluation != null && q != null) {
                val isCorrect = currentEvaluation.status == EvaluationStatus.CORRECT
                val sheetAccent = if (isCorrect) palette.success else palette.warning
                val sheetBg = sheetAccent.copy(alpha = 0.14f)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = SullamSpacing.maxReadingWidth),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, sheetAccent.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier
                            .background(sheetBg)
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(32.dp),
                                shape = CircleShape,
                                color = sheetAccent,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = onColorFor(sheetAccent),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Text(
                                text = when (currentEvaluation.status) {
                                    EvaluationStatus.CORRECT -> "إجابة صحيحة"
                                    EvaluationStatus.PARTIAL -> "إجابة قريبة من الصواب"
                                    EvaluationStatus.INCORRECT -> "تأمّل المعنى الصحيح"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = sheetAccent,
                            )
                        }
                        Text(
                            text = currentEvaluation.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                        )
                        if (currentEvaluation.explanation.isNotBlank()) {
                            Text(
                                text = currentEvaluation.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (pageIndex > 0) {
                                SullamSecondaryButton(
                                    text = stringResource(R.string.action_previous),
                                    onClick = { pageIndex-- },
                                    modifier = Modifier.weight(0.8f),
                                )
                            } else if (!isCorrect && q.retryAllowed) {
                                SullamSecondaryButton(
                                    text = stringResource(R.string.action_retry),
                                    icon = Icons.Rounded.Refresh,
                                    onClick = {
                                        evaluations.remove(q.id)
                                        responses.remove(q.id)
                                    },
                                    modifier = Modifier.weight(0.9f),
                                )
                            }
                            SullamPrimaryButton(
                                text = stringResource(
                                    if (!isLastPage) R.string.action_next else R.string.action_done
                                ),
                                onClick = advanceToNextPage,
                                modifier = Modifier.weight(1.4f),
                            )
                        }
                    }
                }
            }
        }

        if (currentEvaluation == null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = SullamSpacing.maxReadingWidth),
                color = palette.surface,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.65f)),
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (q != null && !isSelfAssessed && !isReadyToCheck) {
                        Text(
                            text = "اختر إجابتك أولاً لتفعيل زر التحقق",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (pageIndex > 0) {
                            SullamSecondaryButton(
                                text = stringResource(R.string.action_previous),
                                onClick = { pageIndex-- },
                                modifier = Modifier.weight(0.85f),
                            )
                        }
                        if (q != null && !isSelfAssessed) {
                            // Strictly show ONLY "تحقق" (dimmed until answered!) — NEVER show "التالي" yet
                            SullamPrimaryButton(
                                text = stringResource(R.string.action_check),
                                enabled = isReadyToCheck,
                                onClick = { submitCurrentQuestion(currentResponse, false) },
                                modifier = Modifier.weight(1.5f),
                            )
                        } else if (q == null) {
                            SullamPrimaryButton(
                                text = stringResource(
                                    if (!isLastPage) R.string.action_continue else R.string.action_done
                                ),
                                onClick = advanceToNextPage,
                                modifier = Modifier.weight(1.5f),
                            )
                        }
                    }
                }
            }
        }
    }

    // Long-press action chooser dialog
    val actionTarget = pendingTextAction
    if (actionTarget != null && !showLinkedNoteDialog && !showQuickFlashcardDialog) {
        val (selectedText, selectedRef) = actionTarget
        AlertDialog(
            onDismissRequest = { pendingTextAction = null },
            containerColor = palette.surface,
            title = {
                Text("ماذا تريد أن تفعل؟", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceHigh,
                    ) {
                        Text(
                            text = selectedText,
                            style = quranVerseTextStyle(fontScale).copy(fontSize = MaterialTheme.typography.titleMedium.fontSize, lineHeight = MaterialTheme.typography.headlineSmall.lineHeight),
                            color = palette.textPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                    SullamPrimaryButton(
                        text = "إضافة ملاحظة مرتبطة بهذا النص",
                        icon = Icons.Rounded.EditNote,
                        onClick = {
                            noteDraft = ""
                            selectedCategory = noteCategories.firstOrNull()?.name ?: "تدبّر"
                            showLinkedNoteDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SullamSecondaryButton(
                        text = "حفظ في البطاقات التعليمية (Flashcards)",
                        icon = Icons.Rounded.Style,
                        onClick = {
                            val parts = selectedText.split("—", ":", limit = 2)
                            fcWordDraft = parts.getOrNull(0)?.trim().orEmpty()
                            fcMeaningDraft = parts.getOrNull(1)?.trim().orEmpty()
                            showQuickFlashcardDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingTextAction = null }) {
                    Text(stringResource(R.string.action_close), color = palette.textSecondary)
                }
            },
        )
    }

    // Linked reflection note dialog
    if (showLinkedNoteDialog && actionTarget != null) {
        val (selectedText, selectedRef) = actionTarget
        val cats = noteCategories.map { it.name }.ifEmpty { listOf("تدبّر", "فوائد لغوية", "أسئلة", "تطبيق عملي") }
        AlertDialog(
            onDismissRequest = { showLinkedNoteDialog = false; pendingTextAction = null },
            containerColor = palette.surface,
            title = { Text("ملاحظة مرتبطة بـ $selectedRef", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        cats.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent,
                                    selectedLabelColor = palette.onAccent,
                                ),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("اكتب تدبّرك أو فائدتك هنا…", color = palette.textSecondary) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (noteDraft.isNotBlank()) {
                        viewModel.saveReflectionNote(
                            id = "linked_${System.currentTimeMillis()}",
                            title = selectedRef,
                            noteText = noteDraft,
                            courseId = detail.summary.courseId,
                            unitId = detail.summary.unitId,
                            lessonId = detail.summary.id,
                            pageId = currentPage.id,
                            category = selectedCategory,
                            linkedText = selectedText,
                            linkedRef = selectedRef,
                        )
                    }
                    showLinkedNoteDialog = false
                    pendingTextAction = null
                }) {
                    Text(stringResource(R.string.action_save), color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLinkedNoteDialog = false; pendingTextAction = null }) {
                    Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
                }
            },
        )
    }

    // Quick Flashcard creation dialog
    if (showQuickFlashcardDialog && actionTarget != null) {
        val (_, selectedRef) = actionTarget
        AlertDialog(
            onDismissRequest = { showQuickFlashcardDialog = false; pendingTextAction = null },
            containerColor = palette.surface,
            title = { Text("إضافة بطاقة تعليمية", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fcWordDraft,
                        onValueChange = { fcWordDraft = it },
                        label = { Text("الكلمة أو المرادف") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                        ),
                    )
                    OutlinedTextField(
                        value = fcMeaningDraft,
                        onValueChange = { fcMeaningDraft = it },
                        label = { Text("المعنى أو التوضيح") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (fcWordDraft.isNotBlank() && fcMeaningDraft.isNotBlank()) {
                        viewModel.saveFlashcard(
                            id = "fc_${System.currentTimeMillis()}",
                            word = fcWordDraft,
                            meaning = fcMeaningDraft,
                            contextRef = selectedRef,
                            surahName = detail.summary.title.resolve(),
                            sourceLessonId = detail.summary.id,
                        )
                    }
                    showQuickFlashcardDialog = false
                    pendingTextAction = null
                }) {
                    Text(stringResource(R.string.action_save), color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickFlashcardDialog = false; pendingTextAction = null }) {
                    Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
                }
            },
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = palette.surface,
            title = { Text(stringResource(R.string.lesson_exit_title), color = palette.textPrimary) },
            text = { Text(stringResource(R.string.lesson_exit_body), color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        viewModel.saveLessonPosition(
                            courseId = detail.summary.courseId,
                            unitId = detail.summary.unitId,
                            lessonId = detail.summary.id,
                            pageId = currentPage.id,
                            pageIndex = pageIndex,
                            totalPages = totalPages,
                        )
                        showExitConfirm = false
                        onExit()
                    }
                }) {
                    Text(stringResource(R.string.lesson_exit_confirm), color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = palette.textSecondary)
                }
            },
        )
    }
}

private data class LessonCompleteData(
    val accuracyPercent: Int,
    val awardedXp: Int,
    val correctCount: Int,
    val totalQuestions: Int,
)

@Composable
private fun LessonCompleteScreen(
    lessonTitle: String,
    data: LessonCompleteData,
    hasNextLesson: Boolean,
    onNextLesson: () -> Unit,
    onReviewMistakes: () -> Unit,
    onBackToUnit: () -> Unit,
) {
    val palette = LocalAppThemePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            IslamicStarMotif(
                color = palette.success.copy(alpha = 0.25f),
                modifier = Modifier.size(120.dp),
                strokeWidth = 3f,
            )
            Surface(
                modifier = Modifier.size(74.dp),
                shape = CircleShape,
                color = palette.success,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = palette.onSuccess,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.lesson_complete_title),
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = lessonTitle,
            style = MaterialTheme.typography.titleMedium,
            color = palette.accent,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.lesson_complete_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SullamCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = stringResource(R.string.lesson_complete_accuracy),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${data.accuracyPercent}%",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.success,
                    fontWeight = FontWeight.Bold,
                )
            }
            SullamCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = stringResource(R.string.lesson_complete_xp),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (data.awardedXp > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = palette.warning, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+${data.awardedXp}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.lesson_complete_already),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (hasNextLesson) {
                SullamPrimaryButton(
                    text = stringResource(R.string.lesson_complete_next),
                    onClick = onNextLesson,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (data.correctCount < data.totalQuestions) {
                SullamSecondaryButton(
                    text = stringResource(R.string.lesson_complete_review),
                    onClick = onReviewMistakes,
                    icon = Icons.Rounded.Replay,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SullamSecondaryButton(
                text = stringResource(R.string.lesson_complete_back_unit),
                onClick = onBackToUnit,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
