package com.readawake.reader.ui.navigation

import android.app.Application
import android.net.Uri
import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.readawake.reader.AppContainer
import com.readawake.reader.domain.AdaptiveLayoutSpec
import com.readawake.reader.domain.CoverTemplateId
import com.readawake.reader.domain.LocalAdaptiveLayoutSpec
import com.readawake.reader.ui.bookshelf.BookshelfScreen
import com.readawake.reader.ui.bookshelf.BookshelfViewModel
import com.readawake.reader.ui.cover.CoverPageStudioScreen
import com.readawake.reader.ui.cover.CoverPageStudioViewModel
import com.readawake.reader.ui.cover.StudioHomeScreen
import com.readawake.reader.ui.cover.StudioHomeViewModel
import com.readawake.reader.ui.flashcards.FlashcardRevisionScreen
import com.readawake.reader.ui.flashcards.FlashcardsScreen
import com.readawake.reader.ui.flashcards.FlashcardsViewModel
import com.readawake.reader.ui.reader.ReaderScreen
import com.readawake.reader.ui.reader.ReaderViewModel
import com.readawake.reader.ui.settings.SettingsScreen
import com.readawake.reader.ui.settings.SettingsViewModel
import com.readawake.reader.ui.stats.StatisticsScreen
import com.readawake.reader.ui.stats.StatisticsViewModel
import com.readawake.reader.ui.study.StudyHubScreen
import com.readawake.reader.ui.study.StudyHubViewModel

object Routes {
    const val BOOKSHELF = "bookshelf"
    const val SETTINGS = "settings"
    const val STATISTICS = "statistics"
    const val STUDY_HUB = "study_hub"
    const val STUDIO = "studio"
    const val FLASHCARDS = "flashcards"
    const val FLASHCARD_REVIEW = "flashcards/review?deck={deck}&dueOnly={dueOnly}"
    const val READER = "reader/{bookId}?page={page}"
    const val COVER_PAGE_STUDIO = "cover_page_studio?coverId={coverId}&duplicate={duplicate}&template={template}"

    fun readerRoute(bookId: Long, page: Int = -1): String = "reader/$bookId?page=$page"

    fun coverPageStudioRoute(
        coverId: Long? = null,
        duplicate: Boolean = false,
        templateName: String? = null
    ): String {
        val safeId = coverId ?: -1L
        val tpl = templateName.orEmpty()
        return "cover_page_studio?coverId=$safeId&duplicate=$duplicate&template=$tpl"
    }

    fun flashcardReviewRoute(deckName: String?, dueOnly: Boolean): String {
        return if (deckName.isNullOrBlank()) {
            "flashcards/review?dueOnly=$dueOnly"
        } else {
            "flashcards/review?deck=${Uri.encode(deckName)}&dueOnly=$dueOnly"
        }
    }
}

private enum class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LIBRARY(
        route = Routes.BOOKSHELF,
        label = "Library",
        selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook
    ),
    STUDY_HUB(
        route = Routes.STUDY_HUB,
        label = "Study",
        selectedIcon = Icons.Filled.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks
    ),
    STUDIO(
        route = Routes.STUDIO,
        label = "Studio",
        selectedIcon = Icons.Filled.AutoAwesomeMosaic,
        unselectedIcon = Icons.Outlined.AutoAwesomeMosaic
    ),
    FLASHCARDS(
        route = Routes.FLASHCARDS,
        label = "Cards",
        selectedIcon = Icons.Filled.Style,
        unselectedIcon = Icons.Outlined.Style
    ),
    STATS(
        route = Routes.STATISTICS,
        label = "Stats",
        selectedIcon = Icons.Filled.BarChart,
        unselectedIcon = Icons.Outlined.BarChart
    )
}

private val TOP_LEVEL_ROUTES = TopLevelTab.entries.map { it.route }.toSet()

