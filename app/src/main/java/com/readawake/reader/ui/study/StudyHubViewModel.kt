package com.readawake.reader.ui.study

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.readawake.reader.data.export.StudyPdfExporter
import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.data.preferences.UserPreferencesRepository
import com.readawake.reader.data.repository.BookRepository
import com.readawake.reader.data.repository.CoverPageRepository
import com.readawake.reader.data.repository.StudyRepository
import com.readawake.reader.data.repository.UniversityProfileRepository
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.ReadingStatisticsCalculator
import com.readawake.reader.domain.StudentProfile
import com.readawake.reader.domain.StudyExportFormatter
import com.readawake.reader.domain.StudyHubFilterEngine
import com.readawake.reader.domain.StudyHubItem
import com.readawake.reader.domain.StudyHubTypeFilter
import com.readawake.reader.domain.StudySortOrder
import com.readawake.reader.domain.UniversityProfile
import java.text.DateFormat
import java.time.LocalDate
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class StudyExportFormat(
    val label: String,
    val description: String,
    val mimeType: String,
    val extension: String
) {
    MARKDOWN("Markdown (.md)", "Headings, quotes & notes for PKM apps", "text/markdown", "md"),
    PLAIN_TEXT("Plain Text (.txt)", "Clean offline text study sheet", "text/plain", "txt"),
    PDF("Printable PDF (.pdf)", "Formatted A4 study sheet ready to print", "application/pdf", "pdf")
}

enum class StudyExportScope {
    CURRENT_VIEW,
    ALL_BOOKS
}

data class StudyHubUiState(
    val items: List<StudyHubItem> = emptyList(),
    val allItems: List<StudyHubItem> = emptyList(),
    val availableBooks: List<BookEntity> = emptyList(),
    val availableDecks: List<String> = emptyList(),
    val coverHistory: List<CoverPageData> = emptyList(),
    val activeUniversity: UniversityProfile = UniversityProfile.OFFICIAL_SU_PRESET,
    val studentProfile: StudentProfile = StudentProfile(),
    val dueFlashcardsCount: Int = 0,
    val totalFlashcardsCount: Int = 0,
    val highlightsCount: Int = 0,
    val bookmarksCount: Int = 0,
    val todayReadingMinutes: Int = 0,
    val dailyGoalMinutes: Int = 30,
    val currentStreakDays: Int = 0,
    val totalCount: Int = 0,
    val searchQuery: String = "",
    val typeFilter: StudyHubTypeFilter = StudyHubTypeFilter.ALL,
    val selectedBookId: Long? = null,
    val selectedColor: HighlightColor? = null,
    val sortOrder: StudySortOrder = StudySortOrder.NEWEST_FIRST
)

