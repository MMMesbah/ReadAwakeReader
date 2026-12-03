package com.readawake.reader.domain

import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.data.local.HighlightEntity

enum class StudyHubTypeFilter(val label: String) {
    ALL("All"),
    HIGHLIGHTS("Highlights"),
    BOOKMARKS("Bookmarks")
}

enum class StudySortOrder(val label: String) {
    NEWEST_FIRST("Newest First"),
    OLDEST_FIRST("Oldest First")
}

sealed class StudyHubItem {
    abstract val key: String
    abstract val bookId: Long
    abstract val bookTitle: String
    abstract val bookFormat: BookFormat
    abstract val pageOrChapterIndex: Int
    abstract val note: String
    abstract val createdAt: Long

    data class BookmarkItem(
        val bookmark: BookmarkEntity,
        override val bookTitle: String,
        override val bookFormat: BookFormat
    ) : StudyHubItem() {
        override val key: String = "bm_${bookmark.id}"
        override val bookId: Long = bookmark.bookId
        override val pageOrChapterIndex: Int = bookmark.pageIndex
        override val note: String = bookmark.note
        override val createdAt: Long = bookmark.createdAt
    }

    data class HighlightItem(
        val highlight: HighlightEntity,
        override val bookTitle: String,
        override val bookFormat: BookFormat
    ) : StudyHubItem() {
        override val key: String = "hl_${highlight.id}"
        override val bookId: Long = highlight.bookId
        override val pageOrChapterIndex: Int = highlight.chapterOrPageIndex
        override val note: String = highlight.note
        override val createdAt: Long = highlight.createdAt
    }
}

object StudyHubFilterEngine {

    fun filterAndSort(
        items: List<StudyHubItem>,
        query: String,
        typeFilter: StudyHubTypeFilter,
        selectedBookId: Long?,
        selectedColor: HighlightColor?,
        sortOrder: StudySortOrder
    ): List<StudyHubItem> {
        val byType = when (typeFilter) {
            StudyHubTypeFilter.ALL -> items
            StudyHubTypeFilter.HIGHLIGHTS -> items.filterIsInstance<StudyHubItem.HighlightItem>()
            StudyHubTypeFilter.BOOKMARKS -> items.filterIsInstance<StudyHubItem.BookmarkItem>()
        }

        val byBook = if (selectedBookId == null) {
            byType
        } else {
            byType.filter { it.bookId == selectedBookId }
        }

        val byColor = if (selectedColor == null) {
            byBook
        } else {
            byBook.filter { item ->
                item is StudyHubItem.HighlightItem && item.highlight.colorKey == selectedColor
            }
        }

        val trimmed = query.trim()
        val byQuery = if (trimmed.isEmpty()) {
            byColor
        } else {
            byColor.filter { item ->
                val matchesCommon = item.bookTitle.contains(trimmed, ignoreCase = true) ||
                    item.note.contains(trimmed, ignoreCase = true)
                val matchesSpecific = when (item) {
                    is StudyHubItem.BookmarkItem ->
                        item.bookmark.chapterTitle.contains(trimmed, ignoreCase = true)
                    is StudyHubItem.HighlightItem ->
                        item.highlight.selectedText.contains(trimmed, ignoreCase = true)
                }
                matchesCommon || matchesSpecific
            }
        }

        return when (sortOrder) {
            StudySortOrder.NEWEST_FIRST -> byQuery.sortedWith(
                compareByDescending<StudyHubItem> { it.createdAt }.thenBy { it.key }
            )
            StudySortOrder.OLDEST_FIRST -> byQuery.sortedWith(
                compareBy<StudyHubItem> { it.createdAt }.thenBy { it.key }
            )
        }
    }
}
