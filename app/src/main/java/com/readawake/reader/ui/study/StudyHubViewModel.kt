package com.readawake.reader.ui.study

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.data.repository.BookRepository
import com.readawake.reader.data.repository.StudyRepository
import com.readawake.reader.domain.StudyHubFilterEngine
import com.readawake.reader.domain.StudyHubItem
import com.readawake.reader.domain.StudyHubTypeFilter
import com.readawake.reader.domain.StudySortOrder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudyHubUiState(
    val items: List<StudyHubItem> = emptyList(),
    val availableBooks: List<BookEntity> = emptyList(),
    val totalCount: Int = 0,
    val searchQuery: String = "",
    val typeFilter: StudyHubTypeFilter = StudyHubTypeFilter.ALL,
    val selectedBookId: Long? = null,
    val selectedColor: HighlightColor? = null,
    val sortOrder: StudySortOrder = StudySortOrder.NEWEST_FIRST
)

class StudyHubViewModel(
    bookRepository: BookRepository,
    private val studyRepository: StudyRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val typeFilter = MutableStateFlow(StudyHubTypeFilter.ALL)
    private val selectedBookId = MutableStateFlow<Long?>(null)
    private val selectedColor = MutableStateFlow<HighlightColor?>(null)
    private val sortOrder = MutableStateFlow(StudySortOrder.NEWEST_FIRST)

    private data class FilterCriteria(
        val query: String,
        val type: StudyHubTypeFilter,
        val bookId: Long?,
        val color: HighlightColor?,
        val sort: StudySortOrder
    )

    private val criteriaFlow = combine(
        searchQuery,
        typeFilter,
        selectedBookId,
        selectedColor,
        sortOrder
    ) { query, type, bookId, color, sort ->
        FilterCriteria(query, type, bookId, color, sort)
    }

    val uiState: StateFlow<StudyHubUiState> = combine(
        bookRepository.observeAllBooks(),
        studyRepository.observeAllBookmarks(),
        studyRepository.observeAllHighlights(),
        criteriaFlow
    ) { books, bookmarks, highlights, criteria ->
        val bookMap = books.associateBy { it.id }

        val unified = buildList {
            for (bm in bookmarks) {
                val book = bookMap[bm.bookId]
                add(
                    StudyHubItem.BookmarkItem(
                        bookmark = bm,
                        bookTitle = book?.title ?: "Removed Book",
                        bookFormat = book?.format ?: BookFormat.PDF
                    )
                )
            }
            for (hl in highlights) {
                val book = bookMap[hl.bookId]
                add(
                    StudyHubItem.HighlightItem(
                        highlight = hl,
                        bookTitle = book?.title ?: "Removed Book",
                        bookFormat = book?.format ?: BookFormat.EPUB
                    )
                )
            }
        }

        val filtered = StudyHubFilterEngine.filterAndSort(
            items = unified,
            query = criteria.query,
            typeFilter = criteria.type,
            selectedBookId = criteria.bookId,
            selectedColor = criteria.color,
            sortOrder = criteria.sort
        )

        StudyHubUiState(
            items = filtered,
            availableBooks = books,
            totalCount = unified.size,
            searchQuery = criteria.query,
            typeFilter = criteria.type,
            selectedBookId = criteria.bookId,
            selectedColor = criteria.color,
            sortOrder = criteria.sort
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = StudyHubUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onTypeFilterSelected(filter: StudyHubTypeFilter) {
        typeFilter.value = filter
        if (filter == StudyHubTypeFilter.BOOKMARKS) {
            selectedColor.value = null
        }
    }

    fun onBookSelected(bookId: Long?) {
        selectedBookId.value = bookId
    }

    fun onColorSelected(color: HighlightColor?) {
        selectedColor.value = if (selectedColor.value == color) null else color
    }

    fun toggleSortOrder() {
        sortOrder.value = if (sortOrder.value == StudySortOrder.NEWEST_FIRST) {
            StudySortOrder.OLDEST_FIRST
        } else {
            StudySortOrder.NEWEST_FIRST
        }
    }

    fun updateNote(item: StudyHubItem, newNote: String) {
        viewModelScope.launch {
            when (item) {
                is StudyHubItem.BookmarkItem ->
                    studyRepository.updateBookmarkNote(item.bookmark.id, newNote)
                is StudyHubItem.HighlightItem ->
                    studyRepository.updateHighlightNote(item.highlight.id, newNote)
            }
        }
    }

    fun deleteItem(item: StudyHubItem) {
        viewModelScope.launch {
            when (item) {
                is StudyHubItem.BookmarkItem ->
                    studyRepository.deleteBookmark(item.bookmark.id)
                is StudyHubItem.HighlightItem ->
                    studyRepository.deleteHighlight(item.highlight.id)
            }
        }
    }

    class Factory(
        private val bookRepository: BookRepository,
        private val studyRepository: StudyRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudyHubViewModel(bookRepository, studyRepository) as T
        }
    }
}
