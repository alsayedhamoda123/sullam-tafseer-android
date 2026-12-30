package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.ContentDatabase
import com.example.core.database.QuranBookmarkEntity
import com.example.core.database.UserDatabase
import com.example.core.quran.AyahWordInfo
import com.example.core.quran.QuranDatabaseHelper
import com.example.core.quran.QuranRepository
import com.example.core.quran.QuranSearchScope
import com.example.core.quran.TafsirLoadState
import com.example.core.quran.WordLessonState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranFeaturesRobolectricTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun userDatabaseMigration2To3PreservesLegacyDataAndCreatesNewTables() = runBlocking {
        val dbName = "test_user_migration_2_3.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()

        // Create authentic v2 SQLite schema with existing user rows
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { raw ->
            raw.execSQL(
                "CREATE TABLE lesson_progress (lessonId TEXT NOT NULL PRIMARY KEY, courseId TEXT NOT NULL, unitId TEXT NOT NULL, completedPages INTEGER NOT NULL, totalPages INTEGER NOT NULL, isCompleted INTEGER NOT NULL, accuracyPercent INTEGER NOT NULL, xpAwarded INTEGER NOT NULL, lastPageIndex INTEGER NOT NULL, updatedAt INTEGER NOT NULL)",
            )
            raw.execSQL(
                "CREATE TABLE page_completions (lessonId TEXT NOT NULL, pageId TEXT NOT NULL, completedAt INTEGER NOT NULL, PRIMARY KEY(lessonId, pageId))",
            )
            raw.execSQL(
                "CREATE TABLE question_attempts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, questionId TEXT NOT NULL, lessonId TEXT NOT NULL, courseId TEXT NOT NULL, knowledgeItemId TEXT, promptSnapshot TEXT NOT NULL, userResponse TEXT NOT NULL, status TEXT NOT NULL, score REAL NOT NULL, usedHint INTEGER NOT NULL, timestamp INTEGER NOT NULL)",
            )
            raw.execSQL(
                "CREATE TABLE review_states (knowledgeItemId TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, summary TEXT NOT NULL, examplePrompt TEXT NOT NULL, exampleAnswer TEXT NOT NULL, relatedLessonId TEXT, courseId TEXT NOT NULL, stability REAL NOT NULL, difficulty REAL NOT NULL, intervalDays INTEGER NOT NULL, reps INTEGER NOT NULL, lapses INTEGER NOT NULL, lastResult TEXT NOT NULL, dueAt INTEGER NOT NULL, lastReviewedAt INTEGER NOT NULL)",
            )
            raw.execSQL(
                "CREATE TABLE bookmarks (id TEXT NOT NULL PRIMARY KEY, type TEXT NOT NULL, title TEXT NOT NULL, arabicText TEXT NOT NULL, tafsirText TEXT NOT NULL, courseId TEXT NOT NULL, unitId TEXT NOT NULL, lessonId TEXT NOT NULL, pageId TEXT NOT NULL, createdAt INTEGER NOT NULL)",
            )
            raw.execSQL(
                "CREATE TABLE reflection_notes (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, noteText TEXT NOT NULL, courseId TEXT NOT NULL, unitId TEXT NOT NULL, lessonId TEXT NOT NULL, pageId TEXT NOT NULL, updatedAt INTEGER NOT NULL, category TEXT NOT NULL, linkedText TEXT NOT NULL, linkedRef TEXT NOT NULL)",
            )
            raw.execSQL(
                "CREATE TABLE note_categories (name TEXT NOT NULL PRIMARY KEY, createdAt INTEGER NOT NULL)",
            )
            raw.execSQL(
                "CREATE TABLE saved_flashcards (id TEXT NOT NULL PRIMARY KEY, word TEXT NOT NULL, meaning TEXT NOT NULL, root TEXT NOT NULL, contextRef TEXT NOT NULL, surahName TEXT NOT NULL, isSynonym INTEGER NOT NULL, sourceLessonId TEXT NOT NULL, createdAt INTEGER NOT NULL)",
            )
            raw.execSQL(
                "CREATE TABLE daily_activity (dayKey TEXT NOT NULL PRIMARY KEY, xpEarned INTEGER NOT NULL, lessonsCompleted INTEGER NOT NULL, reviewsCompleted INTEGER NOT NULL, updatedAt INTEGER NOT NULL)",
            )
            raw.execSQL(
                "CREATE TABLE achievements (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL, iconKey TEXT NOT NULL, unlockedAt INTEGER)",
            )

            // Seed legacy v2 records
            raw.execSQL(
                "INSERT INTO lesson_progress VALUES ('legacy_l1', 'c1', 'u1', 5, 5, 1, 95, 1, 4, 1700000000)",
            )
            raw.execSQL(
                "INSERT INTO bookmarks VALUES ('bm_1', 'ayah', 'سورة الإخلاص', 'الله الصمد', 'المقصود في الحوائج', 'c1', 'u1', 'l1', 'p1', 1700000000)",
            )
            raw.execSQL(
                "INSERT INTO reflection_notes VALUES ('note_1', 'تدبر قديم', 'نص محفوظ قبل الترقية', 'c1', 'u1', 'l1', 'p1', 1700000000, 'تدبّر', '', '')",
            )
            raw.execSQL(
                "INSERT INTO daily_activity VALUES ('2026-12-01', 40, 1, 2, 1700000000)",
            )
            raw.version = 2
        }

        val migratedDb = Room.databaseBuilder(context, UserDatabase::class.java, dbName)
            .addMigrations(UserDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            // Legacy data MUST remain intact after migration!
            val legacyProg = migratedDb.userDao().getLessonProgress("legacy_l1")
            assertNotNull(legacyProg)
            assertEquals(true, legacyProg?.isCompleted)
            assertEquals(95, legacyProg?.accuracyPercent)

            val bookmarks = migratedDb.userDao().observeBookmarks().first()
            assertEquals(1, bookmarks.size)
            assertEquals("bm_1", bookmarks.first().id)

            val notes = migratedDb.userDao().observeNotes().first()
            assertEquals(1, notes.size)
            assertEquals("تدبر قديم", notes.first().title)

            val act = migratedDb.userDao().getDailyActivity("2026-12-01")
            assertEquals(40, act?.xpEarned)

            // New v3 tables MUST be functional!
            val qDao = migratedDb.quranUserDao()
            qDao.upsertQuranBookmark(
                QuranBookmarkEntity("qb_112_2", 112, 2, "112:2:2", "آية عظيمة", 1700000100),
            )
            val saved = qDao.getQuranBookmark(112, 2)
            assertNotNull(saved)
            assertEquals("112:2:2", saved?.wordId)
        } finally {
            migratedDb.close()
            dbFile.delete()
        }
    }

    @Test
    fun contentDatabaseMigration2To3PreservesExistingCourses() = runBlocking {
        val dbName = "test_content_migration_2_3.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()

        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { raw ->
            raw.execSQL(
                "CREATE TABLE content_packs (packId TEXT NOT NULL PRIMARY KEY, titleAr TEXT NOT NULL, titleEn TEXT NOT NULL, descriptionAr TEXT NOT NULL, descriptionEn TEXT NOT NULL, version TEXT NOT NULL, schemaVersion TEXT NOT NULL, author TEXT NOT NULL, isBuiltIn INTEGER NOT NULL, courseCount INTEGER NOT NULL, unitCount INTEGER NOT NULL, lessonCount INTEGER NOT NULL, installedAt INTEGER NOT NULL, sizeBytes INTEGER NOT NULL, license TEXT NOT NULL)",
            )
            raw.execSQL(
                "CREATE TABLE courses (id TEXT NOT NULL PRIMARY KEY, packId TEXT NOT NULL, titleAr TEXT NOT NULL, titleEn TEXT NOT NULL, subtitleAr TEXT NOT NULL, subtitleEn TEXT NOT NULL, descriptionAr TEXT NOT NULL, descriptionEn TEXT NOT NULL, author TEXT NOT NULL, level TEXT NOT NULL, estimatedMinutes INTEGER NOT NULL, unitCount INTEGER NOT NULL, lessonCount INTEGER NOT NULL, tagsCsv TEXT NOT NULL, orderIndex INTEGER NOT NULL, trackId TEXT NOT NULL, category TEXT NOT NULL, colorKey TEXT NOT NULL)",
            )
            raw.execSQL(
                "CREATE TABLE units (id TEXT NOT NULL PRIMARY KEY, packId TEXT NOT NULL, courseId TEXT NOT NULL, titleAr TEXT NOT NULL, titleEn TEXT NOT NULL, descriptionAr TEXT NOT NULL, descriptionEn TEXT NOT NULL, orderIndex INTEGER NOT NULL, lessonCount INTEGER NOT NULL)",
            )
            raw.execSQL(
                "CREATE TABLE lessons (id TEXT NOT NULL PRIMARY KEY, packId TEXT NOT NULL, unitId TEXT NOT NULL, courseId TEXT NOT NULL, titleAr TEXT NOT NULL, titleEn TEXT NOT NULL, orderIndex INTEGER NOT NULL, estimatedMinutes INTEGER NOT NULL, isRequired INTEGER NOT NULL, pageCount INTEGER NOT NULL, pagesJson TEXT NOT NULL)",
            )
            raw.execSQL(
                "CREATE TABLE knowledge_items (id TEXT NOT NULL PRIMARY KEY, packId TEXT NOT NULL, courseId TEXT NOT NULL, title TEXT NOT NULL, summary TEXT NOT NULL, surahName TEXT NOT NULL, ayahRef TEXT NOT NULL, domain TEXT NOT NULL, examplePrompt TEXT NOT NULL, exampleAnswer TEXT NOT NULL, relatedLessonId TEXT)",
            )
            raw.execSQL(
                "INSERT INTO content_packs VALUES ('pack_1', 'جزء عمّ', 'Juz Amma', 'وصف', 'desc', '1.0', '1.0', 'Sullam', 1, 1, 1, 1, 1700000000, 100, 'MIT')",
            )
            raw.execSQL(
                "INSERT INTO courses VALUES ('course_1', 'pack_1', 'مفردات جزء عمّ', 'Juz Amma Vocab', 'فرعي', 'sub', 'وصف', 'desc', 'Sullam', 'beginner', 15, 1, 1, 'vocab', 0, 'beginners', 'vocab', 'emerald')",
            )
            raw.version = 2
        }

        val migratedDb = Room.databaseBuilder(context, ContentDatabase::class.java, dbName)
            .addMigrations(ContentDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            assertEquals(1, migratedDb.contentDao().countPacks())
            val course = migratedDb.contentDao().observeCourse("course_1").first()
            assertNotNull(course)
            assertEquals("مفردات جزء عمّ", course?.titleAr)
        } finally {
            migratedDb.close()
            dbFile.delete()
        }
    }

    @Test
    fun prebuiltQuranDbHas114Surahs6236AyahsAndExactFallbackBehavior() = runBlocking {
        val userDb = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val helper = QuranDatabaseHelper(context)
        val repo = QuranRepository(helper, userDb.quranUserDao())

        try {
            val surahs = repo.getAllSurahs()
            assertEquals(114, surahs.size)
            assertEquals(6236, surahs.sumOf { it.ayahCount })

            val ikhlas = repo.getAyahsForSurah(112)
            assertEquals(4, ikhlas.size)

            // Verify bundled tafsir (Al-Muyassar) loads cleanly
            val muyassar = repo.loadSingleTafsir("muyassar", 112, 2)
            assertTrue(muyassar is TafsirLoadState.Available)
            assertTrue((muyassar as TafsirLoadState.Available).text.isNotBlank())

            // Verify non-bundled tafsir reports NeedsDownload before download
            val ibnKathir = repo.loadSingleTafsir("ibn-kathir", 1, 1)
            assertTrue(ibnKathir is TafsirLoadState.NeedsDownload)

            // Verify word with Siraaj meaning (112:2:2 = الصمد)
            val samad = repo.getWordDetail("112:2:2")
            assertNotNull(samad)
            assertEquals("112:2:2", samad?.word?.id)
            assertTrue(samad?.word?.hasSourceMeaning == true)
            assertNotNull(samad?.previousWord)
            assertNotNull(samad?.nextWord)

            // Verify uncovered word does NOT invent a meaning and provides ayah tafsir fallback
            val uncovered = repo.getWordDetail("112:3:1") // لَمْ
            assertNotNull(uncovered)
            assertFalse(uncovered!!.word.hasSourceMeaning)
            assertNull(uncovered.word.meaning)
            assertTrue(!uncovered.ayahTafsirFallback.isNullOrBlank())
        } finally {
            helper.closeAll()
            userDb.close()
        }
    }

    @Test
    fun fts4SearchIgnoresDiacriticsAndHamzaVariants() = runBlocking {
        val userDb = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val helper = QuranDatabaseHelper(context)
        val repo = QuranRepository(helper, userDb.quranUserDao())

        try {
            val ayahHitsPlain = repo.search("الصمد", QuranSearchScope.AYAHS)
            val ayahHitsHarakat = repo.search("اَلصَّمَدُ", QuranSearchScope.AYAHS)
            assertTrue(ayahHitsPlain.any { it.surah == 112 && it.ayah == 2 })
            assertTrue(ayahHitsHarakat.any { it.surah == 112 && it.ayah == 2 })

            val wordHits = repo.search("كفوا", QuranSearchScope.WORDS)
            assertTrue(wordHits.any { it.wordId == "112:4:4" })

            val tafsirHits = repo.search("رحمه", QuranSearchScope.TAFSIR)
            val tafsirHitsTa = repo.search("رحمة", QuranSearchScope.TAFSIR)
            assertTrue(tafsirHits.isNotEmpty())
            assertEquals(tafsirHits.size, tafsirHitsTa.size)
        } finally {
            helper.closeAll()
            userDb.close()
        }
    }

    @Test
    fun postSessionWordSelectionNeverRepeatsConsecutiveUnseenWords() = runBlocking {
        val userDb = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val helper = QuranDatabaseHelper(context)
        val repo = QuranRepository(helper, userDb.quranUserDao())

        try {
            val first = repo.pickNextUnseenWord()
            assertNotNull(first)
            repo.markWordSeen(first!!.wordId, "done")

            val second = repo.pickNextUnseenWord()
            assertNotNull(second)
            assertNotEquals(first.wordId, second!!.wordId)
            repo.markWordSeen(second.wordId, "saved")

            val third = repo.pickNextUnseenWord()
            assertNotNull(third)
            assertNotEquals(first.wordId, third!!.wordId)
            assertNotEquals(second.wordId, third.wordId)
        } finally {
            helper.closeAll()
            userDb.close()
        }
    }

    @Test
    fun wordLessonsChunkingAndJsonExportAreValid() = runBlocking {
        val userDb = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val helper = QuranDatabaseHelper(context)
        val repo = QuranRepository(helper, userDb.quranUserDao())

        try {
            val fake12 = (1..12).map { i ->
                AyahWordInfo("1:1:$i", 1, 1, i, "ك$i", "ك$i", "معنى $i", "السراج", null)
            }
            val chunks = repo.chunkIntoLessons5to7(fake12)
            assertEquals(2, chunks.size)
            assertTrue(chunks.all { it.size in 5..7 })

            val units = repo.buildWordLessonUnits(setOf(1, 78))
            assertTrue(units.isNotEmpty())
            val firstUnit = units.first()
            assertEquals(WordLessonState.AVAILABLE, firstUnit.lessons.first().state)
            if (firstUnit.lessons.size > 1) {
                assertEquals(WordLessonState.LOCKED, firstUnit.lessons[1].state)
                // Complete first lesson -> second unlocks!
                repo.saveWordLessonProgress(
                    lessonId = firstUnit.lessons.first().id,
                    surah = firstUnit.surah.id,
                    lessonIndex = 0,
                    wordsViewedCount = firstUnit.lessons.first().words.size,
                    totalWords = firstUnit.lessons.first().words.size,
                    isCompleted = true,
                )
                val updated = repo.buildWordLessonUnits(setOf(firstUnit.surah.id)).first()
                assertEquals(WordLessonState.COMPLETED, updated.lessons[0].state)
                assertEquals(WordLessonState.AVAILABLE, updated.lessons[1].state)
            }

            val exported = repo.exportWordsJson()
            val root = JSONObject(exported)
            assertTrue(root.getInt("totalWords") >= 5000)
            val firstWord = root.getJSONArray("words").getJSONObject(0)
            assertTrue(firstWord.getString("id").matches(Regex("\\d+:\\d+:\\d+")))
            assertTrue(firstWord.getString("meaning").isNotBlank())
        } finally {
            helper.closeAll()
            userDb.close()
        }
    }
}
