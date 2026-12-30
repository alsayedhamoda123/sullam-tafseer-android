package com.example.core.content

import android.content.Context
import android.net.Uri
import com.example.core.database.ContentDao
import com.example.core.database.ContentPackEntity
import com.example.core.database.CourseEntity
import com.example.core.database.KnowledgeItemEntity
import com.example.core.database.LessonEntity
import com.example.core.database.UnitEntity
import com.example.core.model.ContentPackInfo
import com.example.core.model.CourseSummary
import com.example.core.model.ImportPreviewResult
import com.example.core.model.KnowledgeItemModel
import com.example.core.model.LessonDetail
import com.example.core.model.LessonSummary
import com.example.core.model.LocalizedText
import com.example.core.model.ParsedContentPack
import com.example.core.model.UnitSummary
import com.example.core.model.ValidationIssue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class ContentPackRepository(
    private val context: Context,
    private val contentDao: ContentDao,
) {
    private val packsDir: File
        get() = File(context.filesDir, "content-packs").apply { mkdirs() }

    private val stagingDir: File
        get() = File(context.cacheDir, "pack-staging").apply { mkdirs() }

    val packsFlow: Flow<List<ContentPackInfo>> = contentDao.observePacks().map { list ->
        list.map { it.toModel() }
    }

    val coursesFlow: Flow<List<CourseSummary>> = contentDao.observeCourses().map { list ->
        list.map { it.toModel() }
    }

    val allLessonsFlow: Flow<List<LessonSummary>> = contentDao.observeAllLessons().map { list ->
        list.map { it.toSummary() }
    }

    val allKnowledgeItemsFlow: Flow<List<KnowledgeItemModel>> =
        contentDao.observeAllKnowledgeItems().map { list ->
            list.map { it.toModel() }
        }

    fun observeCourse(courseId: String): Flow<CourseSummary?> =
        contentDao.observeCourse(courseId).map { it?.toModel() }

    fun observeUnitsForCourse(courseId: String): Flow<List<UnitSummary>> =
        contentDao.observeUnitsForCourse(courseId).map { list -> list.map { it.toModel() } }

    fun observeUnit(unitId: String): Flow<UnitSummary?> =
        contentDao.observeUnit(unitId).map { it?.toModel() }

    fun observeLessonsForCourse(courseId: String): Flow<List<LessonSummary>> =
        contentDao.observeLessonsForCourse(courseId).map { list -> list.map { it.toSummary() } }

    fun observeLessonsForUnit(unitId: String): Flow<List<LessonSummary>> =
        contentDao.observeLessonsForUnit(unitId).map { list -> list.map { it.toSummary() } }

    suspend fun getLessonDetail(lessonId: String): LessonDetail? = withContext(Dispatchers.IO) {
        val entity = contentDao.getLessonById(lessonId) ?: return@withContext null
        val pages = ContentPackParserAndValidator.parseLessonPages(entity.id, entity.pagesJson)
        LessonDetail(summary = entity.toSummary(), pages = pages)
    }

    suspend fun getAllLessonsWithDetail(): List<LessonDetail> = withContext(Dispatchers.IO) {
        emptyList() // Prefer observeAllLessons + getLessonDetail on demand
    }

    suspend fun getKnowledgeItem(id: String): KnowledgeItemModel? = withContext(Dispatchers.IO) {
        contentDao.getKnowledgeItemById(id)?.toModel()
    }

    /**
     * Purges any legacy demo packs (Al-Fatiha / Ad-Duha / Al-Ikhlas) and seeds
     * built-in asset packs (Juz Amma only) without wiping user progress.
     */
    suspend fun ensureBuiltInPackSeeded() = withContext(Dispatchers.IO) {
        // Clean out legacy demo packs if present from an older install
        listOf("sullam-tafsir-demo", "demo-pack", "fatiha-demo").forEach { legacyId ->
            if (contentDao.getPackById(legacyId) != null) {
                contentDao.deletePackAtomically(legacyId)
            }
        }

        val assetNames = runCatching {
            context.assets.list("content")
                ?.filter { it.endsWith(".json") || it.endsWith(".sullam") }
                ?.filterNot { it.contains("demo", ignoreCase = true) }
                .orEmpty()
        }.getOrDefault(emptyList())

        for (name in assetNames.sorted()) {
            runCatching {
                val bytes = context.assets.open("content/$name").use { it.readBytes() }
                val peekId = runCatching {
                    val raw = bytes.toString(Charsets.UTF_8)
                    val m = Regex(""""(packId|id)"\s*:\s*"([^"]+)"""").find(raw)
                    m?.groupValues?.getOrNull(2).orEmpty()
                }.getOrDefault("")
                if (peekId.isNotBlank() && contentDao.getPackById(peekId) != null) {
                    return@runCatching
                }
                val parsed = ContentPackParserAndValidator.parsePackBytes(
                    bytes = bytes,
                    fileName = name,
                    isBuiltIn = true,
                ).getOrThrow()
                if (contentDao.getPackById(parsed.packInfo.packId) == null) {
                    installParsedPack(parsed)
                }
            }
        }
    }

    /**
     * Step 1 of Atomic Import: Copy to staging, validate completely without touching Content DB.
     */
    suspend fun stageAndValidateUri(uri: Uri, displayName: String): ImportPreviewResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext ImportPreviewResult.Invalid(
                        errors = listOf(
                            ValidationIssue(
                                ValidationIssue.Severity.ERROR,
                                "file",
                                "تعذّرت قراءة الملف المختار.",
                            )
                        ),
                        message = "تعذّرت قراءة الملف المختار.",
                    )

                val stagedName = "staged_${System.currentTimeMillis()}_${displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
                val stagedFile = File(stagingDir, stagedName)
                stagedFile.writeBytes(bytes)

                val parsedResult = ContentPackParserAndValidator.parsePackBytes(
                    bytes = bytes,
                    fileName = displayName,
                    isBuiltIn = false,
                )
                if (parsedResult.isFailure) {
                    stagedFile.delete()
                    val ex = parsedResult.exceptionOrNull()
                    val issues = if (ex is PackValidationException) {
                        ex.issues
                    } else {
                        listOf(
                            ValidationIssue(
                                ValidationIssue.Severity.ERROR,
                                "parse",
                                ex?.message ?: "تنسيق الملف غير صالح.",
                            )
                        )
                    }
                    return@withContext ImportPreviewResult.Invalid(
                        errors = issues,
                        message = issues.firstOrNull()?.message ?: "الحزمة غير صالحة.",
                    )
                }

                val pack = parsedResult.getOrThrow()
                val existing = contentDao.getPackById(pack.packInfo.packId)
                ImportPreviewResult.Valid(
                    pack = pack,
                    isUpdate = existing != null,
                    existingVersion = existing?.version,
                    stagingFileName = stagedName,
                )
            }.getOrElse { err ->
                ImportPreviewResult.Invalid(
                    errors = listOf(
                        ValidationIssue(
                            ValidationIssue.Severity.ERROR,
                            "import",
                            err.message ?: "حدث خطأ أثناء فحص الحزمة.",
                        )
                    ),
                    message = err.message ?: "حدث خطأ أثناء فحص الحزمة.",
                )
            }
        }

    /**
     * Step 2 of Atomic Import: Commit staged pack into Content DB & app-private pack storage.
     * Rollbacks staging cleanly if anything fails.
     */
    suspend fun commitStagedPack(preview: ImportPreviewResult.Valid): Result<Unit> =
        withContext(Dispatchers.IO) {
            val stagedFile = File(stagingDir, preview.stagingFileName)
            runCatching {
                installParsedPack(preview.pack)
                val destDir = File(packsDir, "${preview.pack.packInfo.packId}/${preview.pack.packInfo.version}")
                destDir.mkdirs()
                if (stagedFile.exists()) {
                    stagedFile.copyTo(File(destDir, preview.stagingFileName), overwrite = true)
                    stagedFile.delete()
                }
            }.onFailure {
                stagedFile.delete()
            }
        }

    fun discardStagedPack(stagingFileName: String) {
        File(stagingDir, stagingFileName).delete()
    }

    suspend fun deletePack(packId: String) = withContext(Dispatchers.IO) {
        contentDao.deletePackAtomically(packId)
        File(packsDir, packId).deleteRecursively()
    }

    private suspend fun installParsedPack(parsed: ParsedContentPack) {
        val info = parsed.packInfo
        val packEntity = ContentPackEntity(
            packId = info.packId,
            titleAr = info.title.ar,
            titleEn = info.title.en,
            descriptionAr = info.description.ar,
            descriptionEn = info.description.en,
            version = info.version,
            schemaVersion = info.schemaVersion,
            author = info.author,
            isBuiltIn = info.isBuiltIn,
            courseCount = info.courseCount,
            unitCount = info.unitCount,
            lessonCount = info.lessonCount,
            installedAt = info.installedAt,
            sizeBytes = info.sizeBytes,
            license = info.license,
        )

        val courseEntities = parsed.courses.map { cb ->
            CourseEntity(
                id = cb.summary.id,
                packId = info.packId,
                titleAr = cb.summary.title.ar,
                titleEn = cb.summary.title.en,
                subtitleAr = cb.summary.subtitle.ar,
                subtitleEn = cb.summary.subtitle.en,
                descriptionAr = cb.summary.description.ar,
                descriptionEn = cb.summary.description.en,
                author = cb.summary.author,
                level = cb.summary.level,
                estimatedMinutes = cb.summary.estimatedMinutes,
                unitCount = cb.summary.unitCount,
                lessonCount = cb.summary.lessonCount,
                tagsCsv = cb.summary.tags.joinToString(","),
                orderIndex = cb.summary.order,
                trackId = cb.summary.trackId,
                category = cb.summary.category,
                colorKey = cb.summary.colorKey,
            )
        }

        val unitEntities = parsed.courses.flatMap { cb ->
            cb.units.map { ub ->
                UnitEntity(
                    id = ub.summary.id,
                    packId = info.packId,
                    courseId = ub.summary.courseId,
                    titleAr = ub.summary.title.ar,
                    titleEn = ub.summary.title.en,
                    descriptionAr = ub.summary.description.ar,
                    descriptionEn = ub.summary.description.en,
                    orderIndex = ub.summary.order,
                    lessonCount = ub.summary.lessonCount,
                )
            }
        }

        val lessonEntities = parsed.courses.flatMap { cb ->
            cb.units.flatMap { ub ->
                ub.lessons.map { lb ->
                    LessonEntity(
                        id = lb.summary.id,
                        packId = info.packId,
                        unitId = lb.summary.unitId,
                        courseId = lb.summary.courseId,
                        titleAr = lb.summary.title.ar,
                        titleEn = lb.summary.title.en,
                        orderIndex = lb.summary.order,
                        estimatedMinutes = lb.summary.estimatedMinutes,
                        isRequired = lb.summary.isRequired,
                        pageCount = lb.summary.pageCount,
                        pagesJson = lb.pagesJson,
                    )
                }
            }
        }

        val knowledgeEntities = parsed.knowledgeItems.map { ki ->
            KnowledgeItemEntity(
                id = ki.id,
                packId = info.packId,
                courseId = ki.courseId,
                title = ki.title,
                summary = ki.summary,
                surahName = ki.surahName,
                ayahRef = ki.ayahRef,
                domain = ki.domain,
                examplePrompt = ki.examplePrompt,
                exampleAnswer = ki.exampleAnswer,
                relatedLessonId = ki.relatedLessonId,
            )
        }

        contentDao.replacePackAtomically(
            pack = packEntity,
            courses = courseEntities,
            units = unitEntities,
            lessons = lessonEntities,
            knowledgeItems = knowledgeEntities,
        )
    }

    private fun ContentPackEntity.toModel() = ContentPackInfo(
        packId = packId,
        title = LocalizedText(titleAr, titleEn),
        description = LocalizedText(descriptionAr, descriptionEn),
        version = version,
        schemaVersion = schemaVersion,
        author = author,
        isBuiltIn = isBuiltIn,
        courseCount = courseCount,
        unitCount = unitCount,
        lessonCount = lessonCount,
        installedAt = installedAt,
        sizeBytes = sizeBytes,
        license = license,
    )

    private fun CourseEntity.toModel() = CourseSummary(
        id = id,
        packId = packId,
        title = LocalizedText(titleAr, titleEn),
        subtitle = LocalizedText(subtitleAr, subtitleEn),
        description = LocalizedText(descriptionAr, descriptionEn),
        author = author,
        level = level,
        estimatedMinutes = estimatedMinutes,
        unitCount = unitCount,
        lessonCount = lessonCount,
        tags = tagsCsv.split(",").filter { it.isNotBlank() },
        order = orderIndex,
        trackId = trackId,
        category = category,
        colorKey = colorKey,
    )

    private fun UnitEntity.toModel() = UnitSummary(
        id = id,
        courseId = courseId,
        title = LocalizedText(titleAr, titleEn),
        description = LocalizedText(descriptionAr, descriptionEn),
        order = orderIndex,
        lessonCount = lessonCount,
    )

    private fun LessonEntity.toSummary() = LessonSummary(
        id = id,
        unitId = unitId,
        courseId = courseId,
        title = LocalizedText(titleAr, titleEn),
        order = orderIndex,
        estimatedMinutes = estimatedMinutes,
        isRequired = isRequired,
        pageCount = pageCount,
    )

    private fun KnowledgeItemEntity.toModel() = KnowledgeItemModel(
        id = id,
        packId = packId,
        courseId = courseId,
        title = title,
        summary = summary,
        surahName = surahName,
        ayahRef = ayahRef,
        domain = domain,
        examplePrompt = examplePrompt,
        exampleAnswer = exampleAnswer,
        relatedLessonId = relatedLessonId,
    )
}
