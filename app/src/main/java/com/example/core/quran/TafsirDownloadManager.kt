package com.example.core.quran

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.core.database.QuranUserDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Coordinates WorkManager download jobs and local deletion for on-demand tafsir packs.
 */
class TafsirDownloadManager(
    private val context: Context,
    private val dbHelper: QuranDatabaseHelper,
    private val quranUserDao: QuranUserDao,
) {
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }

    fun enqueueDownload(source: TafsirSourceInfo, expectedSha256: String = "") {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<TafsirDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    TafsirDownloadWorker.KEY_SOURCE_ID to source.id,
                    TafsirDownloadWorker.KEY_URL_TEMPLATE to source.urlTemplate,
                    TafsirDownloadWorker.KEY_FORMAT_TYPE to source.formatType,
                    TafsirDownloadWorker.KEY_EXPECTED_SHA256 to expectedSha256,
                ),
            )
            .addTag(source.id)
            .build()

        workManager.enqueueUniqueWork(
            TafsirDownloadWorker.uniqueWorkName(source.id),
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    fun cancelDownload(sourceId: String) {
        workManager.cancelUniqueWork(TafsirDownloadWorker.uniqueWorkName(sourceId))
    }

    suspend fun deleteDownloadedPack(sourceId: String) = withContext(Dispatchers.IO) {
        cancelDownload(sourceId)
        dbHelper.deletePackFiles(sourceId)
        quranUserDao.deleteDownloadedPack(sourceId)
    }
}
