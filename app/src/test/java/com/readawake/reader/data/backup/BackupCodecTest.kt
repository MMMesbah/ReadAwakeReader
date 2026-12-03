package com.readawake.reader.data.backup

import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.data.local.FlashcardEntity
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.data.local.HighlightEntity
import com.readawake.reader.data.local.PdfAnnotationEntity
import com.readawake.reader.data.local.PdfAnnotationTool
import com.readawake.reader.data.local.ReadingSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    private fun samplePayload(): ReadAwakeBackupPayload {
        return ReadAwakeBackupPayload(
            schemaVersion = BackupCodec.CURRENT_SCHEMA_VERSION,
            appVersionName = "1.3.0",
            exportedAtEpochMs = 1_764_750_000_000L,
            books = listOf(
                BookEntity(
                    id = 11L,
                    title = "Neural Networks",
                    author = "Dr. Smith",
                    uriString = "content://docs/nn.pdf",
                    format = BookFormat.PDF,
                    totalPages = 120,
                    currentPage = 44,
                    progressPercent = 37.5f,
                    isFavorite = true,
                    lastOpenedAt = 1_764_740_000_000L,
                    addedAt = 1_764_000_000_000L,
                    scrollIndex = 44,
                    scrollOffset = 180,
                    lastZoomScale = 1.75f
                ),
                BookEntity(
                    id = 12L,
                    title = "Poetics",
                    author = "Aristotle",
                    uriString = "content://docs/poetics.epub",
                    format = BookFormat.EPUB,
                    totalPages = 10,
                    currentPage = 0,
                    progressPercent = 0f,
                    isFavorite = false,
                    lastOpenedAt = null,
                    addedAt = 1_764_100_000_000L,
                    scrollIndex = 0,
                    scrollOffset = 0,
                    lastZoomScale = 1f
                )
            ),
            bookmarks = listOf(
                BookmarkEntity(
                    id = 21L,
                    bookId = 11L,
                    pageIndex = 44,
                    chapterTitle = "Page 45",
                    note = "Backprop chain rule",
                    createdAt = 1_764_745_000_000L
                )
            ),
            highlights = listOf(
                HighlightEntity(
                    id = 31L,
                    bookId = 12L,
                    chapterOrPageIndex = 2,
                    startOffset = 15,
                    endOffset = 52,
                    selectedText = "Tragedy is an imitation of action",
                    colorKey = HighlightColor.BLUE,
                    note = "Core definition",
                    createdAt = 1_764_746_000_000L
                )
            ),
            pdfAnnotations = listOf(
                PdfAnnotationEntity(
                    id = 41L,
                    bookId = 11L,
                    pageIndex = 44,
                    toolType = PdfAnnotationTool.ARROW,
                    colorArgb = 0xFFE53935L,
                    strokeWidthNormalized = 0.008f,
                    pointsJson = "[[0.1000,0.2000],[0.7000,0.5000]]",
                    createdAt = 1_764_747_000_000L
                )
            ),
            flashcards = listOf(
                FlashcardEntity(
                    id = 51L,
                    bookId = 11L,
                    deckName = "Neural Networks",
                    front = "What triggers vanishing gradients?",
                    back = "Small derivatives multiplied across deep layers",
                    repetitions = 2,
                    intervalDays = 6,
                    easeFactor = 2.6f,
                    nextReviewEpochDay = 20_500L,
                    createdAt = 1_764_748_000_000L
                ),
                FlashcardEntity(
                    id = 52L,
                    bookId = null,
                    deckName = "General Study",
                    front = "Standalone card",
                    back = "Book id stays null",
                    repetitions = 0,
                    intervalDays = 0,
                    easeFactor = 2.5f,
                    nextReviewEpochDay = 20_400L,
                    createdAt = 1_764_748_500_000L
                )
            ),
            readingSessions = listOf(
                ReadingSessionEntity(
                    id = 61L,
                    bookId = 11L,
                    dateEpochDay = 20_425L,
                    durationSeconds = 960L,
                    pagesRead = 12,
                    timestamp = 1_764_749_000_000L
                )
            ),
            goals = BackupGoals(
                dailyGoalMinutes = 45,
                weeklyGoalDays = 6
            )
        )
    }

    @Test
    fun `encode and decode round-trips complete backup payload accurately`() {
        val original = samplePayload()
        val json = BackupCodec.encode(original)
        val result = BackupCodec.decode(json)

        assertTrue(result is BackupDecodeResult.Success)
        val decoded = (result as BackupDecodeResult.Success).payload

        assertEquals(BackupCodec.CURRENT_SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals("1.3.0", decoded.appVersionName)
        assertEquals(45, decoded.goals.dailyGoalMinutes)
        assertEquals(6, decoded.goals.weeklyGoalDays)

        assertEquals(2, decoded.books.size)
        assertEquals(1.75f, decoded.books[0].lastZoomScale, 0.001f)
        assertEquals(BookFormat.PDF, decoded.books[0].format)
        assertNull(decoded.books[1].lastOpenedAt)

        assertEquals(1, decoded.bookmarks.size)
        assertEquals("Backprop chain rule", decoded.bookmarks[0].note)

        assertEquals(1, decoded.highlights.size)
        assertEquals(HighlightColor.BLUE, decoded.highlights[0].colorKey)

        assertEquals(1, decoded.pdfAnnotations.size)
        assertEquals(PdfAnnotationTool.ARROW, decoded.pdfAnnotations[0].toolType)

        assertEquals(2, decoded.flashcards.size)
        assertEquals(11L, decoded.flashcards[0].bookId)
        assertEquals(2.6f, decoded.flashcards[0].easeFactor, 0.001f)
        assertNull(decoded.flashcards[1].bookId)

        assertEquals(1, decoded.readingSessions.size)
        assertEquals(960L, decoded.readingSessions[0].durationSeconds)
    }

    @Test
    fun `decode rejects empty, malformed, missing-schema, and future-version files`() {
        assertTrue(BackupCodec.decode("   ") is BackupDecodeResult.Error)
        assertTrue(BackupCodec.decode("{corrupt json!!") is BackupDecodeResult.Error)
        assertTrue(BackupCodec.decode("""{"books":[]}""") is BackupDecodeResult.Error)

        val futureVersion = BackupCodec.decode("""{"schemaVersion":99,"books":[]}""")
        assertTrue(futureVersion is BackupDecodeResult.Error)
        assertTrue((futureVersion as BackupDecodeResult.Error).message.contains("newer"))

        val nonObjectSections = BackupCodec.decode("""{"schemaVersion":1,"books":"bad"}""")
        assertTrue(nonObjectSections is BackupDecodeResult.Error)
    }

    @Test
    fun `decode rejects corrupt entries with invalid enums or missing required fields`() {
        val badFormat = """
            {
              "schemaVersion": 1,
              "books": [
                {
                  "id": 1,
                  "title": "Sample",
                  "uriString": "content://x",
                  "format": "DOCX"
                }
              ]
            }
        """.trimIndent()
        assertTrue(BackupCodec.decode(badFormat) is BackupDecodeResult.Error)

        val missingBookUri = """
            {
              "schemaVersion": 1,
              "books": [
                {
                  "id": 1,
                  "title": "No URI",
                  "format": "PDF"
                }
              ]
            }
        """.trimIndent()
        assertTrue(BackupCodec.decode(missingBookUri) is BackupDecodeResult.Error)
    }
}
