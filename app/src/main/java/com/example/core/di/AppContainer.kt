package com.example.core.di

import android.content.Context
import com.example.core.common.NetworkMonitor
import com.example.core.content.ContentPackRepository
import com.example.core.database.ContentDatabase
import com.example.core.database.UserDatabase
import com.example.core.learning.UserProgressRepository
import com.example.core.preferences.PreferencesRepository

/**
 * Clean, lightweight Constructor Injection container shared across the app.
 * Keeps layers cleanly testable and decoupled from UI/Compose.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepository(appContext)
    }

    val contentDatabase: ContentDatabase by lazy {
        ContentDatabase.build(appContext)
    }

    val userDatabase: UserDatabase by lazy {
        UserDatabase.build(appContext)
    }

    val contentPackRepository: ContentPackRepository by lazy {
        ContentPackRepository(appContext, contentDatabase.contentDao())
    }

    val userProgressRepository: UserProgressRepository by lazy {
        UserProgressRepository(userDatabase.userDao())
    }

    val networkMonitor: NetworkMonitor by lazy {
        NetworkMonitor(appContext)
    }

    val quranDatabaseHelper: com.example.core.quran.QuranDatabaseHelper by lazy {
        com.example.core.quran.QuranDatabaseHelper(appContext)
    }

    val quranRepository: com.example.core.quran.QuranRepository by lazy {
        com.example.core.quran.QuranRepository(quranDatabaseHelper, userDatabase.quranUserDao())
    }

    val tafsirDownloadManager: com.example.core.quran.TafsirDownloadManager by lazy {
        com.example.core.quran.TafsirDownloadManager(appContext, quranDatabaseHelper, userDatabase.quranUserDao())
    }
}
