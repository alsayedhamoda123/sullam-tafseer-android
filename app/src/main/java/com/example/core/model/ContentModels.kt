package com.example.core.model

/**
 * Supports either a plain string or a localized map `{ "ar": "...", "en": "..." }`
 * as required by the Sullam Content Contract.
 */
data class LocalizedText(
    val ar: String,
    val en: String = "",
) {
    fun resolve(locale: String = "ar"): String =
        if (locale.startsWith("en") && en.isNotBlank()) en else ar.ifBlank { en }

    companion object {
        val EMPTY = LocalizedText("")
    }
}

data class LearningPathModel(
    val id: String,
    val title: LocalizedText,
    val description: LocalizedText,
    val courseIds: List<String>,
)

data class ContentPackInfo(
    val packId: String,
    val title: LocalizedText,
    val description: LocalizedText,
    val version: String,
    val schemaVersion: String,
    val author: String,
    val isBuiltIn: Boolean,
    val courseCount: Int,
    val unitCount: Int,
    val lessonCount: Int,
    val installedAt: Long,
    val sizeBytes: Long,
    val license: String,
)

data class CourseSummary(
    val id: String,
    val packId: String,
    val title: LocalizedText,
    val subtitle: LocalizedText,
    val description: LocalizedText,
    val author: String,
    val level: String,
    val estimatedMinutes: Int,
    val unitCount: Int,
    val lessonCount: Int,
    val tags: List<String>,
    val order: Int,
    val trackId: String = "beginners",
    val category: String = "",
    val colorKey: String = "",
)

data class TrackInfo(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val descriptionAr: String,
)

object TrackCatalog {
    val tracks: List<TrackInfo> = listOf(
        TrackInfo(
            id = "beginners",
            titleAr = "مسارات المبتدئين",
            subtitleAr = "ابدأ بفهم مفردات القرآن خطوة بخطوة",
            descriptionAr = "رحلات ميسّرة تبدأ من جزء عمّ بأسلوب تفاعلي متدرج.",
        ),
        TrackInfo(
            id = "juz-amma",
            titleAr = "أجزاء كاملة من القرآن",
            subtitleAr = "مفردات وغريب أجزاء القرآن الكريم",
            descriptionAr = "جزء عمّ متاح كاملاً (٣٧ سورة)، وبقية الأجزاء قيد الإعداد.",
        ),
        TrackInfo(
            id = "tafsir-books",
            titleAr = "مسارات كتب التفسير",
            subtitleAr = "مناهج أمهات كتب التفسير المعتمدة",
            descriptionAr = "قريباً: شروح مبسطة من التفسير الميسّر والسعدي وابن كثير.",
        ),
        TrackInfo(
            id = "advanced",
            titleAr = "مسارات المتقدمين",
            subtitleAr = "أصول التفسير والبلاغة والعلوم القرآنية",
            descriptionAr = "قريباً: مسارات معمّقة لطلبة العلم والمتخصصين.",
        ),
    )

    fun resolveTrackId(course: CourseSummary): String {
        if (course.trackId.isNotBlank() && tracks.any { it.id == course.trackId }) return course.trackId
        if (course.id.contains("juz-amma", ignoreCase = true) || course.tags.any { it.contains("جزء عم") }) {
            return "juz-amma"
        }
        return "beginners"
    }
}

data class UnitSummary(
    val id: String,
    val courseId: String,
    val title: LocalizedText,
    val description: LocalizedText,
    val order: Int,
    val lessonCount: Int,
)

data class LessonSummary(
    val id: String,
    val unitId: String,
    val courseId: String,
    val title: LocalizedText,
    val order: Int,
    val estimatedMinutes: Int,
    val isRequired: Boolean,
    val pageCount: Int,
)

data class LessonDetail(
    val summary: LessonSummary,
    val pages: List<LessonPage>,
)

data class LessonPage(
    val id: String,
    val lessonId: String,
    val order: Int,
    val type: String, // "content" or "exercise"
    val title: LocalizedText,
    val blocks: List<ContentBlock>,
    val question: QuestionDefinition? = null,
)

