package com.readawake.reader.ui.bookshelf

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.preferences.UserPreferencesRepository
import com.readawake.reader.data.repository.BookRepository
import com.readawake.reader.domain.BookshelfFilter
import com.readawake.reader.domain.BookshelfFilterEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BookshelfUiState(
    val books: List<BookEntity> = emptyList(),
    val continueReadingBook: BookEntity? = null,
    val totalLibraryCount: Int = 0,
    val searchQuery: String = "",
    val selectedFilter: BookshelfFilter = BookshelfFilter.ALL,
    val isGridLayout: Boolean = false,
    val isImporting: Boolean = false
)

sealed interface BookshelfEvent {
    data class ImportSucceeded(val book: BookEntity) : BookshelfEvent
    data class ShowMessage(val message: String) : BookshelfEvent
}

class BookshelfViewModel(
    private val bookRepository: BookRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(BookshelfFilter.ALL)
    private val isImporting = MutableStateFlow(false)

    private val _events = MutableSharedFlow<BookshelfEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<BookshelfUiState> = combine(
        bookRepository.observeAllBooks(),
        searchQuery,
        selectedFilter,
        preferencesRepository.settingsFlow,
        isImporting
    ) { allBooks, query, filter, settings, importing ->
        val latestOpened = allBooks
            .filter { it.lastOpenedAt != null }
            .maxByOrNull { it.lastOpenedAt ?: 0L }
        BookshelfUiState(
            books = BookshelfFilterEngine.filterAndSort(allBooks, query, filter),
            continueReadingBook = latestOpened,
            totalLibraryCount = allBooks.size,
            searchQuery = query,
            selectedFilter = filter,
            isGridLayout = settings.isGridLayout,
            isImporting = importing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = BookshelfUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onFilterSelected(filter: BookshelfFilter) {
        selectedFilter.value = filter
    }

    fun toggleLayoutMode() {
        val next = !uiState.value.isGridLayout
        viewModelScope.launch {
            preferencesRepository.setGridLayout(next)
        }
    }

    fun toggleFavorite(book: BookEntity) {
        viewModelScope.launch {
            bookRepository.setFavorite(book.id, !book.isFavorite)
        }
    }

    fun deleteBook(book: BookEntity) {
        viewModelScope.launch {
            bookRepository.deleteBook(book)
            _events.emit(BookshelfEvent.ShowMessage("Removed \"${book.title}\""))
        }
    }

    fun importBook(uri: Uri) {
        if (isImporting.value) return
        viewModelScope.launch {
            isImporting.value = true
            try {
                bookRepository.importBook(uri)
                    .onSuccess { book ->
                        _events.emit(BookshelfEvent.ImportSucceeded(book))
                    }
                    .onFailure { err ->
                        _events.emit(
                            BookshelfEvent.ShowMessage(
                                err.message ?: "Failed to import book."
                            )
                        )
                    }
            } finally {
                isImporting.value = false
            }
        }
    }

    class Factory(
        private val bookRepository: BookRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BookshelfViewModel(bookRepository, preferencesRepository) as T
        }
    }
}