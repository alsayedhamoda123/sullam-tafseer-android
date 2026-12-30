package com.example.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val courseId: String,
    val unitId: String,
    val completedPages: Int,
    val totalPages: Int,
    val isCompleted: Boolean,
    val accuracyPercent: Int,
    val xpAwarded: Boolean,
    val lastPageIndex: Int,
    val updatedAt: Long,
)

@Entity(tableName = "page_completions", primaryKeys = ["lessonId", "pageId"])
data class PageCompletionEntity(
    val lessonId: String,
    val pageId: String,
    val completedAt: Long,
)

@Entity(tableName = "question_attempts")
data class QuestionAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionId: String,
    val lessonId: String,
    val courseId: String,
    val knowledgeItemId: String?,
    val promptSnapshot: String,
    val userResponse: String,
    val status: String, // "correct" | "incorrect" | "partial"
    val score: Float,
    val usedHint: Boolean,
    val timestamp: Long,
)

@Entity(tableName = "review_states")
data class ReviewStateEntity(
    @PrimaryKey val knowledgeItemId: String,
    val title: String,
    val summary: String,
    val examplePrompt: String,
    val exampleAnswer: String,
    val relatedLessonId: String?,
    val courseId: String,
    val stability: Double,
    val difficulty: Double,
    val intervalDays: Int,
    val reps: Int,
    val lapses: Int,
    val lastResult: String, // "again" | "hard" | "good" | "easy"
    val dueAt: Long,
    val lastReviewedAt: Long,
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val type: String, // "ayah" | "page"
    val title: String,
    val arabicText: String,
    val tafsirText: String,
    val courseId: String,
    val unitId: String,
    val lessonId: String,
    val pageId: String,
    val createdAt: Long,
)

@Entity(tableName = "reflection_notes")
data class ReflectionNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val noteText: String,
    val courseId: String,
    val unitId: String,
    val lessonId: String,
    val pageId: String,
    val updatedAt: Long,
    val category: String = "تدبّر",
    val linkedText: String = "",
    val linkedRef: String = "",
)

@Entity(tableName = "note_categories")
data class NoteCategoryEntity(
    @PrimaryKey val name: String,
    val createdAt: Long,
)

@Entity(tableName = "saved_flashcards")
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val word: String,
    val meaning: String,
    val root: String = "",
    val contextRef: String = "",
    val surahName: String = "",
    val isSynonym: Boolean = false,
    val sourceLessonId: String = "",
    val createdAt: Long,
)

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val dayKey: String, // yyyy-MM-dd
    val xpEarned: Int,
    val lessonsCompleted: Int,
    val reviewsCompleted: Int,
    val updatedAt: Long,
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val unlockedAt: Long?,
)

@Dao
interface UserDao {

    // Lesson Progress
    @Query("SELECT * FROM lesson_progress ORDER BY updatedAt DESC")
    fun observeAllLessonProgress(): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId LIMIT 1")
    suspend fun getLessonProgress(lessonId: String): LessonProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(entity: LessonProgressEntity)

