package com.example.core.quran

import com.example.core.common.ArabicNormalizer
import com.example.core.database.AyahReflectionEntity
import com.example.core.database.DownloadedTafsirPackEntity
import com.example.core.database.QuranBookmarkEntity
import com.example.core.database.QuranUserDao
import com.example.core.database.SeenWordEntity
import com.example.core.database.WordLessonProgressEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Single repository providing off-main-thread (`Dispatchers.IO`) access to:
 * - Read-only Quran surahs, ayahs, words (stable ID `surah:ayah:position`)
 * - Lazy single-tab Tafsir reads (bundled + WorkManager-downloaded packs)
 * - Diacritic-insensitive FTS4 search across ayahs, words, and tafsirs
 * - Duolingo-style word lessons (each Surah = Unit, 5–7 gharib words = Lesson)
 * - Non-repeating post-session new word candidate selection
 * - JSON export of gharib words and their verbatim source meanings
 */
class QuranRepository(
    private val dbHelper: QuranDatabaseHelper,
    private val quranUserDao: QuranUserDao,
) {
    companion object {
        const val NO_SINGLE_WORD_MEANING = "لا يوجد معنى مفرد في المصدر"
        const val UNAVAILABLE_LABEL = "غير متوفر"
        const val DEFAULT_TAFSIR_ID = "muyassar"
        const val TADABBUR_TAB_ID = "tadabbur"
    }

    @Volatile
    private var cachedSurahs: List<SurahInfo>? = null

    @Volatile
    private var cachedSources: List<TafsirSourceInfo>? = null

    val quranBookmarksFlow: Flow<List<QuranBookmarkEntity>> = quranUserDao.observeQuranBookmarks()
    val wordLessonProgressFlow: Flow<List<WordLessonProgressEntity>> = quranUserDao.observeWordLessonProgress()
    val downloadedPacksFlow: Flow<List<DownloadedTafsirPackEntity>> = quranUserDao.observeDownloadedPacks()
    val seenWordsFlow: Flow<List<SeenWordEntity>> = quranUserDao.observeSeenWords()
    val allReflectionsFlow: Flow<List<AyahReflectionEntity>> = quranUserDao.observeAllAyahReflections()

    fun observeAyahReflection(surah: Int, ayah: Int): Flow<AyahReflectionEntity?> =
        quranUserDao.observeAyahReflection(surah, ayah)

    suspend fun getAllSurahs(): List<SurahInfo> = withContext(Dispatchers.IO) {
        cachedSurahs?.let { return@withContext it }
        val db = dbHelper.openBundledDb()
        val list = mutableListOf<SurahInfo>()
        db.rawQuery(
            "SELECT id, name_ar, name_en, revelation_type, ayah_count, bismillah_pre FROM surahs ORDER BY id ASC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    SurahInfo(
                        id = c.getInt(0),
                        nameAr = c.getString(1),
                        nameEn = c.getString(2),
                        revelationType = c.getString(3),
                        ayahCount = c.getInt(4),
                        bismillahPre = c.getInt(5) == 1,
                    ),
                )
            }
        }
        cachedSurahs = list
        list
    }

    suspend fun getSurah(surahId: Int): SurahInfo? =
        getAllSurahs().firstOrNull { it.id == surahId }

    suspend fun getTafsirSources(): List<TafsirSourceInfo> = withContext(Dispatchers.IO) {
        cachedSources?.let { return@withContext it }
        val db = dbHelper.openBundledDb()
        val list = mutableListOf<TafsirSourceInfo>()
        db.rawQuery(
            """
            SELECT id, name_ar, author_ar, is_bundled, is_default, repo_url,
                   pinned_commit, license_note, approx_size_mb, slug,
                   format_type, url_template, sort_order
            FROM tafsir_sources ORDER BY sort_order ASC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    TafsirSourceInfo(
                        id = c.getString(0),
                        nameAr = c.getString(1),
                        authorAr = c.getString(2),
                        isBundled = c.getInt(3) == 1,
                        isDefault = c.getInt(4) == 1,
                        repoUrl = c.getString(5),
                        pinnedCommit = c.getString(6),
                        licenseNote = c.getString(7),
                        approxSizeMb = c.getDouble(8),
                        slug = c.getString(9),
                        formatType = c.getString(10),
                        urlTemplate = c.getString(11),
                        sortOrder = c.getInt(12),
                    ),
                )
            }
        }
        cachedSources = list
        list
    }

    suspend fun getAyahsForSurah(surah: Int): List<AyahInfo> = withContext(Dispatchers.IO) {
        val db = dbHelper.openBundledDb()
        val list = mutableListOf<AyahInfo>()
        db.rawQuery(
            "SELECT surah, ayah, text_uthmani, text_plain_norm FROM ayahs WHERE surah = ? ORDER BY ayah ASC",
            arrayOf(surah.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    AyahInfo(
                        surah = c.getInt(0),
                        ayah = c.getInt(1),
                        textUthmani = c.getString(2),
                        textPlainNorm = c.getString(3),
                    ),
                )
            }
        }
        list
    }

    suspend fun getWordsForAyah(surah: Int, ayah: Int): List<AyahWordInfo> = withContext(Dispatchers.IO) {
        val db = dbHelper.openBundledDb()
        val list = mutableListOf<AyahWordInfo>()
        db.rawQuery(
            """
            SELECT id, surah, ayah, word_position, word_text, word_norm,
                   meaning, meaning_source, meaning_phrase
            FROM ayah_words
            WHERE surah = ? AND ayah = ?
            ORDER BY word_position ASC
            """.trimIndent(),
            arrayOf(surah.toString(), ayah.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                list.add(readWordRow(c))
            }
        }
        list
    }

    suspend fun getWordDetail(wordId: String, preferredTafsirId: String = DEFAULT_TAFSIR_ID): WordDetailData? =
        withContext(Dispatchers.IO) {
            val db = dbHelper.openBundledDb()
            val target = db.rawQuery(
                """
                SELECT id, surah, ayah, word_position, word_text, word_norm,
                       meaning, meaning_source, meaning_phrase
                FROM ayah_words WHERE id = ? LIMIT 1
                """.trimIndent(),
                arrayOf(wordId),
            ).use { c ->
                if (c.moveToFirst()) readWordRow(c) else null
            } ?: return@withContext null

            val surahName = getSurah(target.surah)?.nameAr ?: "سورة ${target.surah}"
            val ayahText = db.rawQuery(
                "SELECT text_uthmani FROM ayahs WHERE surah = ? AND ayah = ? LIMIT 1",
                arrayOf(target.surah.toString(), target.ayah.toString()),
            ).use { c -> if (c.moveToFirst()) c.getString(0) else "" }

            val ayahWords = getWordsForAyah(target.surah, target.ayah)
            val idx = ayahWords.indexOfFirst { it.id == target.id }
            val prevWord = if (idx > 0) ayahWords[idx - 1] else findAdjacentWordAcrossAyah(target.surah, target.ayah, next = false)
            val nextWord = if (idx in 0 until ayahWords.lastIndex) ayahWords[idx + 1] else findAdjacentWordAcrossAyah(target.surah, target.ayah, next = true)

            val fallbackTafsir = if (!target.hasSourceMeaning) {
                loadSingleTafsir(preferredTafsirId, target.surah, target.ayah)
            } else {
                null
            }
            val fallbackAvail = fallbackTafsir as? TafsirLoadState.Available
                ?: if (!target.hasSourceMeaning) {
                    loadSingleTafsir(DEFAULT_TAFSIR_ID, target.surah, target.ayah) as? TafsirLoadState.Available
                } else {
                    null
                }

            WordDetailData(
                word = target,
                surahName = surahName,
                ayahText = ayahText,
                ayahWords = ayahWords,
                ayahTafsirFallback = fallbackAvail?.text,
                ayahTafsirSourceName = fallbackAvail?.sourceName,
                previousWord = prevWord,
                nextWord = nextWord,
            )
        }

    private suspend fun findAdjacentWordAcrossAyah(surah: Int, ayah: Int, next: Boolean): AyahWordInfo? =
        withContext(Dispatchers.IO) {
            val db = dbHelper.openBundledDb()
            val query = if (next) {
                """
                SELECT id, surah, ayah, word_position, word_text, word_norm,
                       meaning, meaning_source, meaning_phrase
                FROM ayah_words
                WHERE (surah = ? AND ayah > ?) OR (surah > ?)
                ORDER BY surah ASC, ayah ASC, word_position ASC LIMIT 1
                """.trimIndent()
            } else {
                """
                SELECT id, surah, ayah, word_position, word_text, word_norm,
                       meaning, meaning_source, meaning_phrase
                FROM ayah_words
                WHERE (surah = ? AND ayah < ?) OR (surah < ?)
                ORDER BY surah DESC, ayah DESC, word_position DESC LIMIT 1
                """.trimIndent()
            }
            db.rawQuery(query, arrayOf(surah.toString(), ayah.toString(), surah.toString())).use { c ->
                if (c.moveToFirst()) readWordRow(c) else null
            }
        }

    /**
     * Lazy-loads a SINGLE tafsir entry for a SINGLE `(sourceId, surah, ayah)`.
     * Never preloads all tafsirs simultaneously!
     */
    suspend fun loadSingleTafsir(sourceId: String, surah: Int, ayah: Int): TafsirLoadState =
        withContext(Dispatchers.IO) {
            val sources = getTafsirSources()
            val src = sources.firstOrNull { it.id == sourceId }
                ?: return@withContext TafsirLoadState.Unavailable(sourceId, sourceId, UNAVAILABLE_LABEL)

            if (src.isBundled) {
                val db = dbHelper.openBundledDb()
                val text = db.rawQuery(
                    "SELECT text FROM tafsir_entries WHERE source_id = ? AND surah = ? AND ayah = ? LIMIT 1",
                    arrayOf(sourceId, surah.toString(), ayah.toString()),
                ).use { c -> if (c.moveToFirst()) c.getString(0) else null }

                if (text.isNullOrBlank()) {
                    TafsirLoadState.Unavailable(src.id, src.nameAr, UNAVAILABLE_LABEL)
                } else {
                    TafsirLoadState.Available(src.id, src.nameAr, src.authorAr, text)
                }
            } else {
                val packDb = dbHelper.openPackDbOrNull(src.id)
                    ?: return@withContext TafsirLoadState.NeedsDownload(src)
                val text = packDb.rawQuery(
                    "SELECT text FROM tafsir_entries WHERE source_id = ? AND surah = ? AND ayah = ? LIMIT 1",
                    arrayOf(src.id, surah.toString(), ayah.toString()),
                ).use { c -> if (c.moveToFirst()) c.getString(0) else null }

                if (text.isNullOrBlank()) {
                    TafsirLoadState.Unavailable(src.id, src.nameAr, UNAVAILABLE_LABEL)
                } else {
                    TafsirLoadState.Available(src.id, src.nameAr, src.authorAr, text)
                }
            }
        }

    /**
     * Diacritic-insensitive FTS4 search using the exact same Arabic normalization
     * rules used while building `quran_content.db`.
     */
    suspend fun search(query: String, scope: QuranSearchScope, limit: Int = 60): List<QuranSearchHit> =
        withContext(Dispatchers.IO) {
            val ftsQuery = buildSafeFtsQuery(query) ?: return@withContext emptyList()
            val surahNames = getAllSurahs().associateBy({ it.id }, { it.nameAr })
            val db = dbHelper.openBundledDb()

            when (scope) {
                QuranSearchScope.AYAHS -> {
                    val hits = mutableListOf<QuranSearchHit>()
                    db.rawQuery(
                        """
                        SELECT a.surah, a.ayah, a.text_uthmani
                        FROM ayahs_fts f
                        JOIN ayahs a ON a.id = f.docid
                        WHERE ayahs_fts MATCH ?
                        LIMIT ?
                        """.trimIndent(),
                        arrayOf(ftsQuery, limit.toString()),
                    ).use { c ->
                        while (c.moveToNext()) {
                            val s = c.getInt(0)
                            val a = c.getInt(1)
                            val txt = c.getString(2)
                            val name = surahNames[s] ?: "سورة $s"
                            hits.add(
                                QuranSearchHit(
                                    id = "ayah_${s}_$a",
                                    scope = QuranSearchScope.AYAHS,
                                    surah = s,
                                    ayah = a,
                                    surahName = name,
                                    title = "سورة $name — الآية $a",
                                    snippet = txt,
                                ),
                            )
                        }
                    }
                    hits
                }

                QuranSearchScope.WORDS -> {
                    val hits = mutableListOf<QuranSearchHit>()
                    db.rawQuery(
                        """
                        SELECT w.id, w.surah, w.ayah, w.word_text, w.meaning, w.meaning_source
                        FROM words_fts f
                        JOIN ayah_words w ON w.row_id = f.docid
                        WHERE words_fts MATCH ?
                        ORDER BY CASE WHEN w.meaning IS NOT NULL THEN 0 ELSE 1 END, w.surah ASC, w.ayah ASC
                        LIMIT ?
                        """.trimIndent(),
                        arrayOf(ftsQuery, limit.toString()),
                    ).use { c ->
                        while (c.moveToNext()) {
                            val id = c.getString(0)
                            val s = c.getInt(1)
                            val a = c.getInt(2)
                            val wordText = c.getString(3)
                            val meaning = c.getString(4)
                            val src = c.getString(5)
                            val name = surahNames[s] ?: "سورة $s"
                            hits.add(
                                QuranSearchHit(
                                    id = "word_$id",
                                    scope = QuranSearchScope.WORDS,
                                    surah = s,
                                    ayah = a,
                                    surahName = name,
                                    title = "$wordText  ($name: $a)",
                                    snippet = if (!meaning.isNullOrBlank()) meaning else NO_SINGLE_WORD_MEANING,
                                    wordId = id,
                                    sourceName = src,
                                ),
                            )
                        }
                    }
                    hits
                }

                QuranSearchScope.TAFSIR -> {
                    val hits = mutableListOf<QuranSearchHit>()
                    val sourceNames = getTafsirSources().associateBy({ it.id }, { it.nameAr })
                    db.rawQuery(
                        """
                        SELECT t.source_id, t.surah, t.ayah, t.text
                        FROM tafsir_fts f
                        JOIN tafsir_entries t ON t.id = f.docid
                        WHERE tafsir_fts MATCH ?
                        LIMIT ?
                        """.trimIndent(),
                        arrayOf(ftsQuery, limit.toString()),
                    ).use { c ->
                        while (c.moveToNext()) {
                            val srcId = c.getString(0)
                            val s = c.getInt(1)
                            val a = c.getInt(2)
                            val txt = c.getString(3)
                            val name = surahNames[s] ?: "سورة $s"
                            val srcName = sourceNames[srcId] ?: srcId
                            hits.add(
                                QuranSearchHit(
                                    id = "taf_${srcId}_${s}_$a",
                                    scope = QuranSearchScope.TAFSIR,
                                    surah = s,
                                    ayah = a,
                                    surahName = name,
                                    title = "$srcName • $name: $a",
                                    snippet = txt.take(180),
                                    sourceId = srcId,
                                    sourceName = srcName,
                                ),
                            )
                        }
                    }
                    // Also search inside downloaded offline tafsir packs!
                    if (hits.size < limit) {
                        val remaining = limit - hits.size
                        for (packId in dbHelper.listInstalledPackIds()) {
                            val pDb = dbHelper.openPackDbOrNull(packId) ?: continue
                            val srcName = sourceNames[packId] ?: packId
                            runCatching {
                                pDb.rawQuery(
                                    """
                                    SELECT t.source_id, t.surah, t.ayah, t.text
                                    FROM tafsir_fts f
                                    JOIN tafsir_entries t ON t.id = f.docid
                                    WHERE tafsir_fts MATCH ?
                                    LIMIT ?
                                    """.trimIndent(),
                                    arrayOf(ftsQuery, remaining.toString()),
                                ).use { c ->
                                    while (c.moveToNext()) {
                                        val s = c.getInt(1)
                                        val a = c.getInt(2)
                                        val txt = c.getString(3)
                                        val name = surahNames[s] ?: "سورة $s"
                                        hits.add(
                                            QuranSearchHit(
                                                id = "taf_${packId}_${s}_$a",
                                                scope = QuranSearchScope.TAFSIR,
                                                surah = s,
                                                ayah = a,
                                                surahName = name,
                                                title = "$srcName • $name: $a",
                                                snippet = txt.take(180),
                                                sourceId = packId,
                                                sourceName = srcName,
                                            ),
                                        )
                                    }
                                }
                            }
                            if (hits.size >= limit) break
                        }
                    }
                    hits.take(limit)
                }
            }
        }

    /**
     * Converts any Arabic user query (with or without diacritics / hamza variants)
     * into a safe FTS4 prefix query so partial matches work cleanly.
     */
    fun buildSafeFtsQuery(rawQuery: String): String? {
        val norm = ArabicNormalizer.normalize(rawQuery)
        if (norm.isBlank()) return null
        val tokens = norm.split(" ")
            .map { it.trim().replace("\"", "").replace("*", "") }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null
        return tokens.joinToString(" ") { "$it*" }
    }

    /**
     * Builds Duolingo-style word lesson units:
     * - Each Surah with gharib words (from `siraaj`) is a Unit.
     * - Words are grouped deterministically into lessons of 5–7 words (never tiny orphan lessons!).
     * - Lesson states follow sequential progression: COMPLETED -> AVAILABLE -> LOCKED.
     */
    suspend fun buildWordLessonUnits(
        surahFilterIds: Set<Int>? = null,
    ): List<WordLessonUnit> = withContext(Dispatchers.IO) {
        val db = dbHelper.openBundledDb()
        val surahs = getAllSurahs().filter { surahFilterIds == null || it.id in surahFilterIds }
        val progressMap = quranUserDao.observeWordLessonProgress().first().associateBy { it.lessonId }

        val wordsBySurah = mutableMapOf<Int, MutableList<AyahWordInfo>>()
        db.rawQuery(
            """
            SELECT id, surah, ayah, word_position, word_text, word_norm,
                   meaning, meaning_source, meaning_phrase
            FROM ayah_words
            WHERE meaning IS NOT NULL AND meaning != ''
            ORDER BY surah ASC, ayah ASC, word_position ASC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val w = readWordRow(c)
                if (surahFilterIds == null || w.surah in surahFilterIds) {
                    wordsBySurah.getOrPut(w.surah) { mutableListOf() }.add(w)
                }
            }
        }

        val units = mutableListOf<WordLessonUnit>()
        for (surah in surahs) {
            val gharibWords = wordsBySurah[surah.id].orEmpty()
            if (gharibWords.isEmpty()) continue

            val chunks = chunkIntoLessons5to7(gharibWords)
            var previousCompleted = true
            val lessons = chunks.mapIndexed { idx, words ->
                val lessonId = "wl_${surah.id}_$idx"
                val prog = progressMap[lessonId]
                val isCompleted = prog?.isCompleted == true
                val state = when {
                    isCompleted -> WordLessonState.COMPLETED
                    previousCompleted -> WordLessonState.AVAILABLE
                    else -> WordLessonState.LOCKED
                }
                previousCompleted = isCompleted
                WordLesson(
                    id = lessonId,
                    surah = surah.id,
                    surahName = surah.nameAr,
                    lessonIndex = idx,
                    titleAr = "الدرس ${idx + 1} • ${words.size} كلمات",
                    words = words,
                    state = state,
                    wordsViewedCount = prog?.wordsViewedCount ?: 0,
                )
            }
            units.add(
                WordLessonUnit(
                    surah = surah,
                    lessons = lessons,
                    completedCount = lessons.count { it.state == WordLessonState.COMPLETED },
                    totalWordsCount = gharibWords.size,
                ),
            )
        }
        units
    }

    /**
     * Groups a surah's gharib words into chunks of 5–7 where possible.
     * E.g., 12 -> [6, 6], 8 -> [4, 4] or [8] -> [5, 3]? Better: sizes stay balanced inside 5..7 for n >= 10.
     */
    internal fun chunkIntoLessons5to7(words: List<AyahWordInfo>): List<List<AyahWordInfo>> {
        val n = words.size
        if (n <= 7) return listOf(words)
        val groupCount = (n + 5) / 6 // target ~6 words per lesson
        val baseSize = n / groupCount
        val extra = n % groupCount
        val result = mutableListOf<List<AyahWordInfo>>()
        var cursor = 0
        for (i in 0 until groupCount) {
            val size = baseSize + if (i < extra) 1 else 0
            result.add(words.subList(cursor, (cursor + size).coerceAtMost(n)))
            cursor += size
        }
        return result
    }

    suspend fun saveWordLessonProgress(
        lessonId: String,
        surah: Int,
        lessonIndex: Int,
        wordsViewedCount: Int,
        totalWords: Int,
        isCompleted: Boolean,
    ) {
        quranUserDao.upsertWordLessonProgress(
            WordLessonProgressEntity(
                lessonId = lessonId,
                surah = surah,
                lessonIndex = lessonIndex,
                isCompleted = isCompleted,
                wordsViewedCount = wordsViewedCount.coerceAtMost(totalWords),
                totalWords = totalWords,
                completedAt = if (isCompleted) System.currentTimeMillis() else null,
            ),
        )
    }

    /**
     * Selects the next unseen gharib word for the post-session «معنى جديد» card.
     * - Never repeats a word until the ENTIRE pool is exhausted (then cycles cleanly).
     * - Prefers shorter, widely-read surahs (Juz Amma + Al-Fatiha) first for learner delight!
     */
    suspend fun pickNextUnseenWord(): PostSessionWordCandidate? = withContext(Dispatchers.IO) {
        val db = dbHelper.openBundledDb()
        val seenIds = quranUserDao.getAllSeenWordIds().toSet()

        val allIds = mutableListOf<String>()
        db.rawQuery(
            """
            SELECT id FROM ayah_words
            WHERE meaning IS NOT NULL AND meaning != ''
            ORDER BY CASE WHEN surah = 1 THEN 0 WHEN surah >= 78 THEN 1 ELSE 2 END,
                     surah ASC, ayah ASC, word_position ASC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) allIds.add(c.getString(0))
        }
        if (allIds.isEmpty()) return@withContext null

        val chosenId = allIds.firstOrNull { it !in seenIds } ?: run {
            // Pool exhausted: clear seen list and restart from the first word cleanly
            quranUserDao.clearSeenWords()
            allIds.first()
        }

        val detail = getWordDetail(chosenId) ?: return@withContext null
        val meaning = detail.word.meaning ?: return@withContext null
        PostSessionWordCandidate(
            wordId = detail.word.id,
            surah = detail.word.surah,
            ayah = detail.word.ayah,
            surahName = detail.surahName,
            wordText = detail.word.wordText,
            ayahText = detail.ayahText,
            meaning = meaning,
            meaningSource = detail.word.meaningSource ?: "السراج في بيان غريب القرآن",
        )
    }

    suspend fun getWordCandidateById(wordId: String): PostSessionWordCandidate? = withContext(Dispatchers.IO) {
        val detail = getWordDetail(wordId) ?: return@withContext null
        val meaning = detail.word.meaning ?: return@withContext null
        PostSessionWordCandidate(
            wordId = detail.word.id,
            surah = detail.word.surah,
            ayah = detail.word.ayah,
            surahName = detail.surahName,
            wordText = detail.word.wordText,
            ayahText = detail.ayahText,
            meaning = meaning,
            meaningSource = detail.word.meaningSource ?: "السراج في بيان غريب القرآن",
        )
    }

    suspend fun markWordSeen(wordId: String, action: String) {
        quranUserDao.upsertSeenWord(
            SeenWordEntity(
                wordId = wordId,
                seenAt = System.currentTimeMillis(),
                action = action,
            ),
        )
    }

    suspend fun toggleQuranBookmark(
        surah: Int,
        ayah: Int,
        wordId: String? = null,
        noteText: String = "",
    ): Boolean {
        val existing = quranUserDao.getQuranBookmark(surah, ayah)
        return if (existing != null) {
            quranUserDao.deleteQuranBookmark(existing.id)
            false
        } else {
            quranUserDao.upsertQuranBookmark(
                QuranBookmarkEntity(
                    id = "qb_${surah}_$ayah",
                    surah = surah,
                    ayah = ayah,
                    wordId = wordId,
                    noteText = noteText,
                    createdAt = System.currentTimeMillis(),
                ),
            )
            true
        }
    }

    suspend fun deleteQuranBookmark(id: String) = quranUserDao.deleteQuranBookmark(id)

    suspend fun saveAyahReflection(surah: Int, ayah: Int, text: String) {
        val clean = text.trim()
        val id = "ref_${surah}_$ayah"
        if (clean.isEmpty()) {
            quranUserDao.deleteAyahReflection(id)
        } else {
            quranUserDao.upsertAyahReflection(
                AyahReflectionEntity(
                    id = id,
                    surah = surah,
                    ayah = ayah,
                    text = clean,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    /**
     * Exports all gharib words with their verbatim source meanings and stable
     * `surah:ayah:position` IDs as UTF-8 JSON for interoperability with the companion app.
     */
    suspend fun exportWordsJson(): String = withContext(Dispatchers.IO) {
        val db = dbHelper.openBundledDb()
        val surahNames = getAllSurahs().associateBy({ it.id }, { it.nameAr })
        val arr = JSONArray()
        db.rawQuery(
            """
            SELECT w.id, w.surah, w.ayah, w.word_position, w.word_text,
                   w.meaning, w.meaning_source, w.meaning_phrase, a.text_uthmani
            FROM ayah_words w
            JOIN ayahs a ON a.surah = w.surah AND a.ayah = w.ayah
            WHERE w.meaning IS NOT NULL AND w.meaning != ''
            ORDER BY w.surah ASC, w.ayah ASC, w.word_position ASC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val surah = c.getInt(1)
                val obj = JSONObject().apply {
                    put("id", c.getString(0)) // stable ID: surah:ayah:position
                    put("surah", surah)
                    put("surahName", surahNames[surah] ?: "سورة $surah")
                    put("ayah", c.getInt(2))
                    put("position", c.getInt(3))
                    put("word", c.getString(4))
                    put("meaning", c.getString(5))
                    put("source", c.getString(6) ?: "")
                    put("phrase", c.getString(7) ?: "")
                    put("ayahText", c.getString(8))
                }
                arr.put(obj)
            }
        }
        val root = JSONObject().apply {
            put("schemaVersion", 1)
            put("exportedAt", System.currentTimeMillis())
            put("totalWords", arr.length())
            put("sourceAttribution", "السراج في بيان غريب القرآن عبر hanafiakh/tafsir-api (commit 101f8c59c4a40aff083f498a26a438d43fb7231a)")
            put("words", arr)
        }
        root.toString(2)
    }

    private fun readWordRow(c: android.database.Cursor): AyahWordInfo {
        return AyahWordInfo(
            id = c.getString(0),
            surah = c.getInt(1),
            ayah = c.getInt(2),
            wordPosition = c.getInt(3),
            wordText = c.getString(4),
            wordNorm = c.getString(5),
            meaning = c.getString(6),
            meaningSource = c.getString(7),
            meaningPhrase = c.getString(8),
        )
    }
}
