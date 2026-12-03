package com.readawake.reader.data.repository

import com.readawake.reader.data.local.BookmarkDao
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.data.local.FlashcardDao
import com.readawake.reader.data.local.FlashcardEntity
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.data.local.HighlightDao
import com.readawake.reader.data.local.HighlightEntity
import com.readawake.reader.data.local.PdfAnnotationDao
import com.readawake.reader.data.local.PdfAnnotationEntity
import com.readawake.reader.data.local.PdfAnnotationTool
import com.readawake.reader.data.local.ReadingSessionDao
import com.readawake.reader.data.local.ReadingSessionEntity
import com.readawake.reader.domain.RecallRating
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

        override fun observeAllBookmarks(): Flow<List<BookmarkEntity>> = items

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

    private class FakeHighlightDao : HighlightDao {
        private var nextId = 1L
        private val items = MutableStateFlow<List<HighlightEntity>>(emptyList())

        override fun observeAllHighlights(): Flow<List<HighlightEntity>> = items

        override fun observeHighlightsForBook(bookId: Long): Flow<List<HighlightEntity>> =
            items.map { list -> list.filter { it.bookId == bookId } }

        override fun observeHighlightsForChapter(bookId: Long, chapterOrPageIndex: Int): Flow<List<HighlightEntity>> =
            items.map { list -> list.filter { it.bookId == bookId && it.chapterOrPageIndex == chapterOrPageIndex } }

        override suspend fun insert(highlight: HighlightEntity): Long {
            val id = nextId++
            items.value = items.value + highlight.copy(id = id)
            return id
        }

        override suspend fun update(highlight: HighlightEntity) {
            items.value = items.value.map { if (it.id == highlight.id) highlight else it }
        }

        override suspend fun updateHighlightDetails(id: Long, colorKey: HighlightColor, note: String) {
            items.value = items.value.map {
                if (it.id == id) it.copy(colorKey = colorKey, note = note) else it
            }
        }

        override suspend fun updateNote(id: Long, note: String) {
            items.value = items.value.map { if (it.id == id) it.copy(note = note) else it }
        }

        override suspend fun deleteById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }
    }

    private class FakePdfAnnotationDao : PdfAnnotationDao {
        private var nextId = 1L
        private val items = MutableStateFlow<List<PdfAnnotationEntity>>(emptyList())

        override suspend fun getAllAnnotations(): List<PdfAnnotationEntity> = items.value

        override fun observeAnnotationsForBook(bookId: Long): Flow<List<PdfAnnotationEntity>> =
            items.map { list -> list.filter { it.bookId == bookId } }

        override fun observeAnnotationsForPage(bookId: Long, pageIndex: Int): Flow<List<PdfAnnotationEntity>> =
            items.map { list -> list.filter { it.bookId == bookId && it.pageIndex == pageIndex } }

        override suspend fun insert(annotation: PdfAnnotationEntity): Long {
            val id = nextId++
            items.value = items.value + annotation.copy(id = id)
            return id
        }

        override suspend fun deleteById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }

        override suspend fun deleteAllForPage(bookId: Long, pageIndex: Int) {
            items.value = items.value.filterNot { it.bookId == bookId && it.pageIndex == pageIndex }
        }
    }

    private class FakeFlashcardDao : FlashcardDao {
        private var nextId = 1L
        private val items = MutableStateFlow<List<FlashcardEntity>>(emptyList())

        override fun observeAllFlashcards(): Flow<List<FlashcardEntity>> = items

        override fun observeFlashcardsForDeck(deckName: String): Flow<List<FlashcardEntity>> =
            items.map { list -> list.filter { it.deckName == deckName } }

        override fun observeDueFlashcards(todayEpochDay: Long): Flow<List<FlashcardEntity>> =
            items.map { list -> list.filter { it.nextReviewEpochDay <= todayEpochDay } }

        override suspend fun getById(id: Long): FlashcardEntity? =
            items.value.firstOrNull { it.id == id }

        override suspend fun insert(flashcard: FlashcardEntity): Long {
            val id = nextId++
            items.value = items.value + flashcard.copy(id = id)
            return id
        }

        override suspend fun update(flashcard: FlashcardEntity) {
            items.value = items.value.map { if (it.id == flashcard.id) flashcard else it }
        }

        override suspend fun deleteById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }
    }

    private fun createRepo() = StudyRepository(
        FakeBookmarkDao(),
        FakeSessionDao(),
        FakeHighlightDao(),
        FakePdfAnnotationDao(),
        FakeFlashcardDao()
    )

    @Test
    fun bookmarkToggleUpsertNoteEditAndDeleteWorkCorrectly() = runTest {
        val repo = createRepo()

        assertTrue(repo.toggleBookmark(bookId = 7L, pageIndex = 3, chapterTitle = "Chapter 4"))
        var list = repo.observeBookmarksForBook(7L).first()
        assertEquals(1, list.size)
        assertEquals("", list[0].note)

        repo.upsertBookmarkWithNote(bookId = 7L, pageIndex = 3, chapterTitle = "Chapter 4", note = "  Key idea  ")
        list = repo.observeBookmarksForBook(7L).first()
        assertEquals(1, list.size)
        assertEquals("Key idea", list[0].note)

        repo.updateBookmarkNote(list[0].id, "Revised study note")
        list = repo.observeBookmarksForBook(7L).first()
        assertEquals("Revised study note", list[0].note)

        assertFalse(repo.toggleBookmark(bookId = 7L, pageIndex = 3, chapterTitle = "Chapter 4"))
        assertEquals(0, repo.observeBookmarksForBook(7L).first().size)
    }

    @Test
    fun highlightAddUpdateAndDeleteWorkCorrectly() = runTest {
        val repo = createRepo()

        val id = repo.addHighlight(
            bookId = 5L,
            chapterOrPageIndex = 2,
            startOffset = 10,
            endOffset = 32,
            selectedText = "  Core definition here  ",
            colorKey = HighlightColor.BLUE,
            note = "  Remember for quiz  "
        )
        var list = repo.observeHighlightsForChapter(5L, 2).first()
        assertEquals(1, list.size)
        assertEquals("Core definition here", list[0].selectedText)
        assertEquals("Remember for quiz", list[0].note)
        assertEquals(HighlightColor.BLUE, list[0].colorKey)

        repo.updateHighlightDetails(id, HighlightColor.PINK, "Exam critical")
        list = repo.observeAllHighlights().first()
        assertEquals(HighlightColor.PINK, list[0].colorKey)
        assertEquals("Exam critical", list[0].note)

        repo.deleteHighlight(id)
        assertEquals(0, repo.observeAllHighlights().first().size)
    }

    @Test
    fun recordReadingSessionSkipsZeroDurationAndStoresPositiveSessions() = runTest {
        val repo = createRepo()

        repo.recordReadingSession(bookId = 1L, durationSeconds = 0L, pagesRead = 0, epochDay = 20500L)
        assertEquals(0, repo.observeAllSessions().first().size)

        repo.recordReadingSession(bookId = 1L, durationSeconds = 180L, pagesRead = 4, epochDay = 20500L)
        val sessions = repo.observeAllSessions().first()
        assertEquals(1, sessions.size)
        assertEquals(180L, sessions[0].durationSeconds)
        assertEquals(4, sessions[0].pagesRead)
    }

    @Test
    fun pdfAnnotationAddDeleteAndRestoreWorkCorrectly() = runTest {
        val repo = createRepo()

        val saved = repo.addPdfAnnotation(
            bookId = 3L,
            pageIndex = 2,
            toolType = PdfAnnotationTool.ARROW,
            colorArgb = 0xFFE53935L,
            strokeWidthNormalized = 0.008f,
            pointsJson = "[[0.1000,0.2000],[0.5000,0.6000]]"
        )
        assertEquals(1, repo.observeAnnotationsForBook(3L).first().size)

        repo.deletePdfAnnotation(saved.id)
        assertEquals(0, repo.observeAnnotationsForBook(3L).first().size)

        val restored = repo.restorePdfAnnotation(saved)
        assertTrue(restored.id != saved.id)
        assertEquals(1, repo.observeAnnotationsForBook(3L).first().size)
    }

    @Test
    fun flashcardCreateUpdateSm2ReviewAndDeleteWorkCorrectly() = runTest {
        val repo = createRepo()
        val today = 20_000L

        val cardId = repo.createFlashcard(
            deckName = "  Anatomy  ",
            front = "  Cranial nerve X?  ",
            back = "  Vagus nerve  ",
            bookId = null,
            todayEpochDay = today
        )

        var cards = repo.observeAllFlashcards().first()
        assertEquals(1, cards.size)
        assertEquals("Anatomy", cards[0].deckName)
        assertEquals("Cranial nerve X?", cards[0].front)
        assertEquals("Vagus nerve", cards[0].back)

        val reviewed = repo.reviewFlashcard(cards[0], RecallRating.MEDIUM, todayEpochDay = today)
        assertEquals(1, reviewed.repetitions)
        assertEquals(1, reviewed.intervalDays)
        assertEquals(today + 1L, reviewed.nextReviewEpochDay)

        repo.updateFlashcardContent(reviewed, "Biology", "CN X?", "Vagus")
        cards = repo.observeAllFlashcards().first()
        assertEquals("Biology", cards[0].deckName)
        assertEquals("CN X?", cards[0].front)

        repo.deleteFlashcard(cardId)
        assertEquals(0, repo.observeAllFlashcards().first().size)
    }
}