data class ContentBlock(
    val id: String,
    val order: Int,
    val type: String,
    val text: String = "",
    val richTextHtml: String = "",
    val level: Int = 3,
    val items: List<String> = emptyList(),
    val ordered: Boolean = false,
    val surahId: Int = 0,
    val surahName: String = "",
    val ayahRange: String = "",
    val arabicText: String = "",
    val tafsirText: String = "",
    val focusWords: List<WordFocusEntry> = emptyList(),
    val passageAyahs: List<PassageAyah> = emptyList(),
    val source: String = "",
    val title: String = "",
    val variant: String = "info", // info | tip | warning
    val prompt: String = "",
    val subtext: String = "",
    val bullets: List<String> = emptyList(),
    val imageUrl: String = "",
    val caption: String = "",
    val altText: String = "",
    val audioUrl: String = "",
    val transcript: String = "",
    val youtubeVideoId: String = "",
    val tableHeaders: List<String> = emptyList(),
    val tableRows: List<List<String>> = emptyList(),
    val leftLabel: String = "",
    val leftItems: List<String> = emptyList(),
    val rightLabel: String = "",
    val rightItems: List<String> = emptyList(),
    val fallbackText: String = "",
    // Extended fields for Juz Amma & rich Tafsir packs
    val theme: String = "",
    val keyTopics: List<String> = emptyList(),
    val word: String = "",
    val wordRoot: String = "",
    val revealedMeaning: String = "",
    val contextAyah: String = "",
    val note: String = "",
    val guidance: String = "",
    val scholar: String = "",
    val sourceBook: String = "",
)

data class WordFocusEntry(
    val word: String,
    val meaning: String,
    val note: String = "",
)

data class PassageAyah(
    val number: Int,
    val arabicText: String,
    val tafsirText: String = "",
    val isHighlighted: Boolean = false,
)

data class QuestionDefinition(
    val id: String,
    val type: String,
    val prompt: String,
    val subPrompt: String = "",
    val audioUrl: String = "",
    val audioLabel: String = "",
    val options: List<QuestionOption> = emptyList(),
    val correctAnswer: String = "",
    val answerKeys: List<String> = emptyList(),
    val acceptedValues: List<String> = emptyList(),
    val matchingPairs: List<MatchingPair> = emptyList(),
    val orderingItems: List<String> = emptyList(),
    val template: String = "",
    val wordBank: List<String> = emptyList(),
    val blankAnswers: List<String> = emptyList(),
    val categories: List<String> = emptyList(),
    val categoryItems: List<CategorizationItem> = emptyList(),
    val evaluationMode: String = "exactMatch",
    val hint: String = "",
    val feedbackCorrect: String = "",
    val feedbackIncorrect: String = "",
    val feedbackPartial: String = "",
    val explanation: String = "",
    val points: Int = 10,
    val difficulty: Int = 1,
    val required: Boolean = true,
    val retryAllowed: Boolean = true,
    val knowledgeItemIds: List<String> = emptyList(),
    val randomizeOptions: Boolean = false,
    val linkedLessonId: String? = null,
)

data class QuestionOption(
    val id: String,
    val text: String,
    val isCorrect: Boolean = false,
)

data class MatchingPair(
    val id: String,
    val left: String,
    val right: String,
)

data class CategorizationItem(
    val id: String,
    val text: String,
    val category: String,
)

data class KnowledgeItemModel(
    val id: String,
    val packId: String,
    val courseId: String,
    val title: String,
    val summary: String,
    val surahName: String = "",
    val ayahRef: String = "",
    val domain: String = "quran-vocabulary",
    val examplePrompt: String = "",
    val exampleAnswer: String = "",
    val relatedLessonId: String? = null,
)

data class ValidationIssue(
    val severity: Severity,
    val path: String,
    val message: String,
) {
    enum class Severity { ERROR, WARNING }
}

data class ParsedContentPack(
    val packInfo: ContentPackInfo,
    val courses: List<CourseBundle>,
    val knowledgeItems: List<KnowledgeItemModel>,
    val warnings: List<ValidationIssue>,
)

data class CourseBundle(
    val summary: CourseSummary,
    val units: List<UnitBundle>,
)

data class UnitBundle(
    val summary: UnitSummary,
    val lessons: List<LessonWithRawJson>,
)

data class LessonWithRawJson(
    val summary: LessonSummary,
    val pagesJson: String,
)

sealed interface ImportPreviewResult {
    data class Valid(
        val pack: ParsedContentPack,
        val isUpdate: Boolean,
        val existingVersion: String? = null,
        val stagingFileName: String,
    ) : ImportPreviewResult

    data class Invalid(
        val errors: List<ValidationIssue>,
        val message: String,
    ) : ImportPreviewResult
}
