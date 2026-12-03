package com.readawake.reader.ui.navigation

import android.app.Application
import android.net.Uri
import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.readawake.reader.AppContainer
import com.readawake.reader.ui.bookshelf.BookshelfScreen
import com.readawake.reader.ui.bookshelf.BookshelfViewModel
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
    const val FLASHCARDS = "flashcards"
    const val FLASHCARD_REVIEW = "flashcards/review?deck={deck}&dueOnly={dueOnly}"
    const val READER = "reader/{bookId}?page={page}"

    fun readerRoute(bookId: Long, page: Int = -1): String = "reader/$bookId?page=$page"

    fun flashcardReviewRoute(deckName: String?, dueOnly: Boolean): String {
        return if (deckName.isNullOrBlank()) {
            "flashcards/review?dueOnly=$dueOnly"
        } else {
            "flashcards/review?deck=${Uri.encode(deckName)}&dueOnly=$dueOnly"
        }
    }
}

@Composable
fun AppNavGraph(
    application: Application,
    container: AppContainer,
    pendingOpenBookId: Long?,
    onPendingBookConsumed: () -> Unit,
    onRegisterVolumeKeyHandler: (((KeyEvent) -> Boolean)?) -> Unit
) {
    val navController = rememberNavController()

    LaunchedEffect(pendingOpenBookId) {
        if (pendingOpenBookId != null) {
            navController.navigate(Routes.readerRoute(pendingOpenBookId)) {
                launchSingleTop = true
            }
            onPendingBookConsumed()
        }
    }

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
                onOpenStudyHub = {
                    navController.navigate(Routes.STUDY_HUB)
                },
                onOpenFlashcards = {
                    navController.navigate(Routes.FLASHCARDS)
                },
                onOpenStatistics = {
                    navController.navigate(Routes.STATISTICS)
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
                    studyRepository = container.studyRepository
                )
            )
            StudyHubScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() },
                onOpenBookAtLocation = { bookId, page ->
                    navController.navigate(Routes.readerRoute(bookId, page))
                },
                onOpenFlashcards = {
                    navController.navigate(Routes.FLASHCARDS)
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
                onNavigateBack = { navController.popBackStack() },
                onStartReview = { deckName, dueOnly ->
                    navController.navigate(Routes.flashcardReviewRoute(deckName, dueOnly))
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
                onNavigateBack = { navController.popBackStack() }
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
