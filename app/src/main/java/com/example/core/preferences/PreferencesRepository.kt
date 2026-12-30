package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.designsystem.theme.QuranFontScale
import com.example.core.designsystem.theme.ThemePalettes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sullamDataStore: DataStore<Preferences> by preferencesDataStore(name = "sullam_preferences")

data class UserPreferences(
    val themeId: String = ThemePalettes.DEFAULT_THEME_ID,
    val quranFontScale: QuranFontScale = QuranFontScale.NORMAL,
    val showTafsirByDefault: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val learnerLevel: String = "beginner",
    val dailyGoalXp: Int = 50,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val lastCourseId: String? = null,
    val lastUnitId: String? = null,
    val lastLessonId: String? = null,
    val lastPageIndex: Int = 0,
    val postSessionWordEnabled: Boolean = true,
    val showOrnamentation: Boolean = true,
    val defaultTafsirId: String = "muyassar",
    val tafsirTabOrderCsv: String = DEFAULT_TAFSIR_TAB_ORDER,
    val hiddenTafsirTabsCsv: String = "",
    val lastQuranSurah: Int = 1,
    val lastQuranAyah: Int = 1,
    val lastShownSessionKey: String = "",
    val lastShownSessionWordId: String = "",
) {
    val tafsirTabOrder: List<String>
        get() = tafsirTabOrderCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    val hiddenTafsirTabs: Set<String>
        get() = hiddenTafsirTabsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    companion object {
        const val DEFAULT_TAFSIR_TAB_ORDER =
            "muyassar,mukhtasar,siraaj,saadi,ibn-kathir,tabari,baghawi,asbab-nuzul,jalalayn,tadabbur"
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val QURAN_FONT_SCALE = stringPreferencesKey("quran_font_scale")
        val SHOW_TAFSIR_DEFAULT = booleanPreferencesKey("show_tafsir_default")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LEARNER_LEVEL = stringPreferencesKey("learner_level")
        val DAILY_GOAL_XP = intPreferencesKey("daily_goal_xp")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val LAST_COURSE_ID = stringPreferencesKey("last_course_id")
        val LAST_UNIT_ID = stringPreferencesKey("last_unit_id")
        val LAST_LESSON_ID = stringPreferencesKey("last_lesson_id")
        val LAST_PAGE_INDEX = intPreferencesKey("last_page_index")
        val POST_SESSION_WORD_ENABLED = booleanPreferencesKey("post_session_word_enabled")
        val SHOW_ORNAMENTATION = booleanPreferencesKey("show_ornamentation")
        val DEFAULT_TAFSIR_ID = stringPreferencesKey("default_tafsir_id")
        val TAFSIR_TAB_ORDER = stringPreferencesKey("tafsir_tab_order_csv")
        val HIDDEN_TAFSIR_TABS = stringPreferencesKey("hidden_tafsir_tabs_csv")
        val LAST_QURAN_SURAH = intPreferencesKey("last_quran_surah")
        val LAST_QURAN_AYAH = intPreferencesKey("last_quran_ayah")
        val LAST_SHOWN_SESSION_KEY = stringPreferencesKey("last_shown_session_key")
        val LAST_SHOWN_SESSION_WORD_ID = stringPreferencesKey("last_shown_session_word_id")
    }

    val preferencesFlow: Flow<UserPreferences> = context.sullamDataStore.data.map { prefs ->
        UserPreferences(
            themeId = prefs[Keys.THEME_ID] ?: ThemePalettes.DEFAULT_THEME_ID,
            quranFontScale = QuranFontScale.fromKey(prefs[Keys.QURAN_FONT_SCALE]),
            showTafsirByDefault = prefs[Keys.SHOW_TAFSIR_DEFAULT] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            learnerLevel = prefs[Keys.LEARNER_LEVEL] ?: "beginner",
            dailyGoalXp = prefs[Keys.DAILY_GOAL_XP] ?: 50,
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            lastCourseId = prefs[Keys.LAST_COURSE_ID],
            lastUnitId = prefs[Keys.LAST_UNIT_ID],
            lastLessonId = prefs[Keys.LAST_LESSON_ID],
            lastPageIndex = prefs[Keys.LAST_PAGE_INDEX] ?: 0,
            postSessionWordEnabled = prefs[Keys.POST_SESSION_WORD_ENABLED] ?: true,
            showOrnamentation = prefs[Keys.SHOW_ORNAMENTATION] ?: true,
            defaultTafsirId = prefs[Keys.DEFAULT_TAFSIR_ID] ?: "muyassar",
            tafsirTabOrderCsv = prefs[Keys.TAFSIR_TAB_ORDER] ?: UserPreferences.DEFAULT_TAFSIR_TAB_ORDER,
            hiddenTafsirTabsCsv = prefs[Keys.HIDDEN_TAFSIR_TABS] ?: "",
            lastQuranSurah = prefs[Keys.LAST_QURAN_SURAH] ?: 1,
            lastQuranAyah = prefs[Keys.LAST_QURAN_AYAH] ?: 1,
            lastShownSessionKey = prefs[Keys.LAST_SHOWN_SESSION_KEY] ?: "",
            lastShownSessionWordId = prefs[Keys.LAST_SHOWN_SESSION_WORD_ID] ?: "",
        )
    }

    suspend fun setThemeId(themeId: String) {
        context.sullamDataStore.edit { it[Keys.THEME_ID] = themeId }
    }

    suspend fun setQuranFontScale(scale: QuranFontScale) {
        context.sullamDataStore.edit { it[Keys.QURAN_FONT_SCALE] = scale.key }
    }

    suspend fun setShowTafsirByDefault(show: Boolean) {
        context.sullamDataStore.edit { it[Keys.SHOW_TAFSIR_DEFAULT] = show }
    }

    suspend fun completeOnboarding(level: String, dailyGoalXp: Int) {
        context.sullamDataStore.edit {
            it[Keys.ONBOARDING_COMPLETED] = true
            it[Keys.LEARNER_LEVEL] = level
            it[Keys.DAILY_GOAL_XP] = dailyGoalXp
        }
    }

    suspend fun setDailyGoalXp(goal: Int) {
        context.sullamDataStore.edit { it[Keys.DAILY_GOAL_XP] = goal.coerceIn(10, 300) }
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.sullamDataStore.edit { it[Keys.REMINDER_ENABLED] = enabled }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.sullamDataStore.edit {
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun updateLastPosition(
        courseId: String,
        unitId: String,
        lessonId: String,
        pageIndex: Int,
    ) {
        context.sullamDataStore.edit {
            it[Keys.LAST_COURSE_ID] = courseId
            it[Keys.LAST_UNIT_ID] = unitId
            it[Keys.LAST_LESSON_ID] = lessonId
            it[Keys.LAST_PAGE_INDEX] = pageIndex
        }
    }

    suspend fun clearLastPosition() {
        context.sullamDataStore.edit {
            it.remove(Keys.LAST_COURSE_ID)
            it.remove(Keys.LAST_UNIT_ID)
            it.remove(Keys.LAST_LESSON_ID)
            it[Keys.LAST_PAGE_INDEX] = 0
        }
    }

    suspend fun setPostSessionWordEnabled(enabled: Boolean) {
        context.sullamDataStore.edit { it[Keys.POST_SESSION_WORD_ENABLED] = enabled }
    }

    suspend fun setShowOrnamentation(show: Boolean) {
        context.sullamDataStore.edit { it[Keys.SHOW_ORNAMENTATION] = show }
    }

    suspend fun setDefaultTafsirId(sourceId: String) {
        context.sullamDataStore.edit { it[Keys.DEFAULT_TAFSIR_ID] = sourceId }
    }

    suspend fun setTafsirTabOrder(orderedIds: List<String>) {
        context.sullamDataStore.edit {
            it[Keys.TAFSIR_TAB_ORDER] = orderedIds.distinct().joinToString(",")
        }
    }

    suspend fun setHiddenTafsirTabs(hiddenIds: Set<String>) {
        context.sullamDataStore.edit {
            it[Keys.HIDDEN_TAFSIR_TABS] = hiddenIds.sorted().joinToString(",")
        }
    }

    suspend fun updateLastQuranPosition(surah: Int, ayah: Int) {
        context.sullamDataStore.edit {
            it[Keys.LAST_QURAN_SURAH] = surah.coerceIn(1, 114)
            it[Keys.LAST_QURAN_AYAH] = ayah.coerceAtLeast(1)
        }
    }

    suspend fun markSessionWordShown(sessionKey: String, wordId: String) {
        context.sullamDataStore.edit {
            it[Keys.LAST_SHOWN_SESSION_KEY] = sessionKey
            it[Keys.LAST_SHOWN_SESSION_WORD_ID] = wordId
        }
    }
}
