package com.example.feature.main

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.designsystem.theme.QuranFontScale
import com.example.core.di.AppContainer
import com.example.core.learning.ProgressMetrics
import com.example.core.learning.UserProgressRepository
import com.example.core.model.ContentPackInfo
import com.example.core.model.CourseSummary
import com.example.core.model.ImportPreviewResult
import com.example.core.model.KnowledgeItemModel
import com.example.core.model.LessonDetail
import com.example.core.model.LessonSummary
import com.example.core.model.UnitSummary
import com.example.core.preferences.UserPreferences
import com.example.core.review.FsrsReviewScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val prefsRepo = container.preferencesRepository
    private val contentRepo = container.contentPackRepository
    private val userRepo = container.userProgressRepository

    private val _isBootstrapped = MutableStateFlow(false)
    val isBootstrapped: StateFlow<Boolean> = _isBootstrapped.asStateFlow()

    private val _importPreview = MutableStateFlow<ImportPreviewResult?>(null)
    val importPreview: StateFlow<ImportPreviewResult?> = _importPreview.asStateFlow()

    private val _importBusy = MutableStateFlow(false)
    val importBusy: StateFlow<Boolean> = _importBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferences(),
    )

    val packs: StateFlow<List<ContentPackInfo>> = contentRepo.packsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val courses: StateFlow<List<CourseSummary>> = contentRepo.coursesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val allLessons: StateFlow<List<LessonSummary>> = contentRepo.allLessonsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val knowledgeItems: StateFlow<List<KnowledgeItemModel>> = contentRepo.allKnowledgeItemsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val lessonProgressList = userRepo.lessonProgressFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val recentAttempts = userRepo.recentAttemptsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val mistakes = userRepo.mistakesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val dueReviews = userRepo.observeDueReviews().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val allReviews = userRepo.allReviewsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val bookmarks = userRepo.bookmarksFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val notes = userRepo.notesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val noteCategories = userRepo.noteCategoriesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val flashcards = userRepo.flashcardsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val dailyActivities = userRepo.dailyActivitiesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val achievements = userRepo.achievementsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val metrics: StateFlow<ProgressMetrics> = combine(
        userRepo.lessonProgressFlow,
        userRepo.dailyActivitiesFlow,
        userRepo.recentAttemptsFlow,
    ) { progress, activities, attempts ->
        val m = UserProgressRepository.computeMetrics(progress, activities, attempts)
        if (m.streakDays >= 3) {
            userRepo.checkStreakAchievement(m.streakDays)
        }
        m
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ProgressMetrics(0, 0, 0, 0, 0, emptyList()),
    )

    init {
        viewModelScope.launch {
            contentRepo.ensureBuiltInPackSeeded()
            userRepo.ensureAchievementsSeeded()
            userRepo.ensureDefaultNoteCategories()
            userRepo.ensureStarterFlashcards()
            val items = contentRepo.allKnowledgeItemsFlow.first()
            if (items.isNotEmpty()) {
                userRepo.ensureStarterReviews(items)
            }
            _isBootstrapped.value = true
        }
    }

    fun isOnline(): Boolean = container.networkMonitor.isOnline()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun observeCourse(courseId: String): Flow<CourseSummary?> = contentRepo.observeCourse(courseId)
    fun observeUnitsForCourse(courseId: String): Flow<List<UnitSummary>> = contentRepo.observeUnitsForCourse(courseId)
    fun observeUnit(unitId: String): Flow<UnitSummary?> = contentRepo.observeUnit(unitId)
    fun observeLessonsForCourse(courseId: String): Flow<List<LessonSummary>> = contentRepo.observeLessonsForCourse(courseId)
    fun observeLessonsForUnit(unitId: String): Flow<List<LessonSummary>> = contentRepo.observeLessonsForUnit(unitId)

    suspend fun loadLessonDetail(lessonId: String): LessonDetail? = contentRepo.getLessonDetail(lessonId)
    suspend fun getSavedPageIndex(lessonId: String): Int = userRepo.getSavedPageIndex(lessonId)

    fun setThemeId(themeId: String) {
        viewModelScope.launch { prefsRepo.setThemeId(themeId) }
    }

    fun setQuranFontScale(scale: QuranFontScale) {
        viewModelScope.launch { prefsRepo.setQuranFontScale(scale) }
    }

    fun setShowTafsirByDefault(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowTafsirByDefault(show) }
    }

    fun setDailyGoalXp(goal: Int) {
        viewModelScope.launch { prefsRepo.setDailyGoalXp(goal) }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setReminderEnabled(enabled) }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch { prefsRepo.setReminderTime(hour, minute) }
    }

    fun completeOnboarding(level: String, dailyGoalXp: Int) {
        viewModelScope.launch { prefsRepo.completeOnboarding(level, dailyGoalXp) }
    }

    fun saveLessonPosition(courseId: String, unitId: String, lessonId: String, pageId: String, pageIndex: Int, totalPages: Int) {
        viewModelScope.launch {
            prefsRepo.updateLastPosition(courseId, unitId, lessonId, pageIndex)
            userRepo.markPageCompleted(lessonId, courseId, unitId, pageId, pageIndex, totalPages)
        }
    }

    suspend fun recordQuestionAttempt(
        questionId: String,
        lessonId: String,
        courseId: String,
        knowledgeItemIds: List<String>,
        promptSnapshot: String,
        userResponse: String,
        status: String,
        score: Float,
        usedHint: Boolean,
    ) {
        val kId = knowledgeItemIds.firstOrNull()
        val kItem = kId?.let { contentRepo.getKnowledgeItem(it) }
        userRepo.recordQuestionAttempt(
            questionId = questionId,
            lessonId = lessonId,
            courseId = courseId,
            knowledgeItem = kItem,
            promptSnapshot = promptSnapshot,
            userResponse = userResponse,
            status = status,
            score = score,
            usedHint = usedHint,
        )
    }

    suspend fun completeLesson(
        lessonId: String,
        courseId: String,
        unitId: String,
        totalPages: Int,
        accuracyPercent: Int,
        earnedXpCandidate: Int,
    ): Int {
        return userRepo.completeLesson(
            lessonId = lessonId,
            courseId = courseId,
            unitId = unitId,
            totalPages = totalPages,
            accuracyPercent = accuracyPercent,
            earnedXpCandidate = earnedXpCandidate,
            dailyGoalXp = preferences.value.dailyGoalXp,
        )
    }

    fun rateReview(item: com.example.core.database.ReviewStateEntity, rating: FsrsReviewScheduler.Rating) {
        viewModelScope.launch {
            userRepo.rateReviewItem(item, rating, preferences.value.dailyGoalXp)
        }
    }

    fun toggleBookmark(
        id: String,
        type: String,
        title: String,
        arabicText: String,
        tafsirText: String,
        courseId: String,
        unitId: String,
        lessonId: String,
        pageId: String,
        currentlySaved: Boolean,
    ) {
        viewModelScope.launch {
            userRepo.toggleBookmark(id, type, title, arabicText, tafsirText, courseId, unitId, lessonId, pageId, currentlySaved)
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch { userRepo.deleteBookmark(id) }
    }

    fun saveReflectionNote(
        id: String,
        title: String,
        noteText: String,
        courseId: String = "",
        unitId: String = "",
        lessonId: String = "",
        pageId: String = "",
        category: String = "تدبّر",
        linkedText: String = "",
        linkedRef: String = "",
    ) {
        viewModelScope.launch {
            userRepo.saveReflectionNote(
                id = id,
                title = title,
                noteText = noteText,
                courseId = courseId,
                unitId = unitId,
                lessonId = lessonId,
                pageId = pageId,
                category = category,
                linkedText = linkedText,
                linkedRef = linkedRef,
            )
            _statusMessage.value = "تم حفظ الملاحظة في مكتبة التفسير"
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch { userRepo.deleteNote(id) }
    }

    fun addNoteCategory(name: String) {
        viewModelScope.launch {
            userRepo.addNoteCategory(name)
            _statusMessage.value = "تمت إضافة التصنيف: ${name.trim()}"
        }
    }

    fun deleteNoteCategory(name: String) {
        viewModelScope.launch { userRepo.deleteNoteCategory(name) }
    }

    fun saveFlashcard(
        id: String,
        word: String,
        meaning: String,
        root: String = "",
        contextRef: String = "",
        surahName: String = "",
        isSynonym: Boolean = false,
        sourceLessonId: String = "",
    ) {
        viewModelScope.launch {
            userRepo.saveFlashcard(
                id = id,
                word = word,
                meaning = meaning,
                root = root,
                contextRef = contextRef,
                surahName = surahName,
                isSynonym = isSynonym,
                sourceLessonId = sourceLessonId,
            )
            _statusMessage.value = "تم حفظ «${word.trim()}» في البطاقات التعليمية"
        }
    }

    fun deleteFlashcard(id: String) {
        viewModelScope.launch { userRepo.deleteFlashcard(id) }
    }

    // Content pack import
    fun stagePackForImport(uri: Uri, displayName: String) {
        viewModelScope.launch {
            _importBusy.value = true
            _importPreview.value = contentRepo.stageAndValidateUri(uri, displayName)
            _importBusy.value = false
        }
    }

    fun confirmImport(valid: ImportPreviewResult.Valid) {
        viewModelScope.launch {
            _importBusy.value = true
            val res = contentRepo.commitStagedPack(valid)
            _importBusy.value = false
            _importPreview.value = null
            _statusMessage.value = if (res.isSuccess) {
                "تم تثبيت الحزمة بنجاح وتحديث الكورسات"
            } else {
                "تعذّر تثبيت الحزمة ولم يُمسّ المحتوى المثبّت مسبقاً"
            }
        }
    }

    fun dismissImportPreview() {
        val prev = _importPreview.value
        if (prev is ImportPreviewResult.Valid) {
            contentRepo.discardStagedPack(prev.stagingFileName)
        }
        _importPreview.value = null
    }

    fun deletePack(packId: String) {
        viewModelScope.launch {
            contentRepo.deletePack(packId)
            _statusMessage.value = "تم حذف الحزمة المستوردة وبقي تقدّمك محفوظاً"
        }
    }

    fun buildProgressBackupJson(): String = userRepo.exportProgressJson(
        progress = lessonProgressList.value,
        activities = dailyActivities.value,
        reviews = allReviews.value,
        bookmarks = bookmarks.value,
        notes = notes.value,
    )

    fun resetAllProgress() {
        viewModelScope.launch {
            userRepo.resetAllProgress()
            prefsRepo.clearLastPosition()
            val items = contentRepo.allKnowledgeItemsFlow.first()
            if (items.isNotEmpty()) {
                userRepo.ensureStarterReviews(items)
            }
            _statusMessage.value = "تمت إعادة ضبط التقدّم مع إبقاء حزم المحتوى كما هي"
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
