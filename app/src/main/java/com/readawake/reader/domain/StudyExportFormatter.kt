package com.readawake.reader.domain

import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.FlashcardEntity
import java.time.LocalDate

object StudyExportFormatter {

    fun formatStudySheetMarkdown(
        title: String,
        items: List<StudyHubItem>,
        exportedAtLabel: String
    ): String = buildString {
        appendLine("# $title")
        appendLine()
        appendLine("_Exported from ReadAwake Reader · ${exportedAtLabel}_")
        appendLine()

        if (items.isEmpty()) {
            appendLine("No study items to export.")
            return@buildString
        }

        val grouped = items.groupBy { it.bookTitle }
        for ((bookTitle, bookItems) in grouped) {
            appendLine("## $bookTitle")
            appendLine()
            for (item in bookItems) {
                val unit = if (item.bookFormat == BookFormat.EPUB) "Chapter" else "Page"
                val loc = "$unit ${item.pageOrChapterIndex + 1}"
                when (item) {
                    is StudyHubItem.BookmarkItem -> {
                        val heading = item.bookmark.chapterTitle.takeIf {
                            it.isNotBlank() && !it.equals(loc, ignoreCase = true)
                        }
                        appendLine("- **Bookmark ($loc${if (heading != null) " · $heading" else ""})**")
                    }
                    is StudyHubItem.HighlightItem -> {
                        appendLine("- **Highlight [${item.highlight.colorKey.meaning}] ($loc)**")
                        appendLine("  > ${item.highlight.selectedText}")
                    }
                }
                if (item.note.isNotBlank()) {
                    appendLine("  - **Note:** ${item.note}")
                }
                appendLine()
            }
        }
    }.trimEnd() + "\n"

    fun formatStudySheetPlainText(
        title: String,
        items: List<StudyHubItem>,
        exportedAtLabel: String
    ): String = buildString {
        appendLine(title.uppercase())
        appendLine("Exported from ReadAwake Reader · $exportedAtLabel")
        appendLine("=".repeat(56))
        appendLine()

        if (items.isEmpty()) {
            appendLine("No study items to export.")
            return@buildString
        }

        val grouped = items.groupBy { it.bookTitle }
        for ((bookTitle, bookItems) in grouped) {
            appendLine(bookTitle)
            appendLine("-".repeat(bookTitle.length.coerceIn(8, 56)))
            for (item in bookItems) {
                val unit = if (item.bookFormat == BookFormat.EPUB) "Chapter" else "Page"
                val loc = "$unit ${item.pageOrChapterIndex + 1}"
                when (item) {
                    is StudyHubItem.BookmarkItem -> {
                        val heading = item.bookmark.chapterTitle.takeIf {
                            it.isNotBlank() && !it.equals(loc, ignoreCase = true)
                        }
                        appendLine("[Bookmark] $loc${if (heading != null) " - $heading" else ""}")
                    }
                    is StudyHubItem.HighlightItem -> {
                        appendLine("[Highlight: ${item.highlight.colorKey.meaning}] $loc")
                        appendLine("  \"${item.highlight.selectedText}\"")
                    }
                }
                if (item.note.isNotBlank()) {
                    appendLine("  Note: ${item.note}")
                }
                appendLine()
            }
        }
    }.trimEnd() + "\n"

    fun formatFlashcardsCsv(cards: List<FlashcardEntity>): String = buildString {
        appendLine("Front,Back,Deck,NextReview")
        for (card in cards) {
            val nextReviewDate = runCatching {
                LocalDate.ofEpochDay(card.nextReviewEpochDay).toString()
            }.getOrDefault("")
            append(escapeCsv(card.front))
            append(',')
            append(escapeCsv(card.back))
            append(',')
            append(escapeCsv(card.deckName))
            append(',')
            appendLine(escapeCsv(nextReviewDate))
        }
    }

    internal fun escapeCsv(field: String): String {
        val needsQuotes = field.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (!needsQuotes) {
            field
        } else {
            "\"${field.replace("\"", "\"\"")}\""
        }
    }
}
