package com.example.core.learning

import com.example.core.database.AchievementEntity
import com.example.core.database.BookmarkEntity
import com.example.core.database.DailyActivityEntity
import com.example.core.database.FlashcardEntity
import com.example.core.database.LessonProgressEntity
import com.example.core.database.NoteCategoryEntity
import com.example.core.database.PageCompletionEntity
import com.example.core.database.QuestionAttemptEntity
import com.example.core.database.ReflectionNoteEntity
import com.example.core.database.ReviewStateEntity
import com.example.core.database.UserDao
import com.example.core.model.KnowledgeItemModel
import com.example.core.model.LessonSummary
import com.example.core.review.FsrsReviewScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ProgressMetrics(
    val totalXp: Int,
    val todayXp: Int,
    val streakDays: Int,
    val completedLessons: Int,
    val accuracyPercent: Int,
    val last7DaysXp: List<Pair<String, Int>>,
)

class UserProgressRepository(
    private val userDao: UserDao,
) {
    val lessonProgressFlow: Flow<List<LessonProgressEntity>> = userDao.observeAllLessonProgress()
    val recentAttemptsFlow: Flow<List<QuestionAttemptEntity>> = userDao.observeRecentAttempts()
    val mistakesFlow: Flow<List<QuestionAttemptEntity>> = userDao.observeMistakes()
    val allReviewsFlow: Flow<List<ReviewStateEntity>> = userDao.observeAllReviewStates()
    val bookmarksFlow: Flow<List<BookmarkEntity>> = userDao.observeBookmarks()
    val notesFlow: Flow<List<ReflectionNoteEntity>> = userDao.observeNotes()
    val noteCategoriesFlow: Flow<List<NoteCategoryEntity>> = userDao.observeNoteCategories()
    val flashcardsFlow: Flow<List<FlashcardEntity>> = userDao.observeFlashcards()
    val dailyActivitiesFlow: Flow<List<DailyActivityEntity>> = userDao.observeDailyActivities()
    val achievementsFlow: Flow<List<AchievementEntity>> = userDao.observeAchievements()

    suspend fun ensureDefaultNoteCategories() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val defaults = listOf(
            NoteCategoryEntity("تدبّر", now),
            NoteCategoryEntity("فوائد لغوية", now + 1),
            NoteCategoryEntity("أسئلة", now + 2),
            NoteCategoryEntity("تطبيق عملي", now + 3),
        )
        userDao.insertNoteCategoriesIfMissing(defaults)
    }

    /**
     * Purges any previously seeded legacy starter flashcards (Al-Ikhlas / Ad-Duha demo seeds)
     * so the user's Flashcards library contains only genuine saved cards.
     */
    suspend fun ensureStarterFlashcards() = withContext(Dispatchers.IO) {
        listOf("fc_samad", "fc_waswas", "fc_saja").forEach { legacyId ->
            userDao.deleteFlashcard(legacyId)
        }
    }

    fun observeDueReviews(nowMillis: Long = System.currentTimeMillis()): Flow<List<ReviewStateEntity>> =
        userDao.observeDueReviews(nowMillis)

    suspend fun ensureAchievementsSeeded() = withContext(Dispatchers.IO) {
        val defaults = listOf(
            AchievementEntity(
                id = "first_lesson",
                title = "أول خطوة",
                description = "أتممت أول درس في سُلَّم التفسير",
                iconKey = "star",
                unlockedAt = null,
            ),
            AchievementEntity(
                id = "juz_amma_unit",
                title = "بداية جزء عمّ",
                description = "أكملت 5 دروس في مفردات جزء عمّ",
                iconKey = "book",
                unlockedAt = null,
            ),
            AchievementEntity(
                id = "streak_3",
                title = "ثبات ثلاثة أيام",
                description = "حافظت على وردك التفسيري 3 أيام متتالية",
                iconKey = "flame",
                unlockedAt = null,
            ),
            AchievementEntity(
                id = "first_reflection",
                title = "وقفة تدبّر",
                description = "دوّنت أول خاطرة أو ملاحظة تدبرية",
                iconKey = "edit",
                unlockedAt = null,
            ),
            AchievementEntity(
                id = "vocab_10",
                title = "حصيلة المفردات",
                description = "راجعت أو تابعت 5 مفردات قرآنية فأكثر",
                iconKey = "school",
                unlockedAt = null,
            ),
            AchievementEntity(
                id = "daily_goal_hit",
                title = "إنجاز الهدف اليومي",
                description = "بلغت هدفك اليومي من نقاط XP",
                iconKey = "check",
                unlockedAt = null,
            ),
        )
        userDao.insertAchievementsIfMissing(defaults)
    }

    suspend fun getSavedPageIndex(lessonId: String): Int = withContext(Dispatchers.IO) {
        userDao.getLessonProgress(lessonId)?.lastPageIndex ?: 0
    }

    suspend fun markPageCompleted(
        lessonId: String,
        courseId: String,
        unitId: String,
        pageId: String,
        pageIndex: Int,
        totalPages: Int,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        userDao.insertPageCompletion(PageCompletionEntity(lessonId, pageId, now))
        val completedCount = userDao.getCompletedPageIds(lessonId).size.coerceAtMost(totalPages)
        val existing = userDao.getLessonProgress(lessonId)
        userDao.upsertLessonProgress(
            LessonProgressEntity(
                lessonId = lessonId,
                courseId = courseId,
                unitId = unitId,
                completedPages = completedCount,
                totalPages = totalPages,
                isCompleted = existing?.isCompleted ?: false,
                accuracyPercent = existing?.accuracyPercent ?: 0,
                xpAwarded = existing?.xpAwarded ?: false,
                lastPageIndex = pageIndex,
                updatedAt = now,
            )
        )
    }

    /**
     * Completes a lesson and awards XP only once (no duplicate rewards on revisit).
     * Returns actual XP awarded.
     */
    suspend fun completeLesson(
        lessonId: String,
        courseId: String,
        unitId: String,
        totalPages: Int,
        accuracyPercent: Int,
        earnedXpCandidate: Int,
        dailyGoalXp: Int,
    ): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = userDao.getLessonProgress(lessonId)
        val alreadyAwarded = existing?.xpAwarded == true
        val awardedXp = if (alreadyAwarded) 0 else earnedXpCandidate.coerceAtLeast(15)

        userDao.upsertLessonProgress(
            LessonProgressEntity(
                lessonId = lessonId,
                courseId = courseId,
                unitId = unitId,
                completedPages = totalPages,
                totalPages = totalPages,
                isCompleted = true,
                accuracyPercent = maxOf(existing?.accuracyPercent ?: 0, accuracyPercent),
                xpAwarded = true,
                lastPageIndex = (totalPages - 1).coerceAtLeast(0),
                updatedAt = now,
            )
        )

        if (awardedXp > 0) {
            val today = dayKey(now)
            val prev = userDao.getDailyActivity(today)
            val newXp = (prev?.xpEarned ?: 0) + awardedXp
            userDao.upsertDailyActivity(
                DailyActivityEntity(
                    dayKey = today,
                    xpEarned = newXp,
                    lessonsCompleted = (prev?.lessonsCompleted ?: 0) + 1,
                    reviewsCompleted = prev?.reviewsCompleted ?: 0,
                    updatedAt = now,
                )
            )
            if (newXp >= dailyGoalXp) {
                unlockAchievement("daily_goal_hit", now)
            }
        }

        unlockAchievement("first_lesson", now)
        awardedXp
    }

    suspend fun recordQuestionAttempt(
        questionId: String,
        lessonId: String,
        courseId: String,
        knowledgeItem: KnowledgeItemModel?,
        promptSnapshot: String,
        userResponse: String,
        status: String,
        score: Float,
        usedHint: Boolean,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        userDao.insertAttempt(
            QuestionAttemptEntity(
                questionId = questionId,
                lessonId = lessonId,
                courseId = courseId,
                knowledgeItemId = knowledgeItem?.id,
                promptSnapshot = promptSnapshot,
                userResponse = userResponse,
                status = status,
                score = score,
                usedHint = usedHint,
                timestamp = now,
            )
        )

        if (knowledgeItem != null) {
            val existing = userDao.getReviewState(knowledgeItem.id)
            val rating = when {
                status == "incorrect" -> FsrsReviewScheduler.Rating.AGAIN
                status == "partial" || usedHint -> FsrsReviewScheduler.Rating.HARD
                else -> FsrsReviewScheduler.Rating.GOOD
            }
            val memState = existing?.let {
                FsrsReviewScheduler.MemoryState(
                    stability = it.stability,
                    difficulty = it.difficulty,
                    intervalDays = it.intervalDays,
                    reps = it.reps,
                    lapses = it.lapses,
                )
            }
            val outcome = FsrsReviewScheduler.schedule(memState, rating, now)
            // Schedule mistakes right away so they appear in Review today!
            val dueAt = if (status == "incorrect") now - 1_000L else outcome.dueAtMillis

            userDao.upsertReviewState(
                ReviewStateEntity(
                    knowledgeItemId = knowledgeItem.id,
                    title = knowledgeItem.title,
                    summary = knowledgeItem.summary,
                    examplePrompt = knowledgeItem.examplePrompt.ifBlank { promptSnapshot },
                    exampleAnswer = knowledgeItem.exampleAnswer.ifBlank { knowledgeItem.summary },
                    relatedLessonId = knowledgeItem.relatedLessonId ?: lessonId,
                    courseId = courseId,
                    stability = outcome.nextState.stability,
                    difficulty = outcome.nextState.difficulty,
                    intervalDays = outcome.intervalDays,
                    reps = outcome.nextState.reps,
                    lapses = outcome.nextState.lapses,
                    lastResult = rating.key,
                    dueAt = dueAt,
                    lastReviewedAt = now,
                )
            )
        }
    }

    suspend fun rateReviewItem(
        item: ReviewStateEntity,
        rating: FsrsReviewScheduler.Rating,
        dailyGoalXp: Int,
    ): ReviewStateEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val outcome = FsrsReviewScheduler.schedule(
            current = FsrsReviewScheduler.MemoryState(
                stability = item.stability,
                difficulty = item.difficulty,
                intervalDays = item.intervalDays,
                reps = item.reps,
                lapses = item.lapses,
            ),
            rating = rating,
            nowMillis = now,
        )
        val updated = item.copy(
            stability = outcome.nextState.stability,
            difficulty = outcome.nextState.difficulty,
            intervalDays = outcome.intervalDays,
            reps = outcome.nextState.reps,
            lapses = outcome.nextState.lapses,
            lastResult = rating.key,
            dueAt = outcome.dueAtMillis,
            lastReviewedAt = now,
        )
        userDao.upsertReviewState(updated)

        val today = dayKey(now)
        val prev = userDao.getDailyActivity(today)
        val newXp = (prev?.xpEarned ?: 0) + 5
        userDao.upsertDailyActivity(
            DailyActivityEntity(
                dayKey = today,
                xpEarned = newXp,
                lessonsCompleted = prev?.lessonsCompleted ?: 0,
                reviewsCompleted = (prev?.reviewsCompleted ?: 0) + 1,
                updatedAt = now,
            )
        )
        if (newXp >= dailyGoalXp) {
            unlockAchievement("daily_goal_hit", now)
        }
        unlockAchievement("vocab_10", now)
        updated
    }

    /**
     * Seeds initial review items from knowledge items if user hasn't started reviewing yet
     * so Review tab immediately offers useful Surah Al-Fatiha vocabulary practice.
     */
    suspend fun ensureStarterReviews(knowledgeItems: List<KnowledgeItemModel>) =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            knowledgeItems.take(4).forEachIndexed { idx, ki ->
                if (userDao.getReviewState(ki.id) == null) {
                    userDao.upsertReviewState(
                        ReviewStateEntity(
                            knowledgeItemId = ki.id,
                            title = ki.title,
                            summary = ki.summary,
                            examplePrompt = ki.examplePrompt.ifBlank { "ما معنى «${ki.title}»؟" },
                            exampleAnswer = ki.exampleAnswer.ifBlank { ki.summary },
                            relatedLessonId = ki.relatedLessonId,
                            courseId = ki.courseId,
                            stability = 1.0,
                            difficulty = 5.0,
                            intervalDays = 0,
                            reps = 0,
                            lapses = 0,
                            lastResult = "new",
                            dueAt = now - (idx * 1000L),
                            lastReviewedAt = 0L,
                        )
                    )
                }
            }
        }

    suspend fun toggleBookmark(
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
    ) = withContext(Dispatchers.IO) {
        if (currentlySaved) {
            userDao.deleteBookmark(id)
        } else {
            userDao.upsertBookmark(
                BookmarkEntity(
                    id = id,
                    type = type,
                    title = title,
                    arabicText = arabicText,
                    tafsirText = tafsirText,
                    courseId = courseId,
                    unitId = unitId,
                    lessonId = lessonId,
                    pageId = pageId,
                    createdAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun deleteBookmark(id: String) = withContext(Dispatchers.IO) {
        userDao.deleteBookmark(id)
    }

    suspend fun saveReflectionNote(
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
    ) = withContext(Dispatchers.IO) {
        if (noteText.isBlank()) {
            userDao.deleteNote(id)
            return@withContext
        }
        val now = System.currentTimeMillis()
        val safeCat = category.trim().ifBlank { "تدبّر" }
        userDao.upsertNoteCategory(NoteCategoryEntity(safeCat, now))
        userDao.upsertNote(
            ReflectionNoteEntity(
                id = id,
                title = title.trim(),
                noteText = noteText.trim(),
                courseId = courseId,
                unitId = unitId,
                lessonId = lessonId,
                pageId = pageId,
                updatedAt = now,
                category = safeCat,
                linkedText = linkedText.trim(),
                linkedRef = linkedRef.trim(),
            )
        )
        unlockAchievement("first_reflection", now)
    }

    suspend fun deleteNote(id: String) = withContext(Dispatchers.IO) {
        userDao.deleteNote(id)
    }

    suspend fun addNoteCategory(name: String) = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isNotEmpty()) {
            userDao.upsertNoteCategory(NoteCategoryEntity(clean, System.currentTimeMillis()))
        }
    }

    suspend fun deleteNoteCategory(name: String) = withContext(Dispatchers.IO) {
        userDao.deleteNoteCategory(name)
    }

    suspend fun saveFlashcard(
        id: String,
        word: String,
        meaning: String,
        root: String = "",
        contextRef: String = "",
        surahName: String = "",
        isSynonym: Boolean = false,
        sourceLessonId: String = "",
    ) = withContext(Dispatchers.IO) {
        val cleanWord = word.trim()
        val cleanMeaning = meaning.trim()
        if (cleanWord.isEmpty() || cleanMeaning.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        userDao.upsertFlashcard(
            FlashcardEntity(
                id = id,
                word = cleanWord,
                meaning = cleanMeaning,
                root = root.trim(),
                contextRef = contextRef.trim(),
                surahName = surahName.trim(),
                isSynonym = isSynonym,
                sourceLessonId = sourceLessonId,
                createdAt = now,
            )
        )
        // Mirror into FSRS review queue so saved vocabulary can also be spaced-reviewed
        if (userDao.getReviewState(id) == null) {
            userDao.upsertReviewState(
                ReviewStateEntity(
                    knowledgeItemId = id,
                    title = cleanWord,
                    summary = cleanMeaning,
                    examplePrompt = "ما معنى قوله تعالى: «$cleanWord»؟",
                    exampleAnswer = cleanMeaning,
                    relatedLessonId = sourceLessonId.ifBlank { null },
                    courseId = "",
                    stability = 1.0,
                    difficulty = 5.0,
                    intervalDays = 0,
                    reps = 0,
                    lapses = 0,
                    lastResult = "new",
                    dueAt = now,
                    lastReviewedAt = 0L,
                )
            )
        }
    }

    suspend fun deleteFlashcard(id: String) = withContext(Dispatchers.IO) {
        userDao.deleteFlashcard(id)
    }

    suspend fun checkStreakAchievement(streakDays: Int) = withContext(Dispatchers.IO) {
        if (streakDays >= 3) unlockAchievement("streak_3", System.currentTimeMillis())
    }

    suspend fun resetAllProgress() = withContext(Dispatchers.IO) {
        userDao.resetAllUserData()
        ensureAchievementsSeeded()
        ensureDefaultNoteCategories()
    }

    fun exportProgressJson(
        progress: List<LessonProgressEntity>,
        activities: List<DailyActivityEntity>,
        reviews: List<ReviewStateEntity>,
        bookmarks: List<BookmarkEntity>,
        notes: List<ReflectionNoteEntity>,
    ): String {
        val root = JSONObject()
        root.put("app", "Sullam Tafsir")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("completedLessons", JSONArray().apply {
            progress.filter { it.isCompleted }.forEach {
                put(JSONObject().put("lessonId", it.lessonId).put("accuracy", it.accuracyPercent))
            }
        })
        root.put("totalXp", activities.sumOf { it.xpEarned })
        root.put("reviewCount", reviews.size)
        root.put("bookmarkCount", bookmarks.size)
        root.put("noteCount", notes.size)
        return root.toString(2)
    }

    private suspend fun unlockAchievement(id: String, now: Long) {
        val existing = userDao.getAchievement(id) ?: return
        if (existing.unlockedAt == null) {
            userDao.upsertAchievement(existing.copy(unlockedAt = now))
        }
    }

    companion object {
        fun dayKey(millis: Long): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(Date(millis))
        }

        fun shortDayLabel(millis: Long): String {
            val fmt = SimpleDateFormat("E", Locale("ar"))
            return fmt.format(Date(millis))
        }

        fun computeMetrics(
            progress: List<LessonProgressEntity>,
            activities: List<DailyActivityEntity>,
            attempts: List<QuestionAttemptEntity>,
        ): ProgressMetrics {
            val activityMap = activities.associateBy { it.dayKey }
            val todayKey = dayKey(System.currentTimeMillis())
            val todayXp = activityMap[todayKey]?.xpEarned ?: 0
            val totalXp = activities.sumOf { it.xpEarned }

            // Compute consecutive active streak ending today or yesterday
            var streak = 0
            val cal = Calendar.getInstance()
            val hasToday = (activityMap[todayKey]?.xpEarned ?: 0) > 0
            if (!hasToday) cal.add(Calendar.DAY_OF_YEAR, -1)
            for (i in 0 until 365) {
                val k = dayKey(cal.timeInMillis)
                if ((activityMap[k]?.xpEarned ?: 0) > 0) {
                    streak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                } else {
                    break
                }
            }

            // Last 7 days XP chart
            val chart = mutableListOf<Pair<String, Int>>()
            val c = Calendar.getInstance()
            c.add(Calendar.DAY_OF_YEAR, -6)
            repeat(7) {
                val k = dayKey(c.timeInMillis)
                val label = shortDayLabel(c.timeInMillis)
                chart += label to (activityMap[k]?.xpEarned ?: 0)
                c.add(Calendar.DAY_OF_YEAR, 1)
            }

            val completedCount = progress.count { it.isCompleted }
            val accuracy = if (attempts.isEmpty()) 0 else {
                val avg = attempts.take(50).map { it.score }.average()
                (avg * 100.0).toInt().coerceIn(0, 100)
            }

            return ProgressMetrics(
                totalXp = totalXp,
                todayXp = todayXp,
                streakDays = streak,
                completedLessons = completedCount,
                accuracyPercent = accuracy,
                last7DaysXp = chart,
            )
        }

        /**
         * Single source of truth for progress math across Home, Path, Course, Unit, and Progress screens.
         */
        fun computeRatio(
            lessons: List<LessonSummary>,
            progressMap: Map<String, LessonProgressEntity>,
        ): Float {
            val required = lessons.filter { it.isRequired }
            if (required.isEmpty()) return 0f
            val completed = required.count { progressMap[it.id]?.isCompleted == true }
            return completed.toFloat() / required.size.toFloat()
        }
    }
}
