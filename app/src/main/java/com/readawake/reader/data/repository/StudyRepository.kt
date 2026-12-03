package com.readawake.reader.data.repository

import com.readawake.reader.data.local.BookmarkDao
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.data.local.ReadingSessionDao
import com.readawake.reader.data.local.ReadingSessionEntity
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class StudyRepository(
    private val bookmarkDao: BookmarkDao,
    private val readingSessionDao: ReadingSessionDao
) {

    fun observeBookmarksForBook(bookId: Long): Flow<List<BookmarkEntity>> =
        bookmarkDao.observeBookmarksForBook(bookId)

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
