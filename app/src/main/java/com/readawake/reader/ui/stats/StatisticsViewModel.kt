package com.readawake.reader.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.ReadingSessionEntity
import com.readawake.reader.data.repository.BookRepository
import com.readawake.reader.data.repository.StudyRepository
import com.readawake.reader.domain.ReadingStatisticsCalculator
import com.readawake.reader.domain.ReadingStatisticsSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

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
    val recentSessions: List<SessionDisplayItem> = emptyList()
)

class StatisticsViewModel(
    bookRepository: BookRepository,
    studyRepository: StudyRepository
) : ViewModel() {

    val uiState: StateFlow<StatisticsUiState> = combine(
        studyRepository.observeAllSessions(),
        bookRepository.observeAllBooks()
    ) { sessions: List<ReadingSessionEntity>, books: List<BookEntity> ->
        val summary = ReadingStatisticsCalculator.calculate(sessions, books)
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
            recentSessions = recent
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = StatisticsUiState()
    )

    class Factory(
        private val bookRepository: BookRepository,
        private val studyRepository: StudyRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatisticsViewModel(bookRepository, studyRepository) as T
        }
    }
}
