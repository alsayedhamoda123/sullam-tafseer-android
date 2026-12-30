package com.example.core.quran

/**
 * Immutable domain models for the Quran, Tafsir, Word-by-word Detail,
 * Word Lessons, FTS4 Search, and Post-Session New Word features.
 */
data class SurahInfo(
    val id: Int,
    val nameAr: String,
    val nameEn: String,
    val revelationType: String,
    val ayahCount: Int,
    val bismillahPre: Boolean,
)

data class AyahInfo(
    val surah: Int,
    val ayah: Int,
    val textUthmani: String,
    val textPlainNorm: String,
)

data class AyahWordInfo(
    val id: String, // Stable ID: "surah:ayah:position"
    val surah: Int,
    val ayah: Int,
    val wordPosition: Int,
    val wordText: String,
    val wordNorm: String,
    val meaning: String?,
    val meaningSource: String?,
    val meaningPhrase: String?,
) {
    val hasSourceMeaning: Boolean get() = !meaning.isNullOrBlank()
}

data class WordDetailData(
    val word: AyahWordInfo,
    val surahName: String,
    val ayahText: String,
    val ayahWords: List<AyahWordInfo>,
    val ayahTafsirFallback: String?,
    val ayahTafsirSourceName: String?,
    val previousWord: AyahWordInfo?,
    val nextWord: AyahWordInfo?,
)

data class TafsirSourceInfo(
    val id: String,
    val nameAr: String,
    val authorAr: String,
    val isBundled: Boolean,
    val isDefault: Boolean,
    val repoUrl: String,
    val pinnedCommit: String,
    val licenseNote: String,
    val approxSizeMb: Double,
    val slug: String,
    val formatType: String,
    val urlTemplate: String,
    val sortOrder: Int,
)

sealed interface TafsirLoadState {
    data object Loading : TafsirLoadState
    data class Available(
        val sourceId: String,
        val sourceName: String,
        val authorName: String,
        val text: String,
    ) : TafsirLoadState
    data class Unavailable(
        val sourceId: String,
        val sourceName: String,
        val reason: String = "غير متوفر",
    ) : TafsirLoadState
    data class NeedsDownload(
        val source: TafsirSourceInfo,
    ) : TafsirLoadState
}

enum class QuranSearchScope(val labelAr: String) {
    AYAHS("الآيات"),
    WORDS("الكلمات"),
    TAFSIR("التفاسير"),
}

data class QuranSearchHit(
    val id: String,
    val scope: QuranSearchScope,
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val title: String,
    val snippet: String,
    val wordId: String? = null,
    val sourceId: String? = null,
    val sourceName: String? = null,
)

enum class WordLessonState {
    LOCKED,
    AVAILABLE,
    COMPLETED,
}

data class WordLesson(
    val id: String, // "wl_{surah}_{lessonIndex}"
    val surah: Int,
    val surahName: String,
    val lessonIndex: Int, // 0-based inside surah
    val titleAr: String,
    val words: List<AyahWordInfo>,
    val state: WordLessonState,
    val wordsViewedCount: Int,
)

data class WordLessonUnit(
    val surah: SurahInfo,
    val lessons: List<WordLesson>,
    val completedCount: Int,
    val totalWordsCount: Int,
)

data class PostSessionWordCandidate(
    val wordId: String, // "surah:ayah:position"
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val wordText: String,
    val ayahText: String,
    val meaning: String,
    val meaningSource: String,
)
