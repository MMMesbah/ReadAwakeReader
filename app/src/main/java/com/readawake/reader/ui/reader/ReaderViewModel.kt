package com.readawake.reader.ui.reader

import android.app.Application
import android.os.SystemClock
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.data.preferences.ReaderSettings
import com.readawake.reader.data.preferences.ReadingRulerStyle
import com.readawake.reader.data.preferences.ReadingTheme
import com.readawake.reader.data.preferences.UserPreferencesRepository
import com.readawake.reader.data.repository.BookRepository
import com.readawake.reader.data.repository.StudyRepository
import com.readawake.reader.domain.ReadingProgressCalculator
import com.readawake.reader.engine.epub.EpubBook
import com.readawake.reader.engine.pdf.PdfDocumentController
import com.readawake.reader.engine.tts.ReaderTtsController
import com.readawake.reader.engine.tts.TtsPlaybackState
import com.readawake.reader.engine.tts.TtsTextChunker
import com.readawake.reader.engine.tts.TtsUiState
import com.readawake.reader.engine.txt.TxtBook
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface LoadedDocument {
    data object Loading : LoadedDocument
    data class Error(val message: String) : LoadedDocument
    data class Pdf(val controller: PdfDocumentController, val pageCount: Int) : LoadedDocument
    data class Epub(val book: EpubBook) : LoadedDocument
    data class Txt(val book: TxtBook) : LoadedDocument
}

data class ReaderUiState(
    val book: BookEntity? = null,
    val document: LoadedDocument = LoadedDocument.Loading,
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val progressPercent: Float = 0f,
    val initialScrollIndex: Int = 0,
    val initialScrollOffset: Int = 0
)

sealed interface ReaderNoticeEvent {
    data class Message(val text: String) : ReaderNoticeEvent
    data class BookmarkAdded(val label: String) : ReaderNoticeEvent
}

