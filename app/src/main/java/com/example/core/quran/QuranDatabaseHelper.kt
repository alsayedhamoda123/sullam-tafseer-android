package com.example.core.quran

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Manages the separate read-only Quran SQLite database (`quran_content.db`)
 * copied from `assets/quran/quran_content.db` on first open (completely isolated
 * from `sullam_user.db` so Quran/tafsir updates never risk user data).
 *
 * Also manages read-only handles to user-downloaded on-demand tafsir SQLite packs
 * stored under `filesDir/tafsir_packs/{sourceId}.db`.
 */
class QuranDatabaseHelper(
    private val context: Context,
) {
    private val initMutex = Mutex()
    private var bundledDb: SQLiteDatabase? = null
    private val packDbCache = ConcurrentHashMap<String, SQLiteDatabase>()

    companion object {
        private const val ASSET_PATH = "quran/quran_content.db"
        private const val DB_FILE_NAME = "quran_content.db"
        private const val PACK_DIR_NAME = "tafsir_packs"
        private const val BUNDLED_SCHEMA_MARKER = "1"
        private const val PREF_FILE = "quran_asset_meta"
        private const val KEY_COPIED_MARKER = "copied_marker"
    }

    fun getPacksDir(): File = File(context.filesDir, PACK_DIR_NAME).apply { mkdirs() }

    fun getPackDbFile(sourceId: String): File = File(getPacksDir(), "$sourceId.db")

    fun getPackStagingFile(sourceId: String): File = File(getPacksDir(), "$sourceId.staging.db")

    private fun getBundledDbFile(): File = context.getDatabasePath(DB_FILE_NAME)

    suspend fun openBundledDb(): SQLiteDatabase = withContext(Dispatchers.IO) {
        bundledDb?.takeIf { it.isOpen }?.let { return@withContext it }
        initMutex.withLock {
            bundledDb?.takeIf { it.isOpen }?.let { return@withLock it }
            val target = getBundledDbFile()
            target.parentFile?.mkdirs()
            val prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
            val marker = prefs.getString(KEY_COPIED_MARKER, "")

            if (!target.exists() || target.length() < 1024 || marker != BUNDLED_SCHEMA_MARKER) {
                copyAssetToFile(target)
                prefs.edit().putString(KEY_COPIED_MARKER, BUNDLED_SCHEMA_MARKER).apply()
            }

            SQLiteDatabase.openDatabase(
                target.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            ).also { bundledDb = it }
        }
    }

    private fun copyAssetToFile(target: File) {
        val temp = File(target.parentFile, "${target.name}.tmp")
        context.assets.open(ASSET_PATH).use { input ->
            FileOutputStream(temp).use { output ->
                val buffer = ByteArray(32 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                }
                output.fd.sync()
            }
        }
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
    }

    suspend fun openPackDbOrNull(sourceId: String): SQLiteDatabase? = withContext(Dispatchers.IO) {
        val file = getPackDbFile(sourceId)
        if (!file.exists() || file.length() < 4096) {
            closePackDb(sourceId)
            return@withContext null
        }
        packDbCache[sourceId]?.takeIf { it.isOpen }?.let { return@withContext it }
        runCatching {
            SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            ).also { packDbCache[sourceId] = it }
        }.getOrNull()
    }

    fun closePackDb(sourceId: String) {
        packDbCache.remove(sourceId)?.let { db ->
            runCatching { if (db.isOpen) db.close() }
        }
    }

    fun deletePackFiles(sourceId: String): Boolean {
        closePackDb(sourceId)
        val main = getPackDbFile(sourceId)
        val staging = getPackStagingFile(sourceId)
        val a = if (main.exists()) main.delete() else true
        val b = if (staging.exists()) staging.delete() else true
        return a && b
    }

    fun listInstalledPackIds(): Set<String> {
        return packDbCache.keys.toMutableSet().apply {
            getPacksDir().listFiles()?.forEach { file ->
                if (file.name.endsWith(".db") && !file.name.endsWith(".staging.db") && file.length() >= 4096) {
                    add(file.name.removeSuffix(".db"))
                }
            }
        }
    }

    fun closeAll() {
        packDbCache.values.forEach { db -> runCatching { if (db.isOpen) db.close() } }
        packDbCache.clear()
        bundledDb?.let { db -> runCatching { if (db.isOpen) db.close() } }
        bundledDb = null
    }
}