    // Page completions
    @Query("SELECT pageId FROM page_completions WHERE lessonId = :lessonId")
    suspend fun getCompletedPageIds(lessonId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPageCompletion(entity: PageCompletionEntity)

    // Attempts & Mistakes
    @Query("SELECT * FROM question_attempts ORDER BY timestamp DESC LIMIT 200")
    fun observeRecentAttempts(): Flow<List<QuestionAttemptEntity>>

    @Query("SELECT * FROM question_attempts WHERE status != 'correct' ORDER BY timestamp DESC LIMIT 100")
    fun observeMistakes(): Flow<List<QuestionAttemptEntity>>

    @Insert
    suspend fun insertAttempt(attempt: QuestionAttemptEntity)

    // FSRS Review States
    @Query("SELECT * FROM review_states ORDER BY dueAt ASC")
    fun observeAllReviewStates(): Flow<List<ReviewStateEntity>>

    @Query("SELECT * FROM review_states WHERE dueAt <= :nowMillis ORDER BY dueAt ASC")
    fun observeDueReviews(nowMillis: Long): Flow<List<ReviewStateEntity>>

    @Query("SELECT * FROM review_states WHERE knowledgeItemId = :id LIMIT 1")
    suspend fun getReviewState(id: String): ReviewStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReviewState(state: ReviewStateEntity)

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    // Reflection Notes
    @Query("SELECT * FROM reflection_notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<ReflectionNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: ReflectionNoteEntity)

    @Query("DELETE FROM reflection_notes WHERE id = :id")
    suspend fun deleteNote(id: String)

    // Note Categories
    @Query("SELECT * FROM note_categories ORDER BY createdAt ASC")
    fun observeNoteCategories(): Flow<List<NoteCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNoteCategoriesIfMissing(categories: List<NoteCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNoteCategory(category: NoteCategoryEntity)

    @Query("DELETE FROM note_categories WHERE name = :name")
    suspend fun deleteNoteCategory(name: String)

    // Saved Flashcards (Meanings & Synonyms)
    @Query("SELECT * FROM saved_flashcards ORDER BY createdAt DESC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM saved_flashcards WHERE id = :id LIMIT 1")
    suspend fun getFlashcard(id: String): FlashcardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcard(card: FlashcardEntity)

    @Query("DELETE FROM saved_flashcards WHERE id = :id")
    suspend fun deleteFlashcard(id: String)

    // Daily Activity (XP / Streak)
    @Query("SELECT * FROM daily_activity ORDER BY dayKey DESC LIMIT 30")
    fun observeDailyActivities(): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE dayKey = :dayKey LIMIT 1")
    suspend fun getDailyActivity(dayKey: String): DailyActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyActivity(activity: DailyActivityEntity)

    // Achievements
    @Query("SELECT * FROM achievements ORDER BY unlockedAt DESC, id ASC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements WHERE id = :id LIMIT 1")
    suspend fun getAchievement(id: String): AchievementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(achievement: AchievementEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementsIfMissing(list: List<AchievementEntity>)

    // Full reset (Content DB remains untouched!)
    @Query("DELETE FROM lesson_progress")
    suspend fun clearLessonProgress()

    @Query("DELETE FROM page_completions")
    suspend fun clearPageCompletions()

    @Query("DELETE FROM question_attempts")
    suspend fun clearAttempts()

    @Query("DELETE FROM review_states")
    suspend fun clearReviewStates()

    @Query("DELETE FROM bookmarks")
    suspend fun clearBookmarks()

    @Query("DELETE FROM reflection_notes")
    suspend fun clearNotes()

    @Query("DELETE FROM daily_activity")
    suspend fun clearDailyActivity()

    @Query("DELETE FROM saved_flashcards")
    suspend fun clearFlashcards()

    @Query("DELETE FROM note_categories")
    suspend fun clearNoteCategories()

    @Query("UPDATE achievements SET unlockedAt = NULL")
    suspend fun lockAllAchievements()

    @Transaction
    suspend fun resetAllUserData() {
        clearLessonProgress()
        clearPageCompletions()
        clearAttempts()
        clearReviewStates()
        clearBookmarks()
        clearNotes()
        clearFlashcards()
        clearDailyActivity()
        lockAllAchievements()
    }
}

@Entity(
    tableName = "quran_bookmarks",
    indices = [androidx.room.Index(value = ["surah", "ayah"])],
)
data class QuranBookmarkEntity(
    @PrimaryKey val id: String,
    val surah: Int,
    val ayah: Int,
    val wordId: String?,
    val noteText: String,
    val createdAt: Long,
)

@Entity(tableName = "word_lesson_progress")
data class WordLessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val surah: Int,
    val lessonIndex: Int,
    val isCompleted: Boolean,
    val wordsViewedCount: Int,
    val totalWords: Int,
    val completedAt: Long?,
)

@Entity(tableName = "seen_words")
data class SeenWordEntity(
    @PrimaryKey val wordId: String,
    val seenAt: Long,
    val action: String, // "done" | "saved" | "skipped" | "opened_tafsir"
)

@Entity(tableName = "downloaded_tafsir_packs")
data class DownloadedTafsirPackEntity(
    @PrimaryKey val sourceId: String,
    val status: String, // "not_downloaded" | "downloading" | "paused" | "completed" | "failed"
    val progressPercent: Int,
    val filePath: String,
    val sha256: String,
    val sizeBytes: Long,
    val downloadedSurahs: Int,
    val updatedAt: Long,
)

@Entity(
    tableName = "ayah_reflections",
    indices = [androidx.room.Index(value = ["surah", "ayah"], unique = true)],
)
data class AyahReflectionEntity(
    @PrimaryKey val id: String,
    val surah: Int,
    val ayah: Int,
    val text: String,
    val updatedAt: Long,
)

@Dao
interface QuranUserDao {
    // Quran bookmarks
    @Query("SELECT * FROM quran_bookmarks ORDER BY createdAt DESC")
    fun observeQuranBookmarks(): Flow<List<QuranBookmarkEntity>>

    @Query("SELECT * FROM quran_bookmarks WHERE surah = :surah AND ayah = :ayah LIMIT 1")
    suspend fun getQuranBookmark(surah: Int, ayah: Int): QuranBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuranBookmark(bookmark: QuranBookmarkEntity)

    @Query("DELETE FROM quran_bookmarks WHERE id = :id")
    suspend fun deleteQuranBookmark(id: String)

    // Word lesson progress
    @Query("SELECT * FROM word_lesson_progress ORDER BY surah ASC, lessonIndex ASC")
    fun observeWordLessonProgress(): Flow<List<WordLessonProgressEntity>>

    @Query("SELECT * FROM word_lesson_progress WHERE lessonId = :lessonId LIMIT 1")
    suspend fun getWordLessonProgress(lessonId: String): WordLessonProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWordLessonProgress(entity: WordLessonProgressEntity)

    // Seen words (for non-repeating post-session card)
    @Query("SELECT wordId FROM seen_words")
    suspend fun getAllSeenWordIds(): List<String>

    @Query("SELECT * FROM seen_words ORDER BY seenAt DESC")
    fun observeSeenWords(): Flow<List<SeenWordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSeenWord(entity: SeenWordEntity)

    @Query("DELETE FROM seen_words")
    suspend fun clearSeenWords()

    // Downloaded tafsir packs
    @Query("SELECT * FROM downloaded_tafsir_packs")
    fun observeDownloadedPacks(): Flow<List<DownloadedTafsirPackEntity>>

    @Query("SELECT * FROM downloaded_tafsir_packs WHERE sourceId = :sourceId LIMIT 1")
    suspend fun getDownloadedPack(sourceId: String): DownloadedTafsirPackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadedPack(pack: DownloadedTafsirPackEntity)

    @Query("DELETE FROM downloaded_tafsir_packs WHERE sourceId = :sourceId")
    suspend fun deleteDownloadedPack(sourceId: String)

    // Ayah reflections (التدبر tab)
    @Query("SELECT * FROM ayah_reflections WHERE surah = :surah AND ayah = :ayah LIMIT 1")
    fun observeAyahReflection(surah: Int, ayah: Int): Flow<AyahReflectionEntity?>

    @Query("SELECT * FROM ayah_reflections ORDER BY updatedAt DESC")
    fun observeAllAyahReflections(): Flow<List<AyahReflectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAyahReflection(entity: AyahReflectionEntity)

    @Query("DELETE FROM ayah_reflections WHERE id = :id")
    suspend fun deleteAyahReflection(id: String)
}

@Database(
    entities = [
        LessonProgressEntity::class,
        PageCompletionEntity::class,
        QuestionAttemptEntity::class,
        ReviewStateEntity::class,
        BookmarkEntity::class,
        ReflectionNoteEntity::class,
        NoteCategoryEntity::class,
        FlashcardEntity::class,
        DailyActivityEntity::class,
        AchievementEntity::class,
        QuranBookmarkEntity::class,
        WordLessonProgressEntity::class,
        SeenWordEntity::class,
        DownloadedTafsirPackEntity::class,
        AyahReflectionEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun quranUserDao(): QuranUserDao

    companion object {
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS quran_bookmarks (
                        id TEXT NOT NULL PRIMARY KEY,
                        surah INTEGER NOT NULL,
                        ayah INTEGER NOT NULL,
                        wordId TEXT,
                        noteText TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_quran_bookmarks_surah_ayah ON quran_bookmarks(surah, ayah)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS word_lesson_progress (
                        lessonId TEXT NOT NULL PRIMARY KEY,
                        surah INTEGER NOT NULL,
                        lessonIndex INTEGER NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        wordsViewedCount INTEGER NOT NULL,
                        totalWords INTEGER NOT NULL,
                        completedAt INTEGER
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS seen_words (
                        wordId TEXT NOT NULL PRIMARY KEY,
                        seenAt INTEGER NOT NULL,
                        action TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS downloaded_tafsir_packs (
                        sourceId TEXT NOT NULL PRIMARY KEY,
                        status TEXT NOT NULL,
                        progressPercent INTEGER NOT NULL,
                        filePath TEXT NOT NULL,
                        sha256 TEXT NOT NULL,
                        sizeBytes INTEGER NOT NULL,
                        downloadedSurahs INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ayah_reflections (
                        id TEXT NOT NULL PRIMARY KEY,
                        surah INTEGER NOT NULL,
                        ayah INTEGER NOT NULL,
                        text TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_ayah_reflections_surah_ayah ON ayah_reflections(surah, ayah)",
                )
            }
        }

        fun build(context: Context): UserDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                UserDatabase::class.java,
                "sullam_user.db",
            )
                .addMigrations(MIGRATION_2_3)
                .build()
    }
}