class StudyHubViewModel(
    bookRepository: BookRepository,
    private val studyRepository: StudyRepository,
    private val coverPageRepository: CoverPageRepository,
    universityProfileRepository: UniversityProfileRepository,
    private val preferencesRepository: UserPreferencesRepository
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

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val baseStateFlow = combine(
        bookRepository.observeAllBooks(),
        studyRepository.observeAllBookmarks(),
        studyRepository.observeAllHighlights(),
        studyRepository.observeAllFlashcards(),
        criteriaFlow
    ) { books, bookmarks, highlights, flashcards, criteria ->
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

        val sortedAll = StudyHubFilterEngine.filterAndSort(
            items = unified,
            query = "",
            typeFilter = StudyHubTypeFilter.ALL,
            selectedBookId = null,
            selectedColor = null,
            sortOrder = criteria.sort
        )

        val filtered = StudyHubFilterEngine.filterAndSort(
            items = unified,
            query = criteria.query,
            typeFilter = criteria.type,
            selectedBookId = criteria.bookId,
            selectedColor = criteria.color,
            sortOrder = criteria.sort
        )

        val todayEpoch = LocalDate.now().toEpochDay()
        val dueCardsCount = flashcards.count { it.nextReviewEpochDay <= todayEpoch }

        StudyHubUiState(
            items = filtered,
            allItems = sortedAll,
            availableBooks = books,
            availableDecks = flashcards.map { it.deckName }.distinct().sorted(),
            dueFlashcardsCount = dueCardsCount,
            totalFlashcardsCount = flashcards.size,
            highlightsCount = highlights.size,
            bookmarksCount = bookmarks.size,
            totalCount = unified.size,
            searchQuery = criteria.query,
            typeFilter = criteria.type,
            selectedBookId = criteria.bookId,
            selectedColor = criteria.color,
            sortOrder = criteria.sort
        )
    }

    private data class StudioProfileBundle(
        val covers: List<CoverPageData>,
        val studentProfile: StudentProfile,
        val activeUniversity: UniversityProfile
    )

    private val studioBundleFlow = combine(
        coverPageRepository.observeHistory(),
        preferencesRepository.studentProfileFlow,
        universityProfileRepository.observeAllProfiles(),
        preferencesRepository.activeUniversityProfileIdFlow
    ) { covers, profile, universities, activeUniId ->
        val activeUni = universities.firstOrNull { it.id == activeUniId }
            ?: UniversityProfile.OFFICIAL_SU_PRESET
        StudioProfileBundle(
            covers = covers,
            studentProfile = profile,
            activeUniversity = activeUni
        )
    }

    val uiState: StateFlow<StudyHubUiState> = combine(
        baseStateFlow,
        studioBundleFlow,
        studyRepository.observeAllSessions(),
        preferencesRepository.settingsFlow
    ) { baseState, bundle, sessions, settings ->
        val statsSummary = ReadingStatisticsCalculator.calculate(
            sessions = sessions,
            books = baseState.availableBooks
        )
        baseState.copy(
            coverHistory = bundle.covers,
            activeUniversity = bundle.activeUniversity,
            studentProfile = bundle.studentProfile,
            todayReadingMinutes = (statsSummary.todaySeconds / 60L).toInt(),
            dailyGoalMinutes = settings.dailyGoalMinutes,
            currentStreakDays = statsSummary.currentStreakDays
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

    fun turnIntoFlashcard(
        bookId: Long?,
        deckName: String,
        front: String,
        back: String
    ) {
        viewModelScope.launch {
            val cleanedDeck = deckName.trim().ifEmpty { "General Study" }
            studyRepository.createFlashcard(
                deckName = cleanedDeck,
                front = front,
                back = back,
                bookId = bookId
            )
            _events.tryEmit("Flashcard added to \"$cleanedDeck\"")
        }
    }

    fun exportStudySheetToUri(
        contentResolver: ContentResolver,
        uri: Uri,
        format: StudyExportFormat,
        scope: StudyExportScope
    ) {
        viewModelScope.launch {
            val state = uiState.value
            val exportItems = when (scope) {
                StudyExportScope.CURRENT_VIEW -> state.items
                StudyExportScope.ALL_BOOKS -> state.allItems
            }
            if (exportItems.isEmpty()) {
                _events.tryEmit("Nothing to export for the selected scope.")
                return@launch
            }
            val sheetTitle = when {
                scope == StudyExportScope.ALL_BOOKS -> "ReadAwake Complete Study Notes"
                state.selectedBookId != null -> {
                    val bookTitle = state.availableBooks
                        .firstOrNull { it.id == state.selectedBookId }
                        ?.title ?: "Book"
                    "$bookTitle — Study Notes"
                }
                else -> "ReadAwake Filtered Study Notes"
            }
            val exportedAtLabel = DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM,
                DateFormat.SHORT
            ).format(Date())

            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val stream = contentResolver.openOutputStream(uri)
                        ?: error("Unable to open destination file.")
                    stream.use { output ->
                        when (format) {
                            StudyExportFormat.MARKDOWN -> {
                                val md = StudyExportFormatter.formatStudySheetMarkdown(
                                    title = sheetTitle,
                                    items = exportItems,
                                    exportedAtLabel = exportedAtLabel
                                )
                                output.write(md.toByteArray(Charsets.UTF_8))
                            }
                            StudyExportFormat.PLAIN_TEXT -> {
                                val txt = StudyExportFormatter.formatStudySheetPlainText(
                                    title = sheetTitle,
                                    items = exportItems,
                                    exportedAtLabel = exportedAtLabel
                                )
                                output.write(txt.toByteArray(Charsets.UTF_8))
                            }
                            StudyExportFormat.PDF -> {
                                StudyPdfExporter.exportStudySheetPdf(
                                    outputStream = output,
                                    title = sheetTitle,
                                    items = exportItems,
                                    exportedAtLabel = exportedAtLabel
                                )
                            }
                        }
                    }
                }
            }

            result.fold(
                onSuccess = {
                    _events.tryEmit("Exported ${exportItems.size} items as ${format.label}")
                },
                onFailure = { error ->
                    _events.tryEmit("Export failed: ${error.localizedMessage ?: "Unknown error"}")
                }
            )
        }
    }

    fun deleteCoverPage(coverId: Long) {
        viewModelScope.launch {
            coverPageRepository.deleteById(coverId)
            _events.tryEmit("Removed saved cover page.")
        }
    }

    fun saveQuickStudentProfile(profile: StudentProfile) {
        viewModelScope.launch {
            preferencesRepository.saveStudentProfile(profile)
            _events.tryEmit("SU Student Profile saved for auto-fill.")
        }
    }

    class Factory(
        private val bookRepository: BookRepository,
        private val studyRepository: StudyRepository,
        private val coverPageRepository: CoverPageRepository,
        private val universityProfileRepository: UniversityProfileRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudyHubViewModel(
                bookRepository = bookRepository,
                studyRepository = studyRepository,
                coverPageRepository = coverPageRepository,
                universityProfileRepository = universityProfileRepository,
                preferencesRepository = preferencesRepository
            ) as T
        }
    }
}
