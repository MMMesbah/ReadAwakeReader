package com.readawake.reader.data.repository

import com.readawake.reader.data.local.BookmarkDao
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.data.local.HighlightDao
import com.readawake.reader.data.local.HighlightEntity
import com.readawake.reader.data.local.ReadingSessionDao
import com.readawake.reader.data.local.ReadingSessionEntity
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class StudyRepository(
    private val bookmarkDao: BookmarkDao,
    private val readingSessionDao: ReadingSessionDao,
    private val highlightDao: HighlightDao
) {

    fun observeAllBookmarks(): Flow<List<BookmarkEntity>> =
        bookmarkDao.observeAllBookmarks()

    fun observeBookmarksForBook(bookId: Long): Flow<List<BookmarkEntity>> =
        bookmarkDao.observeBookmarksForBook(bookId)

    fun observeAllHighlights(): Flow<List<HighlightEntity>> =
        highlightDao.observeAllHighlights()

    fun observeHighlightsForBook(bookId: Long): Flow<List<HighlightEntity>> =
        highlightDao.observeHighlightsForBook(bookId)

    fun observeHighlightsForChapter(bookId: Long, chapterOrPageIndex: Int): Flow<List<HighlightEntity>> =
        highlightDao.observeHighlightsForChapter(bookId, chapterOrPageIndex)

    fun observeAllSessions(): Flow<List<ReadingSessionEntity>> =
        readingSessionDao.observeAllSessions()

    fun observeRecentSessions(limit: Int = 20): Flow<List<ReadingSessionEntity>> =
        readingSessionDao.observeRecentSessions(limit)

    suspend fun toggleBookmark(
        bookId: Long,
        pageIndex: Int,
        chapterTitle: String
    ): Boolean = withContext(Dispatchers.IO) {
        val existing = bookmarkDao.getBookmarkAtPage(bookId, pageIndex)
        if (existing != null) {
            bookmarkDao.deleteById(existing.id)
            false
        } else {
            bookmarkDao.insert(
                BookmarkEntity(
                    bookId = bookId,
                    pageIndex = pageIndex,
                    chapterTitle = chapterTitle,
                    note = "",
                    createdAt = System.currentTimeMillis()
                )
            )
            true
        }
    }

    suspend fun upsertBookmarkWithNote(
        bookId: Long,
        pageIndex: Int,
        chapterTitle: String,
        note: String
    ) = withContext(Dispatchers.IO) {
        val existing = bookmarkDao.getBookmarkAtPage(bookId, pageIndex)
        if (existing != null) {
            bookmarkDao.updateNote(existing.id, note.trim())
        } else {
            bookmarkDao.insert(
                BookmarkEntity(
                    bookId = bookId,
                    pageIndex = pageIndex,
                    chapterTitle = chapterTitle,
                    note = note.trim(),
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun updateBookmarkNote(bookmarkId: Long, note: String) = withContext(Dispatchers.IO) {
        bookmarkDao.updateNote(bookmarkId, note.trim())
    }

    suspend fun deleteBookmark(bookmarkId: Long) = withContext(Dispatchers.IO) {
        bookmarkDao.deleteById(bookmarkId)
    }

    suspend fun addHighlight(
        bookId: Long,
        chapterOrPageIndex: Int,
        startOffset: Int,
        endOffset: Int,
        selectedText: String,
        colorKey: HighlightColor,
        note: String
    ): Long = withContext(Dispatchers.IO) {
        val safeStart = startOffset.coerceAtLeast(0)
        val safeEnd = endOffset.coerceAtLeast(safeStart + 1)
        highlightDao.insert(
            HighlightEntity(
                bookId = bookId,
                chapterOrPageIndex = chapterOrPageIndex,
                startOffset = safeStart,
                endOffset = safeEnd,
                selectedText = selectedText.trim(),
                colorKey = colorKey,
                note = note.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateHighlightDetails(
        highlightId: Long,
        colorKey: HighlightColor,
        note: String
    ) = withContext(Dispatchers.IO) {
        highlightDao.updateHighlightDetails(highlightId, colorKey, note.trim())
    }

    suspend fun updateHighlightNote(highlightId: Long, note: String) = withContext(Dispatchers.IO) {
        highlightDao.updateNote(highlightId, note.trim())
    }

    suspend fun deleteHighlight(highlightId: Long) = withContext(Dispatchers.IO) {
        highlightDao.deleteById(highlightId)
    }

    suspend fun recordReadingSession(
        bookId: Long,
        durationSeconds: Long,
        pagesRead: Int,
        epochDay: Long = LocalDate.now().toEpochDay(),
        timestamp: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        if (durationSeconds <= 0L) return@withContext
        readingSessionDao.insert(
            ReadingSessionEntity(
                bookId = bookId,
                dateEpochDay = epochDay,
                durationSeconds = durationSeconds,
                pagesRead = pagesRead.coerceAtLeast(0),
                timestamp = timestamp
            )
        )
    }
}
