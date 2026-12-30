package com.example.ui

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.feature.bookmarks.BookmarksScreen
import com.example.feature.home.HomeScreen
import com.example.feature.lesson.LessonPlayerScreen
import com.example.feature.main.MainViewModel
import com.example.feature.onboarding.OnboardingScreen
import com.example.feature.onboarding.SplashScreen
import com.example.feature.path.CourseDetailScreen
import com.example.feature.path.PathsAndCoursesScreen
import com.example.feature.path.UnitDetailScreen
import com.example.feature.progress.ProgressScreen
import com.example.feature.quran.PostSessionWordDialog
import com.example.feature.quran.QuranReaderScreen
import com.example.feature.quran.QuranViewModel
import com.example.feature.quran.SurahListScreen
import com.example.feature.quran.WordDetailScreen
import com.example.feature.quran.WordLessonPlayerScreen
import com.example.feature.quran.WordLessonsScreen
import com.example.feature.review.ReviewScreen
import com.example.feature.search.QuranSearchScreen
import com.example.feature.settings.AppearanceScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.settings.TafsirSettingsScreen
import com.example.feature.tafsirroom.FlashcardEditorScreen
import com.example.feature.tafsirroom.FlashcardReviewSessionScreen
import com.example.feature.tafsirroom.NoteEditorScreen
import com.example.feature.tafsirroom.TafsirRoomScreen

object SullamRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val PATH = "path"
    const val COURSE = "course/{courseId}"
    const val UNIT = "unit/{unitId}"
    const val LESSON = "lesson/{lessonId}"
    const val WORD_LESSONS = "word_lessons"
    const val WORD_LESSON_PLAYER = "word_lesson_player/{lessonId}"
    const val QURAN = "quran"
    const val QURAN_READER = "quran_reader/{surahId}?ayah={ayah}"
    const val WORD_DETAIL = "word_detail/{wordId}"
    const val SEARCH = "search"
    const val TAFSIR = "tafsir"
    const val TAFSIR_SETTINGS = "tafsir_settings"
    const val NOTE_EDITOR = "note_editor?noteId={noteId}&category={category}"
    const val FLASHCARD_EDITOR = "flashcard_editor"
    const val FLASHCARD_REVIEW = "flashcard_review"
    const val REVIEW = "review"
    const val BOOKMARKS = "bookmarks"
    const val PROGRESS = "progress"
    const val SETTINGS = "settings"
    const val APPEARANCE = "appearance"

    fun course(id: String): String = "course/${Uri.encode(id)}"
    fun unit(id: String): String = "unit/${Uri.encode(id)}"
    fun lesson(id: String): String = "lesson/${Uri.encode(id)}"
    fun wordLessonPlayer(id: String): String = "word_lesson_player/${Uri.encode(id)}"
    fun quranReader(surahId: Int, ayah: Int = 1): String = "quran_reader/$surahId?ayah=$ayah"
    fun wordDetail(wordId: String): String = "word_detail/${Uri.encode(wordId)}"
    fun noteEditor(noteId: String? = null, category: String? = null): String {
        val n = Uri.encode(noteId.orEmpty())
        val c = Uri.encode(category.orEmpty())
        return "note_editor?noteId=$n&category=$c"
    }
}

private data class TopNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val badgeCount: Int = 0,
    val isFeaturedCenter: Boolean = false,
)