class ReaderViewModel(
    private val application: Application,
    private val bookId: Long,
    private val bookRepository: BookRepository,
    private val studyRepository: StudyRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    val settings: StateFlow<ReaderSettings> = preferencesRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ReaderSettings()
    )

    val bookmarks: StateFlow<List<BookmarkEntity>> = studyRepository
        .observeBookmarksForBook(bookId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    private val ttsController = ReaderTtsController(application)
    val ttsState: StateFlow<TtsUiState> = ttsController.uiState

    private val _notices = MutableSharedFlow<ReaderNoticeEvent>(extraBufferCapacity = 8)
    val notices = _notices.asSharedFlow()

    private var pdfController: PdfDocumentController? = null
    private var saveJob: Job? = null

    private var latestPage: Int = 0
    private var latestTotalPages: Int = 1
    private var latestProgress: Float = 0f
    private var latestScrollIndex: Int = 0
    private var latestScrollOffset: Int = 0
    private var isDocumentLoaded: Boolean = false

    // Foreground reading session tracking
    private var activeSessionStartElapsedMs: Long? = null
    private var accumulatedSessionMs: Long = 0L
    private var minPageInSession: Int = 0
    private var maxPageInSession: Int = 0

    init {
        loadBook()
        viewModelScope.launch {
            val initialSettings = preferencesRepository.settingsFlow.first()
            ttsController.setSpeechRate(initialSettings.ttsSpeed)
        }
        viewModelScope.launch {
            ttsController.uiState.collect { tts ->
                val err = tts.errorMessage
                if (!err.isNullOrBlank()) {
                    _notices.emit(ReaderNoticeEvent.Message(err))
                    ttsController.clearError()
                }
            }
        }
    }

    private fun loadBook() {
        viewModelScope.launch {
            _uiState.update { it.copy(document = LoadedDocument.Loading) }
            val book = bookRepository.getBookById(bookId)
            if (book == null) {
                _uiState.update {
                    it.copy(document = LoadedDocument.Error("Book not found in your library."))
                }
                return@launch
            }

            _uiState.update { it.copy(book = book) }

            runCatching {
                when (book.format) {
                    BookFormat.PDF -> {
                        val controller = PdfDocumentController(application, book.uriString.toUri())
                        val count = controller.open().coerceAtLeast(1)
                        pdfController = controller
                        val restoredPage = ReadingProgressCalculator.clampPageIndex(book.currentPage, count)
                        val progress = ReadingProgressCalculator.calculatePageProgress(
                            currentPage = restoredPage,
                            totalPages = count,
                            hasOpened = true
                        )
                        initTracking(
                            page = restoredPage,
                            totalPages = count,
                            progress = progress,
                            scrollIndex = restoredPage,
                            scrollOffset = book.scrollOffset
                        )
                        _uiState.update {
                            it.copy(
                                book = book,
                                document = LoadedDocument.Pdf(controller, count),
                                currentPage = restoredPage,
                                totalPages = count,
                                progressPercent = progress,
                                initialScrollIndex = restoredPage,
                                initialScrollOffset = book.scrollOffset
                            )
                        }
                    }
                    BookFormat.EPUB -> {
                        val epub = bookRepository.loadEpubBook(book)
                        val count = epub.chapters.size.coerceAtLeast(1)
                        val restoredChapter = ReadingProgressCalculator.clampPageIndex(book.currentPage, count)
                        val progress = if (book.lastOpenedAt != null) {
                            book.progressPercent.coerceIn(0f, 100f)
                        } else {
                            ReadingProgressCalculator.calculateChapterProgress(restoredChapter, count, 0f, true)
                        }
                        initTracking(
                            page = restoredChapter,
                            totalPages = count,
                            progress = progress,
                            scrollIndex = book.scrollIndex,
                            scrollOffset = book.scrollOffset
                        )
                        _uiState.update {
                            it.copy(
                                book = book,
                                document = LoadedDocument.Epub(epub),
                                currentPage = restoredChapter,
                                totalPages = count,
                                progressPercent = progress,
                                initialScrollIndex = book.scrollIndex,
                                initialScrollOffset = book.scrollOffset
                            )
                        }
                    }
                    BookFormat.TXT -> {
                        val txt = bookRepository.loadTxtBook(book)
                        val count = txt.totalPages.coerceAtLeast(1)
                        val restoredPage = ReadingProgressCalculator.clampPageIndex(book.currentPage, count)
                        val progress = ReadingProgressCalculator.calculatePageProgress(
                            currentPage = restoredPage,
                            totalPages = count,
                            hasOpened = true
                        )
                        val restoredScrollIdx = book.scrollIndex.coerceIn(0, (txt.paragraphs.size - 1).coerceAtLeast(0))
                        initTracking(
                            page = restoredPage,
                            totalPages = count,
                            progress = progress,
                            scrollIndex = restoredScrollIdx,
                            scrollOffset = book.scrollOffset
                        )
                        _uiState.update {
                            it.copy(
                                book = book,
                                document = LoadedDocument.Txt(txt),
                                currentPage = restoredPage,
                                totalPages = count,
                                progressPercent = progress,
                                initialScrollIndex = restoredScrollIdx,
                                initialScrollOffset = book.scrollOffset
                            )
                        }
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        document = LoadedDocument.Error(
                            err.message ?: "Unable to open this file. It may have been moved or deleted."
                        )
                    )
                }
            }
        }
    }

    private fun initTracking(
        page: Int,
        totalPages: Int,
        progress: Float,
        scrollIndex: Int,
        scrollOffset: Int
    ) {
        latestPage = page
        latestTotalPages = totalPages
        latestProgress = progress
        latestScrollIndex = scrollIndex
        latestScrollOffset = scrollOffset
        minPageInSession = page
        maxPageInSession = page
        isDocumentLoaded = true
        saveProgressNow()
    }

    fun onReaderResumed() {
        if (activeSessionStartElapsedMs == null) {
            activeSessionStartElapsedMs = SystemClock.elapsedRealtime()
            minPageInSession = latestPage
            maxPageInSession = latestPage
        }
    }

    fun onReaderPausedAndFlush() {
        val startMs = activeSessionStartElapsedMs
        if (startMs != null) {
            val delta = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(0L)
            accumulatedSessionMs += delta
            activeSessionStartElapsedMs = null
        }

        if (isDocumentLoaded) {
            saveProgressNow()
            val durationSeconds = accumulatedSessionMs / 1_000L
            val pagesRead = (maxPageInSession - minPageInSession).coerceAtLeast(0)
            if (durationSeconds >= 1L) {
                accumulatedSessionMs = 0L
                minPageInSession = latestPage
                maxPageInSession = latestPage
                persistScope.launch {
                    studyRepository.recordReadingSession(
                        bookId = bookId,
                        durationSeconds = durationSeconds,
                        pagesRead = pagesRead
                    )
                }
            }
        }
    }

    fun onPageOrScrollChanged(
        pageIndex: Int,
        scrollIndex: Int,
        scrollOffset: Int,
        withinChapterFraction: Float = 0f
    ) {
        if (!isDocumentLoaded) return
        val total = latestTotalPages.coerceAtLeast(1)
        val clampedPage = ReadingProgressCalculator.clampPageIndex(pageIndex, total)
        val bookFormat = _uiState.value.book?.format
        val progress = if (bookFormat == BookFormat.EPUB) {
            ReadingProgressCalculator.calculateChapterProgress(
                currentChapter = clampedPage,
                totalChapters = total,
                withinChapterFraction = withinChapterFraction,
                hasOpened = true
            )
        } else {
            ReadingProgressCalculator.calculatePageProgress(
                currentPage = clampedPage,
                totalPages = total,
                hasOpened = true
            )
        }

        latestPage = clampedPage
        latestScrollIndex = scrollIndex
        latestScrollOffset = scrollOffset
        latestProgress = progress
        minPageInSession = minOf(minPageInSession, clampedPage)
        maxPageInSession = maxOf(maxPageInSession, clampedPage)

        _uiState.update {
            it.copy(
                currentPage = clampedPage,
                progressPercent = progress
            )
        }

        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(400L)
            persistProgress()
        }
    }

    fun selectEpubChapter(chapterIndex: Int) {
        val doc = _uiState.value.document as? LoadedDocument.Epub ?: return
        val total = doc.book.chapters.size.coerceAtLeast(1)
        val clamped = ReadingProgressCalculator.clampPageIndex(chapterIndex, total)
        val progress = ReadingProgressCalculator.calculateChapterProgress(clamped, total, 0f, true)
        latestPage = clamped
        latestScrollIndex = 0
        latestScrollOffset = 0
        latestProgress = progress
        minPageInSession = minOf(minPageInSession, clamped)
        maxPageInSession = maxOf(maxPageInSession, clamped)
        _uiState.update {
            it.copy(
                currentPage = clamped,
                progressPercent = progress,
                initialScrollIndex = 0,
                initialScrollOffset = 0
            )
        }
        saveProgressNow()

        if (ttsController.uiState.value.playbackState != TtsPlaybackState.IDLE) {
            ttsController.stop()
        }
    }

    fun saveProgressNow() {
        if (!isDocumentLoaded) return
        saveJob?.cancel()
        persistScope.launch {
            persistProgress()
        }
    }

    private suspend fun persistProgress() {
        bookRepository.updateReadingProgress(
            bookId = bookId,
            currentPage = latestPage,
            totalPages = latestTotalPages,
            progressPercent = latestProgress,
            scrollIndex = latestScrollIndex,
            scrollOffset = latestScrollOffset
        )
    }

    // --- TTS & Shake to Speak ---

    fun startOrToggleTts() {
        when (ttsController.uiState.value.playbackState) {
            TtsPlaybackState.PLAYING -> ttsController.pause()
            TtsPlaybackState.PAUSED -> ttsController.resume()
            TtsPlaybackState.IDLE -> speakFromCurrentLocation()
        }
    }

    fun toggleTtsFromShake() {
        when (ttsController.uiState.value.playbackState) {
            TtsPlaybackState.PLAYING, TtsPlaybackState.PAUSED -> {
                ttsController.stop()
                _notices.tryEmit(ReaderNoticeEvent.Message("Shake detected: Text-to-Speech stopped"))
            }
            TtsPlaybackState.IDLE -> {
                speakFromCurrentLocation(fromShake = true)
            }
        }
    }

    private fun speakFromCurrentLocation(fromShake: Boolean = false) {
        val rate = settings.value.ttsSpeed
        when (val doc = _uiState.value.document) {
            is LoadedDocument.Pdf -> {
                _notices.tryEmit(
                    ReaderNoticeEvent.Message(
                        "Text-to-Speech works on EPUB & TXT books. This PDF renders as images without extractable text."
                    )
                )
            }
            is LoadedDocument.Epub -> {
                val chapter = doc.book.chapters.getOrNull(_uiState.value.currentPage)
                if (chapter == null) {
                    _notices.tryEmit(ReaderNoticeEvent.Message("No readable chapter content available."))
                    return
                }
                val chunks = TtsTextChunker.extractEpubChapterChunks(chapter)
                ttsController.playChunks(chunks, startIndex = 0, rate = rate)
                if (fromShake) {
                    _notices.tryEmit(ReaderNoticeEvent.Message("Shake detected: Reading aloud"))
                }
            }
            is LoadedDocument.Txt -> {
                val startPara = latestScrollIndex.coerceIn(0, (doc.book.paragraphs.size - 1).coerceAtLeast(0))
                val chunks = TtsTextChunker.extractTxtChunks(doc.book, startParagraphIndex = startPara)
                ttsController.playChunks(chunks, startIndex = 0, rate = rate)
                if (fromShake) {
                    _notices.tryEmit(ReaderNoticeEvent.Message("Shake detected: Reading aloud"))
                }
            }
            else -> Unit
        }
    }

    fun pauseTts() = ttsController.pause()

    fun resumeTts() = ttsController.resume()

    fun stopTts() = ttsController.stop()

    fun setTtsSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        ttsController.setSpeechRate(clamped)
        viewModelScope.launch {
            preferencesRepository.setTtsSpeed(clamped)
        }
    }

    fun setShakeToSpeakEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setShakeToSpeakEnabled(enabled) }
    }

    // --- Bookmarks & Notes ---

    fun currentChapterOrPageLabel(): String {
        val page = _uiState.value.currentPage
        return when (val doc = _uiState.value.document) {
            is LoadedDocument.Epub -> doc.book.chapters.getOrNull(page)?.title ?: "Chapter ${page + 1}"
            else -> "Page ${page + 1}"
        }
    }

    fun toggleBookmarkAtCurrentPage() {
        if (!isDocumentLoaded) return
        val page = _uiState.value.currentPage
        val chapterLabel = currentChapterOrPageLabel()
        val isEpub = _uiState.value.document is LoadedDocument.Epub
        val unit = if (isEpub) "Chapter" else "Page"
        viewModelScope.launch {
            val added = studyRepository.toggleBookmark(
                bookId = bookId,
                pageIndex = page,
                chapterTitle = chapterLabel
            )
            if (added) {
                _notices.emit(ReaderNoticeEvent.BookmarkAdded("$unit ${page + 1}"))
            } else {
                _notices.emit(ReaderNoticeEvent.Message("Removed bookmark at $unit ${page + 1}"))
            }
        }
    }

    fun saveNoteForPage(pageIndex: Int, chapterTitle: String, note: String) {
        viewModelScope.launch {
            studyRepository.upsertBookmarkWithNote(
                bookId = bookId,
                pageIndex = pageIndex,
                chapterTitle = chapterTitle,
                note = note
            )
        }
    }

    fun updateBookmarkNote(bookmarkId: Long, note: String) {
        viewModelScope.launch {
            studyRepository.updateBookmarkNote(bookmarkId, note)
        }
    }

    fun deleteBookmark(bookmarkId: Long) {
        viewModelScope.launch {
            studyRepository.deleteBookmark(bookmarkId)
        }
    }

    // --- Reading Ruler & Preferences ---

    fun setReadingRulerEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setReadingRulerEnabled(enabled) }
    }

    fun setReadingRulerStyle(style: ReadingRulerStyle) {
        viewModelScope.launch { preferencesRepository.setReadingRulerStyle(style) }
    }

    fun setReadingRulerPositionFraction(fraction: Float) {
        viewModelScope.launch { preferencesRepository.setReadingRulerPositionFraction(fraction) }
    }

    fun setReadingRulerBandHeightDp(heightDp: Float) {
        viewModelScope.launch { preferencesRepository.setReadingRulerBandHeightDp(heightDp) }
    }

    fun setReadingRulerOpacity(opacity: Float) {
        viewModelScope.launch { preferencesRepository.setReadingRulerOpacity(opacity) }
    }

    fun setReadingTheme(theme: ReadingTheme) {
        viewModelScope.launch { preferencesRepository.setDefaultReadingTheme(theme) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setKeepScreenOn(enabled) }
    }

    fun setVolumeKeyPaging(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setVolumeKeyPaging(enabled) }
    }

    fun setFontSizeSp(sizeSp: Float) {
        viewModelScope.launch { preferencesRepository.setFontSizeSp(sizeSp) }
    }

    fun setLineSpacingMultiplier(multiplier: Float) {
        viewModelScope.launch { preferencesRepository.setLineSpacingMultiplier(multiplier) }
    }

    fun setJustifiedAlignment(justified: Boolean) {
        viewModelScope.launch { preferencesRepository.setJustifiedAlignment(justified) }
    }

    fun setParagraphIndentDp(indentDp: Float) {
        viewModelScope.launch { preferencesRepository.setParagraphIndentDp(indentDp) }
    }

    fun setHorizontalMarginDp(marginDp: Float) {
        viewModelScope.launch { preferencesRepository.setHorizontalMarginDp(marginDp) }
    }

    fun setAutoScrollSpeed(speed: Float) {
        viewModelScope.launch { preferencesRepository.setAutoScrollSpeed(speed) }
    }

    override fun onCleared() {
        onReaderPausedAndFlush()
        ttsController.shutdown()
        pdfController?.close()
        pdfController = null
        super.onCleared()
    }

    class Factory(
        private val application: Application,
        private val bookId: Long,
        private val bookRepository: BookRepository,
        private val studyRepository: StudyRepository,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReaderViewModel(
                application = application,
                bookId = bookId,
                bookRepository = bookRepository,
                studyRepository = studyRepository,
                preferencesRepository = preferencesRepository
            ) as T
        }
    }
}
