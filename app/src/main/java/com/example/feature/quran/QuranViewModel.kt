package com.example.feature.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.database.AyahReflectionEntity
import com.example.core.database.DownloadedTafsirPackEntity
import com.example.core.database.QuranBookmarkEntity
import com.example.core.database.WordLessonProgressEntity
import com.example.core.di.AppContainer
import com.example.core.quran.AyahInfo
import com.example.core.quran.AyahWordInfo
import com.example.core.quran.PostSessionWordCandidate
import com.example.core.quran.QuranSearchHit
import com.example.core.quran.QuranSearchScope
import com.example.core.quran.SurahInfo
import com.example.core.quran.TafsirLoadState
import com.example.core.quran.TafsirSourceInfo
import com.example.core.quran.WordDetailData
import com.example.core.quran.WordLesson
import com.example.core.quran.WordLessonUnit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Dedicated ViewModel for Quran browsing, Tafsir bottom sheet (lazy single-tab loading),
 * on-demand WorkManager downloads, Word-by-word detail, Duolingo-style word lessons,
 * FTS4 diacritic-insensitive search, and the non-repeating post-session new word card.
 */
class QuranViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val quranRepo = container.quranRepository
    private val prefsRepo = container.preferencesRepository
    private val downloadManager = container.tafsirDownloadManager
    private val userRepo = container.userProgressRepository

    private val _surahs = MutableStateFlow<List<SurahInfo>>(emptyList())
    val surahs: StateFlow<List<SurahInfo>> = _surahs.asStateFlow()

    private val _tafsirSources = MutableStateFlow<List<TafsirSourceInfo>>(emptyList())
    val tafsirSources: StateFlow<List<TafsirSourceInfo>> = _tafsirSources.asStateFlow()

    private val _wordLessonUnits = MutableStateFlow<List<WordLessonUnit>>(emptyList())
    val wordLessonUnits: StateFlow<List<WordLessonUnit>> = _wordLessonUnits.asStateFlow()

    private val _wordLessonsLoading = MutableStateFlow(false)
    val wordLessonsLoading: StateFlow<Boolean> = _wordLessonsLoading.asStateFlow()

    val quranBookmarks: StateFlow<List<QuranBookmarkEntity>> = quranRepo.quranBookmarksFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )

    val wordLessonProgress: StateFlow<List<WordLessonProgressEntity>> = quranRepo.wordLessonProgressFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )

    val downloadedPacks: StateFlow<List<DownloadedTafsirPackEntity>> = quranRepo.downloadedPacksFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )

    val allReflections: StateFlow<List<AyahReflectionEntity>> = quranRepo.allReflectionsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )

    // Search state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchScope = MutableStateFlow(QuranSearchScope.AYAHS)
    val searchScope: StateFlow<QuranSearchScope> = _searchScope.asStateFlow()

    private val _searchResults = MutableStateFlow<List<QuranSearchHit>>(emptyList())
    val searchResults: StateFlow<List<QuranSearchHit>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private var searchJob: Job? = null

    // Post-session new word card state (persisted sessionKey prevents re-showing on rotation/return!)
    private val _postSessionWord = MutableStateFlow<PostSessionWordCandidate?>(null)
    val postSessionWord: StateFlow<PostSessionWordCandidate?> = _postSessionWord.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            _surahs.value = quranRepo.getAllSurahs()
            _tafsirSources.value = quranRepo.getTafsirSources()
            refreshWordLessonUnits()
        }
    }

    fun clearToastMessage() {
        _toastMessage.value = null
    }

    fun refreshWordLessonUnits() {
        viewModelScope.launch {
            _wordLessonsLoading.value = true
            _wordLessonUnits.value = quranRepo.buildWordLessonUnits()
            _wordLessonsLoading.value = false
        }
    }

    suspend fun loadAyahsForSurah(surah: Int): List<AyahInfo> = quranRepo.getAyahsForSurah(surah)

    suspend fun loadWordsForAyah(surah: Int, ayah: Int): List<AyahWordInfo> =
        quranRepo.getWordsForAyah(surah, ayah)

    suspend fun loadSingleTafsir(sourceId: String, surah: Int, ayah: Int): TafsirLoadState =
        quranRepo.loadSingleTafsir(sourceId, surah, ayah)

    suspend fun loadWordDetail(wordId: String, preferredTafsirId: String): WordDetailData? =
        quranRepo.getWordDetail(wordId, preferredTafsirId)

    fun observeAyahReflection(surah: Int, ayah: Int): Flow<AyahReflectionEntity?> =
        quranRepo.observeAyahReflection(surah, ayah)

    fun saveLastQuranPosition(surah: Int, ayah: Int) {
        viewModelScope.launch { prefsRepo.updateLastQuranPosition(surah, ayah) }
    }

    fun saveAyahReflection(surah: Int, ayah: Int, text: String) {
        viewModelScope.launch {
            quranRepo.saveAyahReflection(surah, ayah, text)
            _toastMessage.value = if (text.isBlank()) "تم حذف التدبّر" else "تم حفظ التدبّر للآية"
        }
    }

    fun toggleQuranBookmark(surah: Int, ayah: Int, wordId: String? = null, noteText: String = "") {
        viewModelScope.launch {
            val saved = quranRepo.toggleQuranBookmark(surah, ayah, wordId, noteText)
            _toastMessage.value = if (saved) "تم حفظ الآية في المحفوظات" else "أُزيلت الآية من المحفوظات"
        }
    }

    fun deleteQuranBookmark(id: String) {
        viewModelScope.launch { quranRepo.deleteQuranBookmark(id) }
    }

    // Tafsir downloads (WorkManager)
    fun downloadTafsir(source: TafsirSourceInfo) {
        downloadManager.enqueueDownload(source)
        _toastMessage.value = "بدأ تنزيل ${source.nameAr} في الخلفية"
    }

    fun cancelTafsirDownload(sourceId: String) {
        downloadManager.cancelDownload(sourceId)
        _toastMessage.value = "تم إيقاف التنزيل مؤقتاً (يمكن المتابعة لاحقاً)"
    }

    fun deleteDownloadedTafsir(source: TafsirSourceInfo) {
        viewModelScope.launch {
            downloadManager.deleteDownloadedPack(source.id)
            _toastMessage.value = "تم حذف ${source.nameAr} من الجهاز"
        }
    }

    // Tafsir tab customization & preferences
    fun setDefaultTafsir(sourceId: String) {
        viewModelScope.launch {
            prefsRepo.setDefaultTafsirId(sourceId)
            val name = _tafsirSources.value.firstOrNull { it.id == sourceId }?.nameAr ?: sourceId
            _toastMessage.value = "التفسير الافتراضي الآن: $name"
        }
    }

    fun moveTafsirTab(sourceId: String, moveUp: Boolean) {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            val list = prefs.tafsirTabOrder.toMutableList()
            val idx = list.indexOf(sourceId)
            if (idx == -1) return@launch
            val target = if (moveUp) idx - 1 else idx + 1
            if (target in list.indices) {
                val tmp = list[idx]
                list[idx] = list[target]
                list[target] = tmp
                prefsRepo.setTafsirTabOrder(list)
            }
        }
    }

    fun toggleTafsirTabVisibility(sourceId: String, visible: Boolean) {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            val hidden = prefs.hiddenTafsirTabs.toMutableSet()
            if (visible) hidden.remove(sourceId) else hidden.add(sourceId)
            prefsRepo.setHiddenTafsirTabs(hidden)
        }
    }

    fun setPostSessionWordEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setPostSessionWordEnabled(enabled) }
    }

    fun setShowOrnamentation(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowOrnamentation(show) }
    }

    // Search
    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
        scheduleSearch()
    }

    fun onSearchScopeChanged(newScope: QuranSearchScope) {
        _searchScope.value = newScope
        scheduleSearch(immediate = true)
    }

    private fun scheduleSearch(immediate: Boolean = false) {
        searchJob?.cancel()
        val query = _searchQuery.value
        val scope = _searchScope.value
        if (query.trim().length < 2) {
            _searchResults.value = emptyList()
            _isSearching.value = false
            return
        }
        searchJob = viewModelScope.launch {
            if (!immediate) delay(220L)
            _isSearching.value = true
            _searchResults.value = quranRepo.search(query, scope)
            _isSearching.value = false
        }
    }

    // Word Lessons
    suspend fun findWordLessonById(lessonId: String): WordLesson? {
        if (_wordLessonUnits.value.isEmpty()) {
            _wordLessonUnits.value = quranRepo.buildWordLessonUnits()
        }
        return _wordLessonUnits.value.asSequence()
            .flatMap { it.lessons.asSequence() }
            .firstOrNull { it.id == lessonId }
    }

    fun markWordLessonProgress(
        lesson: WordLesson,
        viewedCount: Int,
        completed: Boolean,
        triggerPostSessionCard: Boolean = true,
    ) {
        viewModelScope.launch {
            quranRepo.saveWordLessonProgress(
                lessonId = lesson.id,
                surah = lesson.surah,
                lessonIndex = lesson.lessonIndex,
                wordsViewedCount = viewedCount,
                totalWords = lesson.words.size,
                isCompleted = completed,
            )
            refreshWordLessonUnits()
            if (completed && triggerPostSessionCard) {
                triggerPostSessionWord("wl_${lesson.id}_${viewedCount}")
            }
        }
    }

    /**
     * Requests the post-session «معنى جديد» card ONCE for a given `sessionKey`.
     * Because `lastShownSessionKey` is persisted in DataStore, rotating the screen
     * or returning to the app will NEVER display the card twice for the same session!
     */
    fun triggerPostSessionWord(sessionKey: String) {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            if (!prefs.postSessionWordEnabled) return@launch
            if (sessionKey.isNotBlank() && prefs.lastShownSessionKey == sessionKey) return@launch
            if (_postSessionWord.value != null) return@launch

            val candidate = quranRepo.pickNextUnseenWord() ?: return@launch
            prefsRepo.markSessionWordShown(sessionKey, candidate.wordId)
            _postSessionWord.value = candidate
        }
    }

    fun handlePostSessionAction(action: String) {
        val current = _postSessionWord.value ?: return
        _postSessionWord.value = null
        viewModelScope.launch {
            quranRepo.markWordSeen(current.wordId, action)
            when (action) {
                "saved" -> {
                    userRepo.saveFlashcard(
                        id = "fc_word_${current.wordId}",
                        word = current.wordText,
                        meaning = current.meaning,
                        root = "",
                        contextRef = "${current.surahName}: الآية ${current.ayah}",
                        surahName = current.surahName,
                        isSynonym = false,
                        sourceLessonId = current.wordId,
                    )
                    _toastMessage.value = "تم حفظ «${current.wordText}» في البطاقات"
                }
                "done" -> {
                    _toastMessage.value = "بارك الله فيك — تم تسجيل الكلمة"
                }
            }
        }
    }

    suspend fun exportWordsJson(): String = quranRepo.exportWordsJson()

    fun saveWordToFlashcard(word: AyahWordInfo, surahName: String) {
        val meaning = word.meaning ?: return
        viewModelScope.launch {
            userRepo.saveFlashcard(
                id = "fc_word_${word.id}",
                word = word.wordText,
                meaning = meaning,
                root = "",
                contextRef = "سورة $surahName • الآية ${word.ayah}",
                surahName = surahName,
                isSynonym = false,
                sourceLessonId = word.id,
            )
            _toastMessage.value = "تم حفظ «${word.wordText}» في البطاقات التعليمية"
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QuranViewModel(container) as T
        }
    }
}