@Composable
fun SullamApp(
    viewModel: MainViewModel,
    quranViewModel: QuranViewModel,
) {
    val palette = LocalAppThemePalette.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val isBootstrapped by viewModel.isBootstrapped.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val courses by viewModel.courses.collectAsStateWithLifecycle()
    val allLessons by viewModel.allLessons.collectAsStateWithLifecycle()
    val knowledgeItems by viewModel.knowledgeItems.collectAsStateWithLifecycle()
    val progressList by viewModel.lessonProgressList.collectAsStateWithLifecycle()
    val mistakes by viewModel.mistakes.collectAsStateWithLifecycle()
    val dueReviews by viewModel.dueReviews.collectAsStateWithLifecycle()
    val allReviews by viewModel.allReviews.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val noteCategories by viewModel.noteCategories.collectAsStateWithLifecycle()
    val flashcards by viewModel.flashcards.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val metrics by viewModel.metrics.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    // Quran & Tafsir state
    val surahs by quranViewModel.surahs.collectAsStateWithLifecycle()
    val tafsirSources by quranViewModel.tafsirSources.collectAsStateWithLifecycle()
    val wordLessonUnits by quranViewModel.wordLessonUnits.collectAsStateWithLifecycle()
    val wordLessonsLoading by quranViewModel.wordLessonsLoading.collectAsStateWithLifecycle()
    val quranBookmarks by quranViewModel.quranBookmarks.collectAsStateWithLifecycle()
    val downloadedPacks by quranViewModel.downloadedPacks.collectAsStateWithLifecycle()
    val searchQuery by quranViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchScope by quranViewModel.searchScope.collectAsStateWithLifecycle()
    val searchResults by quranViewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by quranViewModel.isSearching.collectAsStateWithLifecycle()
    val postSessionWord by quranViewModel.postSessionWord.collectAsStateWithLifecycle()
    val quranToast by quranViewModel.toastMessage.collectAsStateWithLifecycle()
    val surahNames = remember(surahs) { surahs.associateBy({ it.id }, { it.nameAr }) }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(quranToast) {
        val msg = quranToast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            quranViewModel.clearToastMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(isBootstrapped, currentRoute) {
        if (isBootstrapped && currentRoute == SullamRoutes.SPLASH) {
            val target = if (preferences.onboardingCompleted) SullamRoutes.WORD_LESSONS else SullamRoutes.ONBOARDING
            navController.navigate(target) {
                popUpTo(SullamRoutes.SPLASH) { inclusive = true }
            }
        }
    }

    val hideChrome = currentRoute == null ||
        currentRoute == SullamRoutes.SPLASH ||
        currentRoute == SullamRoutes.ONBOARDING ||
        currentRoute == SullamRoutes.LESSON ||
        currentRoute == SullamRoutes.WORD_LESSON_PLAYER ||
        currentRoute == SullamRoutes.QURAN_READER ||
        currentRoute == SullamRoutes.WORD_DETAIL ||
        currentRoute == SullamRoutes.TAFSIR_SETTINGS ||
        currentRoute.startsWith("note_editor") ||
        currentRoute == SullamRoutes.FLASHCARD_EDITOR ||
        currentRoute == SullamRoutes.FLASHCARD_REVIEW

    // Requested bottom bar: الدروس، المصحف، البحث، المحفوظات، الإعدادات
    val navItems = remember(dueReviews.size) {
        listOf(
            TopNavItem(
                route = SullamRoutes.WORD_LESSONS,
                labelRes = R.string.nav_lessons,
                selectedIcon = Icons.Rounded.School,
                unselectedIcon = Icons.Outlined.School,
                testTag = "nav_lessons",
                badgeCount = dueReviews.size,
            ),
            TopNavItem(
                route = SullamRoutes.SEARCH,
                labelRes = R.string.nav_search,
                selectedIcon = Icons.Rounded.Search,
                unselectedIcon = Icons.Outlined.Search,
                testTag = "nav_search",
            ),
            TopNavItem(
                route = SullamRoutes.QURAN,
                labelRes = R.string.nav_quran,
                selectedIcon = Icons.Rounded.MenuBook,
                unselectedIcon = Icons.Outlined.MenuBook,
                testTag = "nav_quran",
                isFeaturedCenter = true,
            ),
            TopNavItem(
                route = SullamRoutes.BOOKMARKS,
                labelRes = R.string.nav_saved,
                selectedIcon = Icons.Rounded.Bookmark,
                unselectedIcon = Icons.Outlined.BookmarkBorder,
                testTag = "nav_saved",
            ),
            TopNavItem(
                route = SullamRoutes.SETTINGS,
                labelRes = R.string.nav_settings,
                selectedIcon = Icons.Rounded.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_settings",
            ),
        )
    }

    val isTopTabSelected: (String) -> Boolean = { tabRoute ->
        when (tabRoute) {
            SullamRoutes.WORD_LESSONS -> currentRoute == SullamRoutes.WORD_LESSONS ||
                currentRoute == SullamRoutes.HOME ||
                currentRoute == SullamRoutes.PATH ||
                currentRoute == SullamRoutes.COURSE ||
                currentRoute == SullamRoutes.UNIT ||
                currentRoute == SullamRoutes.REVIEW ||
                currentRoute == SullamRoutes.PROGRESS
            SullamRoutes.QURAN -> currentRoute == SullamRoutes.QURAN ||
                currentRoute == SullamRoutes.QURAN_READER ||
                currentRoute == SullamRoutes.WORD_DETAIL
            SullamRoutes.BOOKMARKS -> currentRoute == SullamRoutes.BOOKMARKS ||
                currentRoute == SullamRoutes.TAFSIR
            SullamRoutes.SETTINGS -> currentRoute == SullamRoutes.SETTINGS ||
                currentRoute == SullamRoutes.APPEARANCE ||
                currentRoute == SullamRoutes.TAFSIR_SETTINGS
            else -> currentRoute == tabRoute
        }
    }

    val navigateToTopTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = palette.background,
            // Zero out Scaffold insets so individual screens handle statusBarsPadding()
            // and our floating pill bar handles navigationBarsPadding() with zero double-insets.
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(
                            bottom = if (!hideChrome && !useRail) 96.dp else 16.dp,
                            start = 12.dp,
                            end = 12.dp,
                        ),
                )
            },
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (!hideChrome && useRail) {
                        NavigationRail(
                            containerColor = palette.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            navItems.forEach { item ->
                                val selected = isTopTabSelected(item.route)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTopTab(item.route) },
                                    modifier = Modifier.testTag(item.testTag),
                                    icon = {
                                        if (item.badgeCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(
                                                        containerColor = palette.accent,
                                                        contentColor = palette.onAccent,
                                                    ) {
                                                        Text(
                                                            text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                                                            style = MaterialTheme.typography.labelSmall,
                                                        )
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = stringResource(item.labelRes),
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelRes),
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = palette.onAccent,
                                        selectedTextColor = palette.accent,
                                        indicatorColor = palette.accent,
                                        unselectedIconColor = palette.textSecondary,
                                        unselectedTextColor = palette.textSecondary,
                                    ),
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        VerticalDivider(color = palette.border, modifier = Modifier.width(1.dp))
                    }

                    NavHost(
                        navController = navController,
                        startDestination = SullamRoutes.SPLASH,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        composable(SullamRoutes.SPLASH) {
                            SplashScreen()
                        }

                        composable(SullamRoutes.ONBOARDING) {
                            OnboardingScreen(
                                onFinish = { level, goalXp ->
                                    viewModel.completeOnboarding(level, goalXp)
                                    navController.navigate(SullamRoutes.WORD_LESSONS) {
                                        popUpTo(SullamRoutes.ONBOARDING) { inclusive = true }
                                    }
                                },
                            )
                        }

                        composable(SullamRoutes.WORD_LESSONS) {
                            WordLessonsScreen(
                                units = wordLessonUnits,
                                isLoading = wordLessonsLoading,
                                showOrnamentation = preferences.showOrnamentation,
                                dueReviewsCount = dueReviews.size,
                                onOpenWordLesson = { id -> navController.navigate(SullamRoutes.wordLessonPlayer(id)) },
                                onOpenClassicPaths = { navController.navigate(SullamRoutes.PATH) },
                                onOpenReview = { navController.navigate(SullamRoutes.REVIEW) },
                                onOpenProgress = { navController.navigate(SullamRoutes.PROGRESS) },
                                onOpenHome = { navController.navigate(SullamRoutes.HOME) },
                            )
                        }

                        composable(
                            route = SullamRoutes.WORD_LESSON_PLAYER,
                            arguments = listOf(navArgument("lessonId") { type = NavType.StringType }),
                        ) { entry ->
                            val lessonId = entry.arguments?.getString("lessonId").orEmpty()
                            WordLessonPlayerScreen(
                                lessonId = lessonId,
                                fontScale = preferences.quranFontScale,
                                quranViewModel = quranViewModel,
                                onExit = { navController.popBackStack() },
                                onOpenWordDetail = { wordId -> navController.navigate(SullamRoutes.wordDetail(wordId)) },
                            )
                        }

                        composable(SullamRoutes.QURAN) {
                            SurahListScreen(
                                surahs = surahs,
                                lastSurah = preferences.lastQuranSurah,
                                lastAyah = preferences.lastQuranAyah,
                                showOrnamentation = preferences.showOrnamentation,
                                onOpenSurah = { sId, startAyah ->
                                    navController.navigate(SullamRoutes.quranReader(sId, startAyah))
                                },
                                onOpenSearch = { navigateToTopTab(SullamRoutes.SEARCH) },
                                onOpenTafsirLibrary = { navController.navigate(SullamRoutes.TAFSIR) },
                            )
                        }

                        composable(
                            route = SullamRoutes.QURAN_READER,
                            arguments = listOf(
                                navArgument("surahId") { type = NavType.IntType },
                                navArgument("ayah") { type = NavType.IntType; defaultValue = 1 },
                            ),
                        ) { entry ->
                            val sId = entry.arguments?.getInt("surahId") ?: 1
                            val ayahNum = entry.arguments?.getInt("ayah") ?: 1
                            QuranReaderScreen(
                                surahId = sId,
                                initialAyah = ayahNum,
                                surahs = surahs,
                                tafsirSources = tafsirSources,
                                downloadedPacks = downloadedPacks,
                                bookmarks = quranBookmarks,
                                preferences = preferences,
                                quranViewModel = quranViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenWordDetail = { wId -> navController.navigate(SullamRoutes.wordDetail(wId)) },
                                onChangeFontScale = { scale -> viewModel.setQuranFontScale(scale) },
                            )
                        }

                        composable(
                            route = SullamRoutes.WORD_DETAIL,
                            arguments = listOf(navArgument("wordId") { type = NavType.StringType }),
                        ) { entry ->
                            val wId = entry.arguments?.getString("wordId").orEmpty()
                            WordDetailScreen(
                                wordId = wId,
                                defaultTafsirId = preferences.defaultTafsirId,
                                fontScale = preferences.quranFontScale,
                                quranViewModel = quranViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenWord = { nextId ->
                                    navController.navigate(SullamRoutes.wordDetail(nextId)) {
                                        popUpTo(SullamRoutes.WORD_DETAIL) { inclusive = true }
                                    }
                                },
                                onOpenAyahTafsir = { s, a ->
                                    navController.navigate(SullamRoutes.quranReader(s, a))
                                },
                            )
                        }

                        composable(SullamRoutes.SEARCH) {
                            QuranSearchScreen(
                                query = searchQuery,
                                scope = searchScope,
                                results = searchResults,
                                isSearching = isSearching,
                                showOrnamentation = preferences.showOrnamentation,
                                onQueryChange = { quranViewModel.onSearchQueryChanged(it) },
                                onScopeChange = { quranViewModel.onSearchScopeChanged(it) },
                                onOpenAyah = { s, a -> navController.navigate(SullamRoutes.quranReader(s, a)) },
                                onOpenWord = { wId -> navController.navigate(SullamRoutes.wordDetail(wId)) },
                            )
                        }

                        composable(SullamRoutes.HOME) {
                            HomeScreen(
                                courses = courses,
                                allLessons = allLessons,
                                knowledgeItems = knowledgeItems,
                                progressList = progressList,
                                metrics = metrics,
                                dailyGoalXp = preferences.dailyGoalXp,
                                dueReviewsCount = dueReviews.size,
                                lastLessonId = preferences.lastLessonId,
                                onOpenLesson = { id -> navController.navigate(SullamRoutes.lesson(id)) },
                                onOpenCourse = { id -> navController.navigate(SullamRoutes.course(id)) },
                                onOpenReview = { navigateToTopTab(SullamRoutes.REVIEW) },
                                onOpenBookmarks = { navController.navigate(SullamRoutes.BOOKMARKS) },
                                onOpenProgress = { navController.navigate(SullamRoutes.PROGRESS) },
                                onOpenTafsirLibrary = { navigateToTopTab(SullamRoutes.TAFSIR) },
                                onOpenAppearance = { navController.navigate(SullamRoutes.APPEARANCE) },
                                onSaveWordToFlashcard = { word, meaning, root, ref ->
                                    viewModel.saveFlashcard(
                                        id = "fc_daily_${word.hashCode()}",
                                        word = word,
                                        meaning = meaning,
                                        root = root,
                                        contextRef = ref,
                                    )
                                },
                            )
                        }

                        composable(SullamRoutes.PATH) {
                            PathsAndCoursesScreen(
                                courses = courses,
                                allLessons = allLessons,
                                progressList = progressList,
                                onOpenCourse = { id -> navController.navigate(SullamRoutes.course(id)) },
                            )
                        }

                        composable(
                            route = SullamRoutes.COURSE,
                            arguments = listOf(navArgument("courseId") { type = NavType.StringType }),
                        ) { entry ->
                            val courseId = entry.arguments?.getString("courseId").orEmpty()
                            val course by remember(courseId) { viewModel.observeCourse(courseId) }
                                .collectAsStateWithLifecycle(initialValue = courses.firstOrNull { it.id == courseId })
                            val units by remember(courseId) { viewModel.observeUnitsForCourse(courseId) }
                                .collectAsStateWithLifecycle(initialValue = emptyList())
                            val lessons by remember(courseId) { viewModel.observeLessonsForCourse(courseId) }
                                .collectAsStateWithLifecycle(initialValue = emptyList())

                            CourseDetailScreen(
                                course = course,
                                units = units,
                                lessons = lessons,
                                progressList = progressList,
                                onBack = { navController.popBackStack() },
                                onOpenUnit = { unitId -> navController.navigate(SullamRoutes.unit(unitId)) },
                            )
                        }

                        composable(
                            route = SullamRoutes.UNIT,
                            arguments = listOf(navArgument("unitId") { type = NavType.StringType }),
                        ) { entry ->
                            val unitId = entry.arguments?.getString("unitId").orEmpty()
                            val unit by remember(unitId) { viewModel.observeUnit(unitId) }
                                .collectAsStateWithLifecycle(initialValue = null)
                            val lessons by remember(unitId) { viewModel.observeLessonsForUnit(unitId) }
                                .collectAsStateWithLifecycle(initialValue = emptyList())

                            UnitDetailScreen(
                                unit = unit,
                                lessons = lessons,
                                progressList = progressList,
                                onBack = { navController.popBackStack() },
                                onOpenLesson = { lessonId -> navController.navigate(SullamRoutes.lesson(lessonId)) },
                            )
                        }

                        composable(
                            route = SullamRoutes.LESSON,
                            arguments = listOf(navArgument("lessonId") { type = NavType.StringType }),
                        ) { entry ->
                            val lessonId = entry.arguments?.getString("lessonId").orEmpty()
                            val nextLessonId = remember(lessonId, allLessons) {
                                val current = allLessons.firstOrNull { it.id == lessonId }
                                if (current == null) {
                                    null
                                } else {
                                    val sameUnit = allLessons
                                        .filter { it.unitId == current.unitId }
                                        .sortedBy { it.order }
                                    val idxInUnit = sameUnit.indexOfFirst { it.id == lessonId }
                                    if (idxInUnit in 0 until sameUnit.lastIndex) {
                                        sameUnit[idxInUnit + 1].id
                                    } else {
                                        val sameCourse = allLessons
                                            .filter { it.courseId == current.courseId }
                                            .sortedBy { it.order }
                                        val idxInCourse = sameCourse.indexOfFirst { it.id == lessonId }
                                        sameCourse.getOrNull(idxInCourse + 1)?.id
                                    }
                                }
                            }

                            LessonPlayerScreen(
                                lessonId = lessonId,
                                viewModel = viewModel,
                                showTafsirByDefault = preferences.showTafsirByDefault,
                                bookmarks = bookmarks,
                                notes = notes,
                                noteCategories = noteCategories,
                                nextLessonId = nextLessonId,
                                onExit = { navController.popBackStack() },
                                onOpenLesson = { id ->
                                    navController.navigate(SullamRoutes.lesson(id)) {
                                        popUpTo(SullamRoutes.LESSON) { inclusive = true }
                                    }
                                },
                                onOpenReview = {
                                    navController.popBackStack()
                                    navigateToTopTab(SullamRoutes.REVIEW)
                                },
                                onSessionCompleted = { sessionKey ->
                                    quranViewModel.triggerPostSessionWord(sessionKey)
                                },
                            )
                        }

                        composable(SullamRoutes.TAFSIR) {
                            TafsirRoomScreen(
                                notes = notes,
                                noteCategories = noteCategories,
                                flashcards = flashcards,
                                onOpenNewNote = { cat ->
                                    navController.navigate(SullamRoutes.noteEditor(noteId = null, category = cat))
                                },
                                onEditNote = { note ->
                                    navController.navigate(SullamRoutes.noteEditor(noteId = note.id, category = note.category))
                                },
                                onDeleteNote = { id -> viewModel.deleteNote(id) },
                                onAddCategory = { name -> viewModel.addNoteCategory(name) },
                                onOpenNewFlashcard = {
                                    navController.navigate(SullamRoutes.FLASHCARD_EDITOR)
                                },
                                onOpenFlashcardReview = {
                                    navController.navigate(SullamRoutes.FLASHCARD_REVIEW)
                                },
                                onDeleteFlashcard = { id -> viewModel.deleteFlashcard(id) },
                            )
                        }

                        composable(
                            route = SullamRoutes.NOTE_EDITOR,
                            arguments = listOf(
                                navArgument("noteId") { type = NavType.StringType; defaultValue = "" },
                                navArgument("category") { type = NavType.StringType; defaultValue = "" },
                            ),
                        ) { entry ->
                            val noteId = entry.arguments?.getString("noteId").orEmpty()
                            val cat = entry.arguments?.getString("category").orEmpty()
                            val existing = remember(notes, noteId) {
                                if (noteId.isBlank()) null else notes.firstOrNull { it.id == noteId }
                            }
                            NoteEditorScreen(
                                existingNote = existing,
                                noteCategories = noteCategories,
                                initialCategory = cat.ifBlank { null },
                                onSave = { id, title, noteText, category, linkedText, linkedRef ->
                                    viewModel.saveReflectionNote(
                                        id = id,
                                        title = title,
                                        noteText = noteText,
                                        category = category,
                                        linkedText = linkedText,
                                        linkedRef = linkedRef,
                                    )
                                },
                                onAddCategory = { name -> viewModel.addNoteCategory(name) },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(SullamRoutes.FLASHCARD_EDITOR) {
                            FlashcardEditorScreen(
                                onSave = { word, meaning, root, ref, surahName, isSynonym ->
                                    viewModel.saveFlashcard(
                                        id = "fc_${word.hashCode()}_${System.currentTimeMillis()}",
                                        word = word,
                                        meaning = meaning,
                                        root = root,
                                        contextRef = ref,
                                        surahName = surahName,
                                        isSynonym = isSynonym,
                                    )
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(SullamRoutes.FLASHCARD_REVIEW) {
                            FlashcardReviewSessionScreen(
                                flashcards = flashcards,
                                onExit = { navController.popBackStack() },
                            )
                        }

                        composable(SullamRoutes.REVIEW) {
                            ReviewScreen(
                                dueReviews = dueReviews,
                                allReviews = allReviews,
                                mistakes = mistakes,
                                flashcardsCount = flashcards.size,
                                metrics = metrics,
                                onRateItem = { item, rating -> viewModel.rateReview(item, rating) },
                                onOpenLesson = { id -> navController.navigate(SullamRoutes.lesson(id)) },
                                onOpenFlashcards = {
                                    if (flashcards.isNotEmpty()) {
                                        navController.navigate(SullamRoutes.FLASHCARD_REVIEW)
                                    } else {
                                        navigateToTopTab(SullamRoutes.TAFSIR)
                                    }
                                },
                                onExploreCourses = { navigateToTopTab(SullamRoutes.PATH) },
                            )
                        }

                        composable(SullamRoutes.BOOKMARKS) {
                            BookmarksScreen(
                                bookmarks = bookmarks,
                                notes = notes,
                                onBack = { navController.popBackStack() },
                                onDeleteBookmark = { id -> viewModel.deleteBookmark(id) },
                                onDeleteNote = { id -> viewModel.deleteNote(id) },
                                onOpenLesson = { id -> navController.navigate(SullamRoutes.lesson(id)) },
                                quranBookmarks = quranBookmarks,
                                surahNames = surahNames,
                                onOpenQuranAyah = { s, a -> navController.navigate(SullamRoutes.quranReader(s, a)) },
                                onDeleteQuranBookmark = { id -> quranViewModel.deleteQuranBookmark(id) },
                                onOpenTafsirLibrary = { navController.navigate(SullamRoutes.TAFSIR) },
                                showBackButton = false,
                            )
                        }

                        composable(SullamRoutes.PROGRESS) {
                            ProgressScreen(
                                metrics = metrics,
                                courses = courses,
                                allLessons = allLessons,
                                progressList = progressList,
                                achievements = achievements,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(SullamRoutes.SETTINGS) {
                            SettingsScreen(
                                preferences = preferences,
                                onOpenAppearance = { navController.navigate(SullamRoutes.APPEARANCE) },
                                onOpenBookmarks = { navigateToTopTab(SullamRoutes.BOOKMARKS) },
                                onOpenProgress = { navController.navigate(SullamRoutes.PROGRESS) },
                                onFontScaleChange = { scale -> viewModel.setQuranFontScale(scale) },
                                onShowTafsirDefaultChange = { show -> viewModel.setShowTafsirByDefault(show) },
                                onDailyGoalChange = { goal -> viewModel.setDailyGoalXp(goal) },
                                onReminderToggle = { enabled -> viewModel.setReminderEnabled(enabled) },
                                onExportJsonProvider = { viewModel.buildProgressBackupJson() },
                                onResetProgress = { viewModel.resetAllProgress() },
                                onOpenTafsirSettings = { navController.navigate(SullamRoutes.TAFSIR_SETTINGS) },
                                onPostSessionWordToggle = { quranViewModel.setPostSessionWordEnabled(it) },
                                onOrnamentationToggle = { quranViewModel.setShowOrnamentation(it) },
                                onExportWordsJsonSuspend = { quranViewModel.exportWordsJson() },
                            )
                        }

                        composable(SullamRoutes.TAFSIR_SETTINGS) {
                            TafsirSettingsScreen(
                                sources = tafsirSources,
                                downloadedPacks = downloadedPacks,
                                preferences = preferences,
                                onBack = { navController.popBackStack() },
                                onSetDefault = { quranViewModel.setDefaultTafsir(it) },
                                onMoveTab = { id, up -> quranViewModel.moveTafsirTab(id, up) },
                                onToggleVisibility = { id, vis -> quranViewModel.toggleTafsirTabVisibility(id, vis) },
                                onDownload = { quranViewModel.downloadTafsir(it) },
                                onCancelDownload = { quranViewModel.cancelTafsirDownload(it) },
                                onDeletePack = { quranViewModel.deleteDownloadedTafsir(it) },
                            )
                        }

                        composable(SullamRoutes.APPEARANCE) {
                            AppearanceScreen(
                                activeThemeId = preferences.themeId,
                                onSelectTheme = { themeId -> viewModel.setThemeId(themeId) },
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }

                // Floating Pill Bottom Navigation Bar with elevated circular center المصحف button
                if (!hideChrome && !useRail) {
                    FloatingPillBottomBar(
                        items = navItems,
                        isSelected = isTopTabSelected,
                        onSelect = navigateToTopTab,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }

                // Post-session «معنى جديد» card (rotation-safe via persisted DataStore session key)
                val sessionWord = postSessionWord
                if (sessionWord != null) {
                    PostSessionWordDialog(
                        word = sessionWord,
                        fontScale = preferences.quranFontScale,
                        onDone = { quranViewModel.handlePostSessionAction("done") },
                        onSave = { quranViewModel.handlePostSessionAction("saved") },
                        onOpenTafsir = { s, a ->
                            quranViewModel.handlePostSessionAction("opened_tafsir")
                            navController.navigate(SullamRoutes.quranReader(s, a))
                        },
                        onSkip = { quranViewModel.handlePostSessionAction("skipped") },
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingPillBottomBar(
    items: List<TopNavItem>,
    isSelected: (String) -> Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppThemePalette.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            shape = RoundedCornerShape(33.dp),
            color = palette.surface.copy(alpha = 0.96f),
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, palette.border.copy(alpha = 0.72f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                items.forEach { item ->
                    val selected = isSelected(item.route)
                    if (item.isFeaturedCenter) {
                        // Reserve center slot space inside the pill; elevated circle floats above
                        Spacer(modifier = Modifier.weight(1.22f))
                    } else {
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) palette.accent else palette.textSecondary,
                            label = "nav_icon_tint_${item.route}",
                        )
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) palette.accent.copy(alpha = 0.14f) else palette.surface.copy(alpha = 0f),
                            label = "nav_pill_bg_${item.route}",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, color = palette.accent),
                                    onClick = { onSelect(item.route) },
                                )
                                .padding(vertical = 6.dp)
                                .testTag(item.testTag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(pillBg)
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (item.badgeCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = palette.accent,
                                                contentColor = palette.onAccent,
                                            ) {
                                                Text(
                                                    text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                )
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes),
                                            tint = iconTint,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                        tint = iconTint,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(item.labelRes),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = iconTint,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Featured Elevated Circular Center Button — مكتبة التفسير
        val centerItem = items.firstOrNull { it.isFeaturedCenter }
        if (centerItem != null) {
            val selected = isSelected(centerItem.route)
            val lift by animateDpAsState(
                targetValue = if (selected) (-16).dp else (-12).dp,
                label = "center_fab_lift",
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = lift)
                    .minimumInteractiveComponentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(centerItem.route) },
                    )
                    .testTag(centerItem.testTag),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    color = palette.accent,
                    shadowElevation = if (selected) 12.dp else 7.dp,
                    border = BorderStroke(
                        width = if (selected) 3.dp else 2.dp,
                        color = palette.surface,
                    ),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (selected) centerItem.selectedIcon else centerItem.unselectedIcon,
                            contentDescription = stringResource(centerItem.labelRes),
                            tint = palette.onAccent,
                            modifier = Modifier.size(27.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(centerItem.labelRes),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (selected) palette.accent else palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}
