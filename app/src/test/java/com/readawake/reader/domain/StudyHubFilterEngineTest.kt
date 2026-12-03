package com.readawake.reader.domain

import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.data.local.HighlightEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyHubFilterEngineTest {

    private val items: List<StudyHubItem> = listOf(
        StudyHubItem.BookmarkItem(
            bookmark = BookmarkEntity(1L, 10L, 4, "Chapter 5: Memory", "Review cache eviction", 1_000L),
            bookTitle = "Systems Design",
            bookFormat = BookFormat.EPUB
        ),
        StudyHubItem.HighlightItem(
            highlight = HighlightEntity(
                id = 2L,
                bookId = 10L,
                chapterOrPageIndex = 2,
                startOffset = 0,
                endOffset = 20,
                selectedText = "Mutex prevents race conditions",
                colorKey = HighlightColor.GREEN,
                note = "Key concurrency concept",
                createdAt = 3_000L
            ),
            bookTitle = "Systems Design",
            bookFormat = BookFormat.EPUB
        ),
        StudyHubItem.HighlightItem(
            highlight = HighlightEntity(
                id = 3L,
                bookId = 20L,
                chapterOrPageIndex = 1,
                startOffset = 5,
                endOffset = 30,
                selectedText = "Algorithm complexity bound",
                colorKey = HighlightColor.PINK,
                note = "Likely midterm question",
                createdAt = 2_000L
            ),
            bookTitle = "Discrete Math Notes",
            bookFormat = BookFormat.TXT
        )
    )

    @Test
    fun filtersByTypeBookColorSearchAndSortsByDate() {
        val allNewest = StudyHubFilterEngine.filterAndSort(
            items = items,
            query = "",
            typeFilter = StudyHubTypeFilter.ALL,
            selectedBookId = null,
            selectedColor = null,
            sortOrder = StudySortOrder.NEWEST_FIRST
        )
        assertEquals(listOf("hl_2", "hl_3", "bm_1"), allNewest.map { it.key })

        val oldest = StudyHubFilterEngine.filterAndSort(
            items = items,
            query = "",
            typeFilter = StudyHubTypeFilter.ALL,
            selectedBookId = null,
            selectedColor = null,
            sortOrder = StudySortOrder.OLDEST_FIRST
        )
        assertEquals(listOf("bm_1", "hl_3", "hl_2"), oldest.map { it.key })

        val onlyPink = StudyHubFilterEngine.filterAndSort(
            items = items,
            query = "",
            typeFilter = StudyHubTypeFilter.HIGHLIGHTS,
            selectedBookId = null,
            selectedColor = HighlightColor.PINK,
            sortOrder = StudySortOrder.NEWEST_FIRST
        )
        assertEquals(listOf("hl_3"), onlyPink.map { it.key })

        val byBookAndSearch = StudyHubFilterEngine.filterAndSort(
            items = items,
            query = "eviction",
            typeFilter = StudyHubTypeFilter.BOOKMARKS,
            selectedBookId = 10L,
            selectedColor = null,
            sortOrder = StudySortOrder.NEWEST_FIRST
        )
        assertEquals(listOf("bm_1"), byBookAndSearch.map { it.key })
    }
}
