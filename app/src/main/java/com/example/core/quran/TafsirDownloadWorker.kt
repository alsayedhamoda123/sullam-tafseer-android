package com.example.core.quran

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.core.common.ArabicNormalizer
import com.example.core.database.DownloadedTafsirPackEntity
import com.example.core.database.UserDatabase
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * WorkManager worker that downloads a large tafsir pack on demand from its pinned
 * GitHub commit (114 surahs), with:
 * - Real live progress (`surah/114`)
 * - Resumable checkpointing (skips already-downloaded surahs inside staging DB)
 * - HTTP Range support for direct single-file URLs if configured
 * - SHA-256 checksum computation & optional expected-checksum verification
 * - External-content FTS4 index rebuild for full offline search
 * - Atomic move into `filesDir/tafsir_packs/{sourceId}.db`
 */
class TafsirDownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_SOURCE_ID = "source_id"
        const val KEY_URL_TEMPLATE = "url_template"
        const val KEY_FORMAT_TYPE = "format_type"
        const val KEY_EXPECTED_SHA256 = "expected_sha256"
        const val KEY_PROGRESS = "progress_percent"
        const val KEY_DOWNLOADED_SURAHS = "downloaded_surahs"
        const val KEY_ERROR = "error_message"
        private const val TOTAL_SURAHS = 114

        fun uniqueWorkName(sourceId: String): String = "tafsir_download_$sourceId"
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val sourceId = inputData.getString(KEY_SOURCE_ID).orEmpty()
        val urlTemplate = inputData.getString(KEY_URL_TEMPLATE).orEmpty()
        val formatType = inputData.getString(KEY_FORMAT_TYPE).orEmpty()
        val expectedSha256 = inputData.getString(KEY_EXPECTED_SHA256).orEmpty()

        if (sourceId.isBlank() || urlTemplate.isBlank()) {
            return@withContext Result.failure(workDataOf(KEY_ERROR to "بيانات مصدر التفسير غير مكتملة"))
        }

        val dbHelper = QuranDatabaseHelper(applicationContext)
        val userDao = UserDatabase.build(applicationContext).quranUserDao()
        val finalFile = dbHelper.getPackDbFile(sourceId)
        val stagingFile = dbHelper.getPackStagingFile(sourceId)

        var stagingDb: SQLiteDatabase? = null
        try {
            stagingDb = openOrCreateStagingDb(stagingFile)
            val completedSurahs = readCompletedSurahs(stagingDb)

            updateStatus(
                userDao = userDao,
                sourceId = sourceId,
                status = "downloading",
                progress = (completedSurahs.size * 100) / TOTAL_SURAHS,
                filePath = finalFile.absolutePath,
                sha256 = "",
                sizeBytes = stagingFile.length(),
                downloadedSurahs = completedSurahs.size,
            )

            // Support optional single-file download with HTTP Range resume
            if (!urlTemplate.contains("{surah}")) {
                val singleFile = File(dbHelper.getPacksDir(), "$sourceId.json.part")
                downloadSingleFileWithRange(urlTemplate, singleFile)
                val sha = computeSha256(singleFile)
                if (expectedSha256.isNotBlank() && !sha.equals(expectedSha256, ignoreCase = true)) {
                    singleFile.delete()
                    return@withContext failAndRecord(userDao, sourceId, finalFile, "فشل التحقق من سلامة الملف (SHA-256)")
                }
                singleFile.delete()
            }

            val digest = MessageDigest.getInstance("SHA-256")
            for (surah in 1..TOTAL_SURAHS) {
                if (isStopped) {
                    updateStatus(
                        userDao, sourceId, "paused",
                        (completedSurahs.size * 100) / TOTAL_SURAHS,
                        finalFile.absolutePath, "", stagingFile.length(), completedSurahs.size,
                    )
                    return@withContext Result.retry()
                }
                if (completedSurahs.contains(surah)) {
                    continue
                }

                val url = urlTemplate.replace("{surah}", surah.toString())
                val rawBytes = fetchBytesWithRetry(url)
                    ?: return@withContext failAndRecord(
                        userDao = userDao,
                        sourceId = sourceId,
                        finalFile = finalFile,
                        message = "تعذّر تنزيل السورة $surah — يمكنك المتابعة لاحقاً",
                        downloadedSurahs = completedSurahs.size,
                        stagingSize = stagingFile.length(),
                    )
                digest.update(rawBytes)
                val rawText = rawBytes.toString(Charsets.UTF_8)
                val entries = parseSurahEntries(rawText, formatType, surah)

                stagingDb.beginTransaction()
                try {
                    val insertEntry = stagingDb.compileStatement(
                        "INSERT OR REPLACE INTO tafsir_entries(source_id, surah, ayah, text, text_norm) VALUES (?, ?, ?, ?, ?)",
                    )
                    for ((ayahNum, text) in entries) {
                        insertEntry.clearBindings()
                        insertEntry.bindString(1, sourceId)
                        insertEntry.bindLong(2, surah.toLong())
                        insertEntry.bindLong(3, ayahNum.toLong())
                        insertEntry.bindString(4, text)
                        insertEntry.bindString(5, ArabicNormalizer.normalize(text))
                        insertEntry.executeInsert()
                    }
                    stagingDb.execSQL(
                        "INSERT OR REPLACE INTO completed_surahs(surah) VALUES (?)",
                        arrayOf(surah),
                    )
                    stagingDb.setTransactionSuccessful()
                } finally {
                    stagingDb.endTransaction()
                }

                completedSurahs.add(surah)
                val percent = (completedSurahs.size * 100) / TOTAL_SURAHS
                setProgress(
                    workDataOf(
                        KEY_SOURCE_ID to sourceId,
                        KEY_PROGRESS to percent,
                        KEY_DOWNLOADED_SURAHS to completedSurahs.size,
                    ),
                )
                if (completedSurahs.size % 3 == 0 || completedSurahs.size == TOTAL_SURAHS) {
                    updateStatus(
                        userDao = userDao,
                        sourceId = sourceId,
                        status = "downloading",
                        progress = percent,
                        filePath = finalFile.absolutePath,
                        sha256 = "",
                        sizeBytes = stagingFile.length(),
                        downloadedSurahs = completedSurahs.size,
                    )
                }
            }

            // Build external-content FTS4 index for fast offline search
            stagingDb.execSQL("INSERT INTO tafsir_fts(tafsir_fts) VALUES('rebuild')")
            stagingDb.execSQL("INSERT INTO tafsir_fts(tafsir_fts) VALUES('optimize')")
            stagingDb.execSQL(
                "INSERT OR REPLACE INTO meta(key, value) VALUES ('source_id', ?)",
                arrayOf(sourceId),
            )
            stagingDb.execSQL(
                "INSERT OR REPLACE INTO meta(key, value) VALUES ('completed_surahs', ?)",
                arrayOf(completedSurahs.size.toString()),
            )
            val contentHash = computeSha256(stagingFile)
            stagingDb.execSQL(
                "INSERT OR REPLACE INTO meta(key, value) VALUES ('sha256', ?)",
                arrayOf(contentHash),
            )
            stagingDb.close()
            stagingDb = null

            if (expectedSha256.isNotBlank() && !contentHash.equals(expectedSha256, ignoreCase = true)) {
                stagingFile.delete()
                return@withContext failAndRecord(userDao, sourceId, finalFile, "تعارض في بصمة التحقق SHA-256")
            }

            dbHelper.closePackDb(sourceId)
            if (finalFile.exists()) finalFile.delete()
            if (!stagingFile.renameTo(finalFile)) {
                stagingFile.copyTo(finalFile, overwrite = true)
                stagingFile.delete()
            }

            val finalSha = computeSha256(finalFile)
            updateStatus(
                userDao = userDao,
                sourceId = sourceId,
                status = "completed",
                progress = 100,
                filePath = finalFile.absolutePath,
                sha256 = finalSha,
                sizeBytes = finalFile.length(),
                downloadedSurahs = TOTAL_SURAHS,
            )

            Result.success(
                workDataOf(
                    KEY_SOURCE_ID to sourceId,
                    KEY_PROGRESS to 100,
                    KEY_DOWNLOADED_SURAHS to TOTAL_SURAHS,
                ),
            )
        } catch (t: Throwable) {
            stagingDb?.close()
            failAndRecord(
                userDao = userDao,
                sourceId = sourceId,
                finalFile = finalFile,
                message = t.message ?: "خطأ غير متوقع أثناء التنزيل",
            )
        } finally {
            runCatching { stagingDb?.close() }
        }
    }

    private suspend fun failAndRecord(
        userDao: com.example.core.database.QuranUserDao,
        sourceId: String,
        finalFile: File,
        message: String,
        downloadedSurahs: Int = 0,
        stagingSize: Long = 0L,
    ): Result {
        updateStatus(
            userDao = userDao,
            sourceId = sourceId,
            status = "failed",
            progress = (downloadedSurahs * 100) / TOTAL_SURAHS,
            filePath = finalFile.absolutePath,
            sha256 = "",
            sizeBytes = stagingSize,
            downloadedSurahs = downloadedSurahs,
        )
        return Result.failure(workDataOf(KEY_ERROR to message, KEY_SOURCE_ID to sourceId))
    }

    private suspend fun updateStatus(
        userDao: com.example.core.database.QuranUserDao,
        sourceId: String,
        status: String,
        progress: Int,
        filePath: String,
        sha256: String,
        sizeBytes: Long,
        downloadedSurahs: Int,
    ) {
        userDao.upsertDownloadedPack(
            DownloadedTafsirPackEntity(
                sourceId = sourceId,
                status = status,
                progressPercent = progress.coerceIn(0, 100),
                filePath = filePath,
                sha256 = sha256,
                sizeBytes = sizeBytes,
                downloadedSurahs = downloadedSurahs,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    private fun openOrCreateStagingDb(file: File): SQLiteDatabase {
        file.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        db.execSQL("CREATE TABLE IF NOT EXISTS meta(key TEXT PRIMARY KEY, value TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS completed_surahs(surah INTEGER PRIMARY KEY)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tafsir_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                source_id TEXT NOT NULL,
                surah INTEGER NOT NULL,
                ayah INTEGER NOT NULL,
                text TEXT NOT NULL,
                text_norm TEXT NOT NULL,
                UNIQUE(source_id, surah, ayah)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tafsir_sa ON tafsir_entries(surah, ayah)")
        db.execSQL(
            """
            CREATE VIRTUAL TABLE IF NOT EXISTS tafsir_fts USING fts4(
                content="tafsir_entries",
                text_norm
            )
            """.trimIndent(),
        )
        return db
    }

    private fun readCompletedSurahs(db: SQLiteDatabase): MutableSet<Int> {
        val set = mutableSetOf<Int>()
        db.rawQuery("SELECT surah FROM completed_surahs", null).use { c ->
            while (c.moveToNext()) set.add(c.getInt(0))
        }
        return set
    }

    private fun fetchBytesWithRetry(url: String): ByteArray? {
        repeat(3) { attempt ->
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "SullamTafsir-Android/1.0")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        return resp.body?.bytes()
                    }
                    if (resp.code == 404) {
                        // Some sources (e.g., asbab-nuzul) omit surahs with no narrations
                        return "[]".toByteArray(Charsets.UTF_8)
                    }
                }
            } catch (_: Throwable) {
                if (attempt == 2) return null
            }
        }
        return null
    }

    private fun downloadSingleFileWithRange(url: String, target: File) {
        val existingBytes = if (target.exists()) target.length() else 0L
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", "SullamTafsir-Android/1.0")
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }
        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val append = resp.code == 206 && existingBytes > 0L
            val body = resp.body ?: error("Empty download body")
            body.byteStream().use { input ->
                FileOutputStream(target, append).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                    }
                }
            }
        }
    }

    internal fun parseSurahEntries(
        rawJson: String,
        formatType: String,
        fallbackSurah: Int,
    ): List<Pair<Int, String>> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        val result = mutableListOf<Pair<Int, String>>()

        if (formatType == "hanafi_surah" || trimmed.startsWith("{")) {
            val obj = JSONObject(trimmed)
            val arr = obj.optJSONArray("ayahs") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val ayah = item.optInt("ayah", 0)
                val text = item.optString("tafsir", "").trim()
                if (ayah > 0 && text.isNotEmpty()) {
                    result.add(ayah to text)
                }
            }
        } else {
            val arr = JSONArray(trimmed)
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val s = item.optInt("surah", fallbackSurah)
                if (s != fallbackSurah) continue
                val ayah = item.optInt("ayah", 0)
                val text = item.optString("text", "").trim()
                if (ayah > 0 && text.isNotEmpty()) {
                    result.add(ayah to text)
                }
            }
        }
        return result
    }

    private fun computeSha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(32 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
