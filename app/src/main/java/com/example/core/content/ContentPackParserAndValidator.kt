package com.example.core.content

import com.example.core.model.CategorizationItem
import com.example.core.model.ContentBlock
import com.example.core.model.ContentPackInfo
import com.example.core.model.CourseBundle
import com.example.core.model.CourseSummary
import com.example.core.model.KnowledgeItemModel
import com.example.core.model.LessonPage
import com.example.core.model.LessonSummary
import com.example.core.model.LessonWithRawJson
import com.example.core.model.LocalizedText
import com.example.core.model.MatchingPair
import com.example.core.model.ParsedContentPack
import com.example.core.model.PassageAyah
import com.example.core.model.QuestionDefinition
import com.example.core.model.QuestionOption
import com.example.core.model.UnitBundle
import com.example.core.model.UnitSummary
import com.example.core.model.ValidationIssue
import com.example.core.model.WordFocusEntry
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Parses and validates Sullam content packages in either:
 * 1) `.sullam` ZIP container (`manifest.json`, optional `checksums.json`, `courses/...` or `pack.json`)
 * 2) Direct JSON package file matching the Sullam Content Contract.
 *
 * Strictly zero-crash: unknown block/question types emit warnings and render safely as fallbacks.
 */
object ContentPackParserAndValidator {

    private const val MAX_SUPPORTED_SCHEMA = 2

    val supportedBlockTypes = setOf(
        "text", "richText", "heading", "list",
        "quranText", "quran_verse", "quran_passage", "quran_word_focus",
        "surah_theme", "language_note", "tafsir_excerpt", "reflection_prompt",
        "image", "audio", "youtube", "quote", "callout",
        "reflection", "summary", "divider", "table", "comparison",
    )

    val supportedQuestionTypes = setOf(
        // V1
        "single_choice", "singleChoice",
        "multiple_choice", "multipleChoice",
        "true_false", "trueFalse",
        "matching", "pair_matching", "matching_pairs",
        "word_to_meaning", "meaning_to_word",
        "fill_blank", "fillBlank",
        "flashcard_reveal", "flashcard",
        // V2
        "ordering",
        "word_bank", "wordBank",
        "drag_words", "drag_the_words",
        "categorization",
        "short_answer", "shortAnswer",
        "recall",
        "audio_choice", "audioChoice",
    )

    fun parsePackBytes(
        bytes: ByteArray,
        fileName: String,
        isBuiltIn: Boolean = false,
    ): Result<ParsedContentPack> {
        return runCatching {
            val isZip = fileName.endsWith(".sullam", ignoreCase = true) ||
                fileName.endsWith(".zip", ignoreCase = true) ||
                (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte())

            val rawJson: String
            val checksumIssues = mutableListOf<ValidationIssue>()

            if (isZip) {
                val entries = readZipEntries(bytes)
                val checksumsRaw = entries["checksums.json"]?.toString(Charsets.UTF_8)
                if (!checksumsRaw.isNullOrBlank()) {
                    checksumIssues += verifyChecksums(entries, checksumsRaw)
                    if (checksumIssues.any { it.severity == ValidationIssue.Severity.ERROR }) {
                        throw PackValidationException(checksumIssues)
                    }
                }
                rawJson = entries["pack.json"]?.toString(Charsets.UTF_8)
                    ?: entries["course.json"]?.toString(Charsets.UTF_8)
                    ?: entries.entries.firstOrNull { it.key.endsWith(".json") && !it.key.contains("manifest") && !it.key.contains("checksum") }
                        ?.value?.toString(Charsets.UTF_8)
                    ?: throw PackValidationException(
                        listOf(
                            ValidationIssue(
                                ValidationIssue.Severity.ERROR,
                                "archive",
                                "الحزمة المضغوطة لا تحتوي على ملف محتوى JSON صالح.",
                            )
                        )
                    )
            } else {
                rawJson = bytes.toString(Charsets.UTF_8)
            }

            val parsed = parsePackJson(rawJson, bytes.size.toLong(), isBuiltIn)
            if (checksumIssues.isNotEmpty()) {
                parsed.copy(warnings = parsed.warnings + checksumIssues)
            } else {
                parsed
            }
        }
    }

