package com.readawake.reader.data.repository

import com.readawake.reader.data.local.BookmarkDao
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.data.local.ReadingSessionDao
import com.readawake.reader.data.local.ReadingSessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyRepositoryTest {

    private class FakeBookmarkDao : BookmarkDao {
        private var nextId = 1L
        private val items = MutableStateFlow<List<BookmarkEntity>>(emptyList())

        override fun observeBookmarksForBook(bookId: Long): Flow<List<BookmarkEntity>> =
            items.map { list -> list.filter { it.bookId == bookId } }

        override suspend fun getBookmarkAtPage(bookId: Long, pageIndex: Int): BookmarkEntity? =
            items.value.firstOrNull { it.bookId == bookId && it.pageIndex == pageIndex }

        override suspend fun insert(bookmark: BookmarkEntity): Long {
            val id = nextId++
            items.value = items.value + bookmark.copy(id = id)
            return id
        }

        override suspend fun updateNote(id: Long, note: String) {
            items.value = items.value.map { if (it.id == id) it.copy(note = note) else it }
        }

        override suspend fun deleteById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }

        override suspend fun deleteAtPage(bookId: Long, pageIndex: Int) {
            items.value = items.value.filterNot { it.bookId == bookId && it.pageIndex == pageIndex }
        }
    }

    private class FakeSessionDao : ReadingSessionDao {
        private var nextId = 1L
        private val items = MutableStateFlow<List<ReadingSessionEntity>>(emptyList())

        override fun observeAllSessions(): Flow<List<ReadingSessionEntity>> = items

        override fun observeRecentSessions(limit: Int): Flow<List<ReadingSessionEntity>> =
            items.map { it.take(limit) }

        override suspend fun insert(session: ReadingSessionEntity): Long {
            val id = nextId++
            items.value = items.value + session.copy(id = id)
            return id
        }
    }

    @Test
    fun bookmarkToggleUpsertNoteEditAndDeleteWorkCorrectly() = runTest {
        val bookmarkDao = FakeBookmarkDao()
        val sessionDao = FakeSessionDao()
        val repo = StudyRepository(bookmarkDao, sessionDao)

        // Toggle ON adds bookmark
        assertTrue(repo.toggleBookmark(bookId = 7L, pageIndex = 3, chapterTitle = "Chapter 4"))
        var list = repo.observeBookmarksForBook(7L).first()
        assertEquals(1, list.size)
        assertEquals("", list[0].note)

        // Upsert updates existing page note without duplicating
        repo.upsertBookmarkWithNote(bookId = 7L, pageIndex = 3, chapterTitle = "Chapter 4", note = "  Key idea  ")
        list = repo.observeBookmarksForBook(7L).first()
        assertEquals(1, list.size)
        assertEquals("Key idea", list[0].note)

        // Update note directly
        repo.updateBookmarkNote(list[0].id, "Revised study note")
        list = repo.observeBookmarksForBook(7L).first()
        assertEquals("Revised study note", list[0].note)

        // Toggle OFF deletes bookmark
        assertFalse(repo.toggleBookmark(bookId = 7L, pageIndex = 3, chapterTitle = "Chapter 4"))
        assertEquals(0, repo.observeBookmarksForBook(7L).first().size)
    }

    @Test
    fun recordReadingSessionSkipsZeroDurationAndStoresPositiveSessions() = runTest {
        val repo = StudyRepository(FakeBookmarkDao(), FakeSessionDao())

        repo.recordReadingSession(bookId = 1L, durationSeconds = 0L, pagesRead = 0, epochDay = 20500L)
        assertEquals(0, repo.observeAllSessions().first().size)

        repo.recordReadingSession(bookId = 1L, durationSeconds = 180L, pagesRead = 4, epochDay = 20500L)
        val sessions = repo.observeAllSessions().first()
        assertEquals(1, sessions.size)
        assertEquals(180L, sessions[0].durationSeconds)
        assertEquals(4, sessions[0].pagesRead)
    }
}
