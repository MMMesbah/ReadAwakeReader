package com.readawake.reader.ui.navigation

import android.app.Application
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
import com.readawake.reader.ui.reader.ReaderScreen
import com.readawake.reader.ui.reader.ReaderViewModel
import com.readawake.reader.ui.settings.SettingsScreen
import com.readawake.reader.ui.settings.SettingsViewModel
import com.readawake.reader.ui.stats.StatisticsScreen
import com.readawake.reader.ui.stats.StatisticsViewModel

object Routes {
    const val BOOKSHELF = "bookshelf"
    const val SETTINGS = "settings"
    const val STATISTICS = "statistics"
    const val READER = "reader/{bookId}"

    fun readerRoute(bookId: Long): String = "reader/$bookId"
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
                onOpenStatistics = {
                    navController.navigate(Routes.STATISTICS)
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(Routes.STATISTICS) {
            val vm: StatisticsViewModel = viewModel(
                factory = StatisticsViewModel.Factory(
                    bookRepository = container.bookRepository,
                    studyRepository = container.studyRepository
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
                    preferencesRepository = container.preferencesRepository
                )
            )
            SettingsScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.READER,
            arguments = listOf(navArgument("bookId") { type = NavType.LongType })
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getLong("bookId") ?: return@composable
            val vm: ReaderViewModel = viewModel(
                key = "reader_$bookId",
                factory = ReaderViewModel.Factory(
                    application = application,
                    bookId = bookId,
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