    fun parsePackJson(
        rawJson: String,
        sizeBytes: Long = rawJson.toByteArray(Charsets.UTF_8).size.toLong(),
        isBuiltIn: Boolean = false,
    ): ParsedContentPack {
        val root = JSONObject(rawJson)
        val errors = mutableListOf<ValidationIssue>()
        val warnings = mutableListOf<ValidationIssue>()

        val schemaVersionStr = root.optString("schemaVersion", "1.0")
        val majorSchema = schemaVersionStr.substringBefore(".").toIntOrNull() ?: 1
        if (majorSchema > MAX_SUPPORTED_SCHEMA) {
            errors += ValidationIssue(
                ValidationIssue.Severity.ERROR,
                "schemaVersion",
                "إصدار عقد المحتوى ($schemaVersionStr) أحدث من المدعوم في هذا الإصدار.",
            )
        }

        val packId = root.optString("packId", root.optString("id", "")).trim()
        if (packId.isEmpty()) {
            errors += ValidationIssue(
                ValidationIssue.Severity.ERROR,
                "packId",
                "المعرّف الأساسي للحزمة (packId) مفقود.",
            )
        }

        val packTitle = readLocalized(root, "title")
        if (packTitle.ar.isBlank() && packTitle.en.isBlank()) {
            errors += ValidationIssue(
                ValidationIssue.Severity.ERROR,
                "title",
                "عنوان الحزمة مفقود.",
            )
        }
        val packDesc = readLocalized(root, "description")
        val version = root.optString("version", root.optString("contentVersion", "1.0"))
        val author = root.optString("author", "منصة سُلَّم")
        val license = root.optString("license", "CC-BY-NC-4.0")

        val coursesArray = when {
            root.has("courses") -> root.optJSONArray("courses") ?: JSONArray()
            root.has("units") -> JSONArray().put(root) // Single-course package
            else -> JSONArray()
        }

        if (coursesArray.length() == 0) {
            errors += ValidationIssue(
                ValidationIssue.Severity.ERROR,
                "courses",
                "الحزمة لا تحتوي على أي كورس أو وحدة تعليمية.",
            )
        }

        val seenCourseIds = mutableSetOf<String>()
        val seenUnitIds = mutableSetOf<String>()
        val seenLessonIds = mutableSetOf<String>()
        val courses = mutableListOf<CourseBundle>()
        var totalUnits = 0
        var totalLessons = 0

        for (ci in 0 until coursesArray.length()) {
            val cObj = coursesArray.optJSONObject(ci) ?: continue
            val cId = cObj.optString("id", "course-${ci + 1}").trim()
            if (!seenCourseIds.add(cId)) {
                errors += ValidationIssue(
                    ValidationIssue.Severity.ERROR,
                    "courses[$ci].id",
                    "معرّف الكورس مكرر: $cId",
                )
            }
            val unitsArr = cObj.optJSONArray("units") ?: JSONArray()
            val unitBundles = mutableListOf<UnitBundle>()
            var courseLessonCount = 0

            for (ui in 0 until unitsArr.length()) {
                val uObj = unitsArr.optJSONObject(ui) ?: continue
                val uId = uObj.optString("id", "$cId-unit-${ui + 1}").trim()
                if (!seenUnitIds.add(uId)) {
                    errors += ValidationIssue(
                        ValidationIssue.Severity.ERROR,
                        "$cId › units[$ui].id",
                        "معرّف الوحدة مكرر: $uId",
                    )
                }
                val lessonsArr = uObj.optJSONArray("lessons") ?: JSONArray()
                val lessonBundles = mutableListOf<LessonWithRawJson>()

                for (li in 0 until lessonsArr.length()) {
                    val lObj = lessonsArr.optJSONObject(li) ?: continue
                    val lId = lObj.optString("id", "$uId-lesson-${li + 1}").trim()
                    if (!seenLessonIds.add(lId)) {
                        errors += ValidationIssue(
                            ValidationIssue.Severity.ERROR,
                            "$cId › $uId › lessons[$li].id",
                            "معرّف الدرس مكرر: $lId",
                        )
                    }
                    val pagesArr = lObj.optJSONArray("pages") ?: JSONArray()
                    validatePages(
                        pagesArr = pagesArr,
                        pathPrefix = "$cId › $uId › $lId",
                        errors = errors,
                        warnings = warnings,
                    )
                    lessonBundles += LessonWithRawJson(
                        summary = LessonSummary(
                            id = lId,
                            unitId = uId,
                            courseId = cId,
                            title = readLocalized(lObj, "title"),
                            order = lObj.optInt("order", lObj.optInt("sequence", li + 1)),
                            estimatedMinutes = lObj.optInt("estimatedMinutes", 6),
                            isRequired = lObj.optBoolean("isRequired", true),
                            pageCount = pagesArr.length(),
                        ),
                        pagesJson = pagesArr.toString(),
                    )
                    courseLessonCount++
                    totalLessons++
                }

                unitBundles += UnitBundle(
                    summary = UnitSummary(
                        id = uId,
                        courseId = cId,
                        title = readLocalized(uObj, "title"),
                        description = readLocalized(uObj, "description"),
                        order = uObj.optInt("order", ui + 1),
                        lessonCount = lessonBundles.size,
                    ),
                    lessons = lessonBundles,
                )
                totalUnits++
            }

            val tagsList = readStringList(cObj.optJSONArray("tags"))
            courses += CourseBundle(
                summary = CourseSummary(
                    id = cId,
                    packId = packId,
                    title = readLocalized(cObj, "title"),
                    subtitle = readLocalized(cObj, "subtitle"),
                    description = readLocalized(cObj, "description"),
                    author = cObj.optString("author", author),
                    level = cObj.optString("level", "beginner"),
                    estimatedMinutes = cObj.optInt("estimatedMinutes", courseLessonCount * 6),
                    unitCount = unitBundles.size,
                    lessonCount = courseLessonCount,
                    tags = tagsList,
                    order = cObj.optInt("order", ci + 1),
                    trackId = cObj.optString("trackId", if (cId.contains("juz-amma")) "juz-amma" else "beginners"),
                    category = cObj.optString("category", ""),
                    colorKey = cObj.optString("color", ""),
                ),
                units = unitBundles,
            )
        }

        val knowledgeList = mutableListOf<KnowledgeItemModel>()
        val kArr = root.optJSONArray("knowledgeItems") ?: JSONArray()
        for (ki in 0 until kArr.length()) {
            val kObj = kArr.optJSONObject(ki) ?: continue
            val kId = kObj.optString("id", "").trim()
            if (kId.isEmpty()) continue
            knowledgeList += KnowledgeItemModel(
                id = kId,
                packId = packId,
                courseId = kObj.optString("courseId", courses.firstOrNull()?.summary?.id ?: ""),
                title = readLocalized(kObj, "title").ar,
                summary = readLocalized(kObj, "summary").ar,
                surahName = kObj.optString("surahName", ""),
                ayahRef = kObj.optString("ayahRef", ""),
                domain = kObj.optString("domain", "quran-vocabulary"),
                examplePrompt = kObj.optString("examplePrompt", ""),
                exampleAnswer = kObj.optString("exampleAnswer", ""),
                relatedLessonId = kObj.optString("relatedLessonId", "").ifBlank { null },
            )
        }

        // Auto-extract vocabulary knowledge items from quran_word_focus blocks when not explicitly provided
        if (knowledgeList.isEmpty()) {
            val seenWords = mutableSetOf<String>()
            courses.forEach { cb ->
                cb.units.forEach { ub ->
                    ub.lessons.forEach { lb ->
                        val pages = runCatching { JSONArray(lb.pagesJson) }.getOrNull() ?: JSONArray()
                        for (pi in 0 until pages.length()) {
                            val pObj = pages.optJSONObject(pi) ?: continue
                            val blocks = pObj.optJSONArray("blocks") ?: continue
                            for (bi in 0 until blocks.length()) {
                                val bObj = blocks.optJSONObject(bi) ?: continue
                                if (bObj.optString("type") == "quran_word_focus") {
                                    val word = bObj.optString("word", "").trim()
                                    val meaning = bObj.optString("revealedMeaning", "").trim()
                                    if (word.isNotEmpty() && meaning.isNotEmpty() && seenWords.add(word)) {
                                        val kId = "wf_${cb.summary.id}_${seenWords.size}"
                                        knowledgeList += KnowledgeItemModel(
                                            id = kId,
                                            packId = packId,
                                            courseId = cb.summary.id,
                                            title = word,
                                            summary = meaning,
                                            surahName = ub.summary.title.ar,
                                            ayahRef = bObj.optString("contextAyah", ""),
                                            domain = "quran-vocabulary",
                                            examplePrompt = "ما معنى قوله تعالى: «$word»؟",
                                            exampleAnswer = meaning,
                                            relatedLessonId = lb.summary.id,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (errors.isNotEmpty()) {
            throw PackValidationException(errors)
        }

        val info = ContentPackInfo(
            packId = packId,
            title = packTitle,
            description = packDesc,
            version = version,
            schemaVersion = schemaVersionStr,
            author = author,
            isBuiltIn = isBuiltIn,
            courseCount = courses.size,
            unitCount = totalUnits,
            lessonCount = totalLessons,
            installedAt = System.currentTimeMillis(),
            sizeBytes = sizeBytes,
            license = license,
        )

        return ParsedContentPack(
            packInfo = info,
            courses = courses,
            knowledgeItems = knowledgeList,
            warnings = warnings,
        )
    }

    private fun validatePages(
        pagesArr: JSONArray,
        pathPrefix: String,
        errors: MutableList<ValidationIssue>,
        warnings: MutableList<ValidationIssue>,
    ) {
        if (pagesArr.length() == 0) {
            warnings += ValidationIssue(
                ValidationIssue.Severity.WARNING,
                pathPrefix,
                "الدرس لا يحتوي على صفحات بعد.",
            )
            return
        }
        val seenPageIds = mutableSetOf<String>()
        for (pi in 0 until pagesArr.length()) {
            val pObj = pagesArr.optJSONObject(pi) ?: continue
            val pId = pObj.optString("id", "page-${pi + 1}").trim()
            if (!seenPageIds.add(pId)) {
                errors += ValidationIssue(
                    ValidationIssue.Severity.ERROR,
                    "$pathPrefix › $pId",
                    "معرّف الصفحة مكرر: $pId",
                )
            }
            val pType = pObj.optString("type", "content")
            val blocks = pObj.optJSONArray("blocks") ?: JSONArray()
            for (bi in 0 until blocks.length()) {
                val bObj = blocks.optJSONObject(bi) ?: continue
                val bType = bObj.optString("type", "")
                if (bType !in supportedBlockTypes) {
                    warnings += ValidationIssue(
                        ValidationIssue.Severity.WARNING,
                        "$pathPrefix › $pId › blk-${bi + 1}",
                        "نوع بلوك غير معروف ($bType) — سيُعرض كعنصر آمن غير مدعوم.",
                    )
                }
            }
            if (pType == "exercise" || pType == "question") {
                val qObj = pObj.optJSONObject("question")
                if (qObj != null) {
                    val qType = qObj.optString("type", "")
                    if (qType !in supportedQuestionTypes) {
                        warnings += ValidationIssue(
                            ValidationIssue.Severity.WARNING,
                            "$pathPrefix › $pId › question",
                            "نوع سؤال غير مدعوم ($qType) — سيُعرض كبديل آمن.",
                        )
                    }
                } else {
                    val flatType = pObj.optString("questionType", "")
                    if (flatType.isBlank()) {
                        errors += ValidationIssue(
                            ValidationIssue.Severity.ERROR,
                            "$pathPrefix › $pId",
                            "صفحة التدريب تفتقد كائن السؤال (question).",
                        )
                    } else if (flatType !in supportedQuestionTypes) {
                        warnings += ValidationIssue(
                            ValidationIssue.Severity.WARNING,
                            "$pathPrefix › $pId › questionType",
                            "نوع سؤال غير مدعوم ($flatType) — سيُعرض كبديل آمن.",
                        )
                    }
                }
            }
        }
    }

    fun parseLessonPages(lessonId: String, pagesJson: String): List<LessonPage> {
        val arr = runCatching { JSONArray(pagesJson) }.getOrElse { return emptyList() }
        val result = mutableListOf<LessonPage>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val blocksArr = obj.optJSONArray("blocks") ?: JSONArray()
            val blocks = mutableListOf<ContentBlock>()
            for (bi in 0 until blocksArr.length()) {
                val bObj = blocksArr.optJSONObject(bi) ?: continue
                blocks += parseBlock(bObj, bi)
            }
            val nestedQ = obj.optJSONObject("question")
            val flatQType = obj.optString("questionType", "")
            val rawType = obj.optString(
                "type",
                if ((nestedQ != null || flatQType.isNotBlank()) && blocks.isEmpty()) "exercise" else "content",
            )
            val questionDef = when {
                nestedQ != null -> parseQuestion(nestedQ)
                flatQType.isNotBlank() || rawType == "question" -> parseFlatQuestionPage(obj, lessonId, i)
                else -> null
            }
            result += LessonPage(
                id = obj.optString("id", "$lessonId-p${i + 1}"),
                lessonId = lessonId,
                order = obj.optInt("order", i + 1),
                type = if (rawType == "question") "exercise" else rawType,
                title = readLocalized(obj, "title"),
                blocks = blocks.sortedBy { it.order },
                question = questionDef,
            )
        }
        return result.sortedBy { it.order }
    }

    private fun parseFlatQuestionPage(obj: JSONObject, lessonId: String, index: Int): QuestionDefinition {
        val qTypeRaw = obj.optString("questionType", obj.optString("type", "single_choice"))
        val normalizedType = if (qTypeRaw == "matching_pairs") "matching" else qTypeRaw
        val synthetic = JSONObject(obj.toString())
        synthetic.put("id", obj.optString("id", "$lessonId-q${index + 1}"))
        synthetic.put("type", normalizedType)
        if (!synthetic.has("prompt") && obj.has("questionPrompt")) {
            synthetic.put("prompt", obj.opt("questionPrompt"))
        }
        if (obj.has("explanation") && !synthetic.has("feedback")) {
            val exp = obj.optString("explanation", "")
            synthetic.put(
                "feedback",
                JSONObject()
                    .put("explanation", exp)
                    .put("correct", "أحسنت! هذا هو المعنى الدقيق في سياق الآية.")
                    .put("incorrect", "تأمّل المعنى الموضح أدناه وحاول ترسيخه في ذهنك.")
            )
        }
        return parseQuestion(synthetic)
    }

    private fun parseBlock(obj: JSONObject, index: Int): ContentBlock {
        val type = obj.optString("type", "text")
        val nested = obj.optJSONObject(type)
            ?: obj.optJSONObject("content")
            ?: obj.optJSONObject("quranText")
            ?: obj

        val focusWordsArr = nested.optJSONArray("focusWords") ?: obj.optJSONArray("focusWords") ?: JSONArray()
        val focusWords = (0 until focusWordsArr.length()).mapNotNull { idx ->
            val fw = focusWordsArr.optJSONObject(idx) ?: return@mapNotNull null
            WordFocusEntry(
                word = fw.optString("word", ""),
                meaning = fw.optString("meaning", ""),
                note = fw.optString("note", ""),
            )
        }

        val passageArr = nested.optJSONArray("ayahs") ?: obj.optJSONArray("ayahs") ?: JSONArray()
        val passageAyahs = (0 until passageArr.length()).mapNotNull { idx ->
            val pa = passageArr.optJSONObject(idx) ?: return@mapNotNull null
            PassageAyah(
                number = pa.optInt("number", idx + 1),
                arabicText = pa.optString("arabicText", ""),
                tafsirText = pa.optString("tafsirText", ""),
                isHighlighted = pa.optBoolean("isHighlighted", false),
            )
        }

        val rowsArr = nested.optJSONArray("rows") ?: JSONArray()
        val rows = (0 until rowsArr.length()).mapNotNull { rIdx ->
            val row = rowsArr.optJSONArray(rIdx) ?: return@mapNotNull null
            readStringList(row)
        }

        val leftObj = nested.optJSONObject("left")
        val rightObj = nested.optJSONObject("right")

        return ContentBlock(
            id = obj.optString("id", "blk-${index + 1}"),
            order = obj.optInt("order", index + 1),
            type = type,
            text = readLocalized(nested, "text").ar.ifBlank { readLocalized(obj, "text").ar },
            richTextHtml = nested.optString("richTextHtml", nested.optString("html", "")),
            level = nested.optInt("level", 3),
            items = readStringList(nested.optJSONArray("items")),
            ordered = nested.optBoolean("ordered", false),
            surahId = nested.optInt("surahId", nested.optInt("surahNumber", 0)),
            surahName = nested.optString("surahName", ""),
            ayahRange = nested.optString("ayahRange", nested.optString("ayahNumber", "")),
            arabicText = nested.optString("arabicText", nested.optString("uthmanicText", "")),
            tafsirText = nested.optString("tafsirText", nested.optString("meaningSummary", "")),
            focusWords = focusWords,
            passageAyahs = passageAyahs,
            source = nested.optString("source", nested.optString("sourceBook", "")),
            title = readLocalized(nested, "title").ar.ifBlank { readLocalized(obj, "title").ar },
            variant = nested.optString("variant", "info"),
            prompt = nested.optString("prompt", ""),
            subtext = nested.optString("subtext", ""),
            bullets = readStringList(nested.optJSONArray("bullets")),
            imageUrl = nested.optString("url", nested.optString("imageUrl", "")),
            caption = nested.optString("caption", ""),
            altText = nested.optString("altText", ""),
            audioUrl = nested.optString("audioUrl", nested.optString("url", "")),
            transcript = nested.optString("transcript", ""),
            youtubeVideoId = nested.optString("videoId", nested.optString("youtubeVideoId", "")),
            tableHeaders = readStringList(nested.optJSONArray("headers")),
            tableRows = rows,
            leftLabel = leftObj?.optString("label", "") ?: "",
            leftItems = readStringList(leftObj?.optJSONArray("items")),
            rightLabel = rightObj?.optString("label", "") ?: "",
            rightItems = readStringList(rightObj?.optJSONArray("items")),
            fallbackText = obj.optString("fallbackText", ""),
            theme = nested.optString("theme", ""),
            keyTopics = readStringList(nested.optJSONArray("keyTopics")),
            word = nested.optString("word", ""),
            wordRoot = nested.optString("root", ""),
            revealedMeaning = nested.optString("revealedMeaning", ""),
            contextAyah = nested.optString("contextAyah", ""),
            note = nested.optString("note", ""),
            guidance = nested.optString("guidance", ""),
            scholar = nested.optString("scholar", ""),
            sourceBook = nested.optString("sourceBook", ""),
        )
    }

    private fun parseQuestion(obj: JSONObject): QuestionDefinition {
        val optionsArr = obj.optJSONArray("options") ?: JSONArray()
        val options = (0 until optionsArr.length()).mapNotNull { i ->
            val o = optionsArr.optJSONObject(i) ?: return@mapNotNull null
            QuestionOption(
                id = o.optString("id", "opt-$i"),
                text = readLocalized(o, "text").ar,
                isCorrect = o.optBoolean("isCorrect", false),
            )
        }

        val pairsArr = obj.optJSONArray("matchingPairs") ?: JSONArray()
        val pairs = (0 until pairsArr.length()).mapNotNull { i ->
            val p = pairsArr.optJSONObject(i) ?: return@mapNotNull null
            MatchingPair(
                id = p.optString("id", "pair-$i"),
                left = p.optString("left", ""),
                right = p.optString("right", ""),
            )
        }

        val catItemsArr = obj.optJSONArray("categoryItems") ?: JSONArray()
        val catItems = (0 until catItemsArr.length()).mapNotNull { i ->
            val ci = catItemsArr.optJSONObject(i) ?: return@mapNotNull null
            CategorizationItem(
                id = ci.optString("id", "cat-$i"),
                text = ci.optString("text", ""),
                category = ci.optString("category", ""),
            )
        }

        val fbObj = obj.optJSONObject("feedback")
        val evalObj = obj.optJSONObject("evaluation")

        val answerKeys = readStringList(obj.optJSONArray("answerKey"))
            .ifEmpty { options.filter { it.isCorrect }.map { it.id } }

        val acceptedValues = readStringList(evalObj?.optJSONArray("acceptedValues"))
            .ifEmpty { readStringList(obj.optJSONArray("acceptedValues")) }
            .ifEmpty {
                val ca = obj.optString("correctAnswer", "")
                if (ca.isNotBlank()) listOf(ca) else emptyList()
            }

        return QuestionDefinition(
            id = obj.optString("id", "q-${System.nanoTime()}"),
            type = obj.optString("type", "single_choice"),
            prompt = readLocalized(obj, "prompt").ar,
            subPrompt = obj.optString("subPrompt", ""),
            audioUrl = obj.optString("audioUrl", ""),
            audioLabel = obj.optString("audioLabel", ""),
            options = options,
            correctAnswer = obj.optString("correctAnswer", answerKeys.firstOrNull() ?: ""),
            answerKeys = answerKeys,
            acceptedValues = acceptedValues,
            matchingPairs = pairs,
            orderingItems = readStringList(obj.optJSONArray("orderingItems")),
            template = obj.optString("template", ""),
            wordBank = readStringList(obj.optJSONArray("wordBank")),
            blankAnswers = readStringList(obj.optJSONArray("blankAnswers")),
            categories = readStringList(obj.optJSONArray("categories")),
            categoryItems = catItems,
            evaluationMode = evalObj?.optString("mode", "")?.ifBlank { null }
                ?: obj.optString("evaluationMode", defaultEvaluationMode(obj.optString("type", "single_choice"))),
            hint = obj.optString("hint", ""),
            feedbackCorrect = fbObj?.optString("correct", "") ?: "",
            feedbackIncorrect = fbObj?.optString("incorrect", "") ?: "",
            feedbackPartial = fbObj?.optString("partial", "") ?: "",
            explanation = fbObj?.optString("explanation", "") ?: "",
            points = obj.optInt("points", 10),
            difficulty = obj.optInt("difficulty", 1),
            required = obj.optBoolean("required", true),
            retryAllowed = obj.optBoolean("retryAllowed", true),
            knowledgeItemIds = readStringList(obj.optJSONArray("knowledgeItemIds"))
                .ifEmpty {
                    val concept = obj.optString("concept", "")
                    if (concept.isNotBlank()) listOf(concept) else emptyList()
                },
            randomizeOptions = obj.optBoolean("randomizeOptions", false),
            linkedLessonId = fbObj?.optString("linkedLessonId", "")?.ifBlank { null },
        )
    }

    private fun defaultEvaluationMode(qType: String): String = when (qType) {
        "multiple_choice", "multipleChoice" -> "multiSelect"
        "ordering" -> "ordering"
        "fill_blank", "fillBlank", "short_answer", "shortAnswer" -> "normalizedText"
        "matching", "pair_matching", "matching_pairs" -> "matching"
        "categorization" -> "categorization"
        "word_bank", "wordBank", "drag_words", "drag_the_words" -> "wordBank"
        "flashcard", "flashcard_reveal", "recall" -> "selfAssess"
        else -> "exactMatch"
    }

    private fun readLocalized(obj: JSONObject, key: String): LocalizedText {
        val raw = obj.opt(key) ?: return LocalizedText.EMPTY
        return when (raw) {
            is JSONObject -> LocalizedText(
                ar = raw.optString("ar", ""),
                en = raw.optString("en", ""),
            )
            is String -> LocalizedText(ar = raw)
            else -> LocalizedText(ar = raw.toString())
        }
    }

    private fun readStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val v = arr.optString(i, "")
            v.takeIf { it.isNotEmpty() }
        }
    }

    private fun readZipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val map = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && !entry.name.contains("..")) {
                    map[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return map
    }

    private fun verifyChecksums(
        entries: Map<String, ByteArray>,
        checksumsRaw: String,
    ): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        val obj = runCatching { JSONObject(checksumsRaw) }.getOrNull() ?: return issues
        val keys = obj.keys()
        while (keys.hasNext()) {
            val path = keys.next()
            val expected = obj.optString(path, "").lowercase()
            val data = entries[path]
            if (data == null) {
                issues += ValidationIssue(
                    ValidationIssue.Severity.ERROR,
                    "checksums.$path",
                    "ملف مفقود مشار إليه في التحقق: $path",
                )
            } else {
                val actual = sha256Hex(data)
                if (expected.isNotBlank() && actual != expected) {
                    issues += ValidationIssue(
                        ValidationIssue.Severity.ERROR,
                        "checksums.$path",
                        "تلف في سلامة الملف (SHA-256 غير مطابق): $path",
                    )
                }
            }
        }
        return issues
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}

class PackValidationException(val issues: List<ValidationIssue>) :
    Exception(issues.firstOrNull()?.message ?: "خطأ في التحقق من صحة الحزمة")