@Composable
fun AppNavGraph(
    application: Application,
    container: AppContainer,
    pendingOpenBookId: Long?,
    onPendingBookConsumed: () -> Unit,
    onRegisterVolumeKeyHandler: (((KeyEvent) -> Boolean)?) -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopNav = currentRoute in TOP_LEVEL_ROUTES

    LaunchedEffect(pendingOpenBookId) {
        if (pendingOpenBookId != null) {
            navController.navigate(Routes.readerRoute(pendingOpenBookId)) {
                launchSingleTop = true
            }
            onPendingBookConsumed()
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Preserve NavHost state across portrait/landscape layout transitions
    val navHostContent = remember(navController, application, container, onRegisterVolumeKeyHandler) {
        movableContentOf {
            AppNavHost(
                navController = navController,
                application = application,
                container = container,
                onNavigateToTab = ::navigateToTab,
                onRegisterVolumeKeyHandler = onRegisterVolumeKeyHandler
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val adaptiveSpec = remember(maxWidth) {
            AdaptiveLayoutSpec.fromWidthDp(maxWidth.value)
        }

        CompositionLocalProvider(LocalAdaptiveLayoutSpec provides adaptiveSpec) {
            if (adaptiveSpec.useNavigationRail) {
                val railStartInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Start + WindowInsetsSides.Vertical
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    if (showTopNav) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = railStartInsets
                        ) {
                            Spacer(modifier = Modifier.weight(0.25f))
                            TopLevelTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    alwaysShowLabel = true,
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    }

                    val contentModifier = if (showTopNav) {
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .consumeWindowInsets(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
                            )
                    } else {
                        Modifier.fillMaxSize()
                    }
                    Box(modifier = contentModifier) {
                        navHostContent()
                    }
                }
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (showTopNav) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 3.dp,
                                windowInsets = WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                                )
                            ) {
                                TopLevelTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                softWrap = false,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                            .consumeWindowInsets(innerPadding)
                            .let { mod ->
                                if (showTopNav) {
                                    mod.windowInsetsPadding(
                                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                                    )
                                } else {
                                    mod
                                }
                            }
                    ) {
                        navHostContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    application: Application,
    container: AppContainer,
    onNavigateToTab: (String) -> Unit,
    onRegisterVolumeKeyHandler: (((KeyEvent) -> Boolean)?) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = Routes.BOOKSHELF
    ) {
        composable(Routes.BOOKSHELF) {
            val vm: BookshelfViewModel = viewModel(
                factory = BookshelfViewModel.Factory(
                    bookRepository = container.bookRepository,
                    preferencesRepository = container.preferencesRepository
                )
            )
            BookshelfScreen(
                viewModel = vm,
                onOpenBook = { bookId ->
                    navController.navigate(Routes.readerRoute(bookId))
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(Routes.STUDY_HUB) {
            val vm: StudyHubViewModel = viewModel(
                factory = StudyHubViewModel.Factory(
                    bookRepository = container.bookRepository,
                    studyRepository = container.studyRepository,
                    coverPageRepository = container.coverPageRepository,
                    universityProfileRepository = container.universityProfileRepository,
                    preferencesRepository = container.preferencesRepository
                )
            )
            StudyHubScreen(
                viewModel = vm,
                onOpenBookAtLocation = { bookId, page ->
                    navController.navigate(Routes.readerRoute(bookId, page))
                },
                onOpenStudioTab = {
                    onNavigateToTab(Routes.STUDIO)
                },
                onOpenFlashcards = {
                    onNavigateToTab(Routes.FLASHCARDS)
                },
                onOpenStatistics = {
                    onNavigateToTab(Routes.STATISTICS)
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(Routes.STUDIO) {
            val vm: StudioHomeViewModel = viewModel(
                factory = StudioHomeViewModel.Factory(
                    universityProfileRepository = container.universityProfileRepository,
                    coverPageRepository = container.coverPageRepository,
                    preferencesRepository = container.preferencesRepository
                )
            )
            StudioHomeScreen(
                viewModel = vm,
                onCreateCover = { tpl ->
                    navController.navigate(
                        Routes.coverPageStudioRoute(templateName = tpl?.name)
                    )
                },
                onEditCover = { coverId ->
                    navController.navigate(Routes.coverPageStudioRoute(coverId = coverId))
                },
                onDuplicateCover = { coverId ->
                    navController.navigate(
                        Routes.coverPageStudioRoute(coverId = coverId, duplicate = true)
                    )
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(
            route = Routes.COVER_PAGE_STUDIO,
            arguments = listOf(
                navArgument("coverId") {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument("duplicate") {
                    type = NavType.BoolType
                    defaultValue = false
                },
                navArgument("template") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val rawCoverId = backStackEntry.arguments?.getLong("coverId") ?: -1L
            val initialCoverId = rawCoverId.takeIf { it > 0L }
            val duplicate = backStackEntry.arguments?.getBoolean("duplicate") ?: false
            val templateRaw = backStackEntry.arguments?.getString("template")
            val initialTemplate = CoverTemplateId.entries.firstOrNull { it.name == templateRaw }
            val vm: CoverPageStudioViewModel = viewModel(
                key = "cover_studio_${rawCoverId}_${duplicate}_${templateRaw.orEmpty()}",
                factory = CoverPageStudioViewModel.Factory(
                    application = application,
                    coverPageRepository = container.coverPageRepository,
                    universityProfileRepository = container.universityProfileRepository,
                    preferencesRepository = container.preferencesRepository,
                    bookRepository = container.bookRepository,
                    initialCoverId = initialCoverId,
                    duplicateMode = duplicate,
                    initialTemplateId = initialTemplate
                )
            )
            CoverPageStudioScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() },
                onOpenPdfBook = { bookId ->
                    navController.navigate(Routes.readerRoute(bookId))
                }
            )
        }

        composable(Routes.FLASHCARDS) {
            val vm: FlashcardsViewModel = viewModel(
                factory = FlashcardsViewModel.Factory(
                    bookRepository = container.bookRepository,
                    studyRepository = container.studyRepository
                )
            )
            FlashcardsScreen(
                viewModel = vm,
                onStartReview = { deckName, dueOnly ->
                    navController.navigate(Routes.flashcardReviewRoute(deckName, dueOnly))
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(
            route = Routes.FLASHCARD_REVIEW,
            arguments = listOf(
                navArgument("deck") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("dueOnly") {
                    type = NavType.BoolType
                    defaultValue = true
                }
            )
        ) { backStackEntry ->
            val deckName = backStackEntry.arguments?.getString("deck")
            val dueOnly = backStackEntry.arguments?.getBoolean("dueOnly") ?: true
            val vm: FlashcardsViewModel = viewModel(
                factory = FlashcardsViewModel.Factory(
                    bookRepository = container.bookRepository,
                    studyRepository = container.studyRepository
                )
            )
            FlashcardRevisionScreen(
                viewModel = vm,
                deckName = deckName,
                dueOnly = dueOnly,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Routes.STATISTICS) {
            val vm: StatisticsViewModel = viewModel(
                factory = StatisticsViewModel.Factory(
                    bookRepository = container.bookRepository,
                    studyRepository = container.studyRepository,
                    preferencesRepository = container.preferencesRepository
                )
            )
            StatisticsScreen(
                viewModel = vm,
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(Routes.SETTINGS) {
            val vm: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(
                    preferencesRepository = container.preferencesRepository,
                    backupManager = container.backupManager
                )
            )
            SettingsScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.READER,
            arguments = listOf(
                navArgument("bookId") { type = NavType.LongType },
                navArgument("page") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getLong("bookId") ?: return@composable
            val targetPage = backStackEntry.arguments?.getInt("page") ?: -1
            val vm: ReaderViewModel = viewModel(
                key = "reader_${bookId}_$targetPage",
                factory = ReaderViewModel.Factory(
                    application = application,
                    bookId = bookId,
                    initialPageOverride = targetPage,
                    bookRepository = container.bookRepository,
                    studyRepository = container.studyRepository,
                    preferencesRepository = container.preferencesRepository
                )
            )
            ReaderScreen(
                bookId = bookId,
                viewModel = vm,
                onRegisterVolumeKeyHandler = onRegisterVolumeKeyHandler,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}