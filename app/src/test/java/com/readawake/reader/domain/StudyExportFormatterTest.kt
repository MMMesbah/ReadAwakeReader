package com.readawake.reader.domain

import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.data.local.FlashcardEntity
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.data.local.HighlightEntity
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyExportFormatterTest {

    private fun sampleItems(): List<StudyHubItem> = listOf(
        StudyHubItem.HighlightItem(
            highlight = HighlightEntity(
                id = 1L,
                bookId = 10L,
                chapterOrPageIndex = 2,
                startOffset = 0,
                endOffset = 32,
                selectedText = "Spaced repetition improves retention",
                colorKey = HighlightColor.YELLOW,
                note = "Review before exam",
                createdAt = 1_700_000_000_000L
            ),
            bookTitle = "Make It Stick",
            bookFormat = BookFormat.EPUB
        ),
        StudyHubItem.BookmarkItem(
            bookmark = BookmarkEntity(
                id = 2L,
                bookId = 20L,
                pageIndex = 14,
                chapterTitle = "Memory Models",
                note = "Diagram on page 15",
                createdAt = 1_700_000_500_000L
            ),
            bookTitle = "Operating Systems",
            bookFormat = BookFormat.PDF
        )
    )

    @Test
    fun `formatStudySheetMarkdown renders book headings quotes and notes`() {
        val md = StudyExportFormatter.formatStudySheetMarkdown(
            title = "Study Notes",
            items = sampleItems(),
            exportedAtLabel = "Dec 3, 2026"
        )

        assertTrue(md.contains("# Study Notes"))
        assertTrue(md.contains("## Make It Stick"))
        assertTrue(md.contains("Highlight [Important] (Chapter 3)"))
        assertTrue(md.contains("> Spaced repetition improves retention"))
        assertTrue(md.contains("  - **Note:** Review before exam"))
        assertTrue(md.contains("## Operating Systems"))
        assertTrue(md.contains("Bookmark (Page 15 · Memory Models)"))
    }

    @Test
    fun `formatStudySheetPlainText renders readable structured study sheet`() {
        val txt = StudyExportFormatter.formatStudySheetPlainText(
            title = "Study Notes",
            items = sampleItems(),
            exportedAtLabel = "Dec 3, 2026"
        )

        assertTrue(txt.contains("STUDY NOTES"))
        assertTrue(txt.contains("[Highlight: Important] Chapter 3"))
        assertTrue(txt.contains("\"Spaced repetition improves retention\""))
        assertTrue(txt.contains("Note: Review before exam"))
        assertTrue(txt.contains("[Bookmark] Page 15 - Memory Models"))
    }

    @Test
    fun `formatFlashcardsCsv outputs expected header and escapes special CSV characters`() {
        val epochDay = LocalDate.of(2026, 12, 10).toEpochDay()
        val cards = listOf(
            FlashcardEntity(
                id = 1L,
                bookId = 5L,
                deckName = "Neurology, Vol. 1",
                front = "What is \"synapse\"?\nExplain briefly",
                back = "Junction between two neurons",
                repetitions = 1,
                intervalDays = 1,
                easeFactor = 2.5f,
                nextReviewEpochDay = epochDay,
                createdAt = 1_700_000_000_000L
            )
        )

        val csv = StudyExportFormatter.formatFlashcardsCsv(cards)
        val lines = csv.trim().split("\n")

        assertTrue(lines.first().trimEnd('\r') == "Front,Back,Deck,NextReview")
        assertTrue(csv.contains("\"What is \"\"synapse\"\"?\nExplain briefly\""))
        assertTrue(csv.contains("Junction between two neurons"))
        assertTrue(csv.contains("\"Neurology, Vol. 1\""))
        assertTrue(csv.contains("2026-12-10"))
        assertEquals("\"plain\"\"quote\"", StudyExportFormatter.escapeCsv("plain\"quote"))
    }
}
