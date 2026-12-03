package com.readawake.reader.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.ReadingSessionEntity
import com.readawake.reader.data.preferences.ReaderSettings
import com.readawake.reader.data.preferences.UserPreferencesRepository
import com.readawake.reader.data.repository.BookRepository
import com.readawake.reader.data.repository.StudyRepository
import com.readawake.reader.domain.ReadingGoalsSummary
import com.readawake.reader.domain.ReadingStatisticsCalculator
import com.readawake.reader.domain.ReadingStatisticsSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SessionDisplayItem(
    val id: Long,
    val bookTitle: String,
    val durationSeconds: Long,
    val pagesRead: Int,
    val dateEpochDay: Long
)

data class StatisticsUiState(
    val summary: ReadingStatisticsSummary = ReadingStatisticsCalculator.calculate(
        sessions = emptyList(),
        books = emptyList()
    ),
    val goals: ReadingGoalsSummary = ReadingStatisticsCalculator.calculateGoals(
        sessions = emptyList(),
        dailyGoalMinutes = 30,
        weeklyGoalDays = 5
    ),
    val recentSessions: List<SessionDisplayItem> = emptyList()
)

class StatisticsViewModel(
    bookRepository: BookRepository,
    studyRepository: StudyRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<StatisticsUiState> = combine(
        studyRepository.observeAllSessions(),
        bookRepository.observeAllBooks(),
        preferencesRepository.settingsFlow
    ) { sessions: List<ReadingSessionEntity>, books: List<BookEntity>, settings: ReaderSettings ->
        val summary = ReadingStatisticsCalculator.calculate(sessions, books)
        val goals = ReadingStatisticsCalculator.calculateGoals(
            sessions = sessions,
            dailyGoalMinutes = settings.dailyGoalMinutes,
            weeklyGoalDays = settings.weeklyGoalDays
        )
        val booksById = books.associateBy { it.id }
        val recent = sessions.take(15).map { session ->
            SessionDisplayItem(
                id = session.id,
                bookTitle = booksById[session.bookId]?.title ?: "Removed Book",
                durationSeconds = session.durationSeconds,
                pagesRead = session.pagesRead,
                dateEpochDay = session.dateEpochDay
            )
        }
        StatisticsUiState(
            summary = summary,
            goals = goals,
            recentSessions = recent
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = StatisticsUiState()
    )

    fun updateGoals(dailyMinutes: Int, weeklyDays: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyGoalMinutes(dailyMinutes)
            preferencesRepository.setWeeklyGoalDays(weeklyDays)
        }
    }

    class Factory(
        private val bookRepository: BookRepository,
        private val studyRepository: StudyRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatisticsViewModel(
                bookRepository = bookRepository,
                studyRepository = studyRepository,
                preferencesRepository = preferencesRepository
            ) as T
        }
    }
}
