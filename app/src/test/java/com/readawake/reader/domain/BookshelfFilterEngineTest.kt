package com.readawake.reader.domain

import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.BookFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class BookshelfFilterEngineTest {

    private val sampleBooks = listOf(
        BookEntity(
            id = 1L,
            title = "Clean Architecture",
            author = "Robert Martin",
            uriString = "content://books/1",
            format = BookFormat.PDF,
            totalPages = 350,
            currentPage = 10,
            progressPercent = 3.1f,
            isFavorite = true,
            lastOpenedAt = 1_000L,
            addedAt = 500L
        ),
        BookEntity(
            id = 2L,
            title = "The Pragmatic Programmer",
            author = "Andrew Hunt",
            uriString = "content://books/2",
            format = BookFormat.EPUB,
            totalPages = 14,
            currentPage = 0,
            progressPercent = 0f,
            isFavorite = false,
            lastOpenedAt = null,
            addedAt = 2_000L
        ),
        BookEntity(
            id = 3L,
            title = "Kotlin Coroutines Notes",
            author = "Masud Mesbah",
            uriString = "content://books/3",
            format = BookFormat.TXT,
            totalPages = 12,
            currentPage = 5,
            progressPercent = 50f,
            isFavorite = true,
            lastOpenedAt = 3_000L,
            addedAt = 800L
        )
    )

    @Test
    fun allFilterSortsByLastOpenedOrAddedDescending() {
        val result = BookshelfFilterEngine.filterAndSort(sampleBooks, "", BookshelfFilter.ALL)
        assertEquals(listOf(3L, 2L, 1L), result.map { it.id })
    }

    @Test
    fun recentFilterExcludesUnopenedBooksAndSortsByLastOpenedDesc() {
        val result = BookshelfFilterEngine.filterAndSort(sampleBooks, "", BookshelfFilter.RECENT)
        assertEquals(listOf(3L, 1L), result.map { it.id })
    }

    @Test
    fun favoritesFilterReturnsOnlyFavorites() {
        val result = BookshelfFilterEngine.filterAndSort(sampleBooks, "", BookshelfFilter.FAVORITES)
        assertEquals(listOf(3L, 1L), result.map { it.id })
    }

    @Test
    fun searchMatchesTitleAndAuthorCaseInsensitivelyWithTrimming() {
        val byTitle = BookshelfFilterEngine.filterAndSort(sampleBooks, "  pragmatic ", BookshelfFilter.ALL)
        assertEquals(listOf(2L), byTitle.map { it.id })

        val byAuthor = BookshelfFilterEngine.filterAndSort(sampleBooks, "masud", BookshelfFilter.ALL)
        assertEquals(listOf(3L), byAuthor.map { it.id })
    }

    @Test
    fun searchCombinesWithRecentAndFavoritesFilters() {
        val recentMatch = BookshelfFilterEngine.filterAndSort(sampleBooks, "martin", BookshelfFilter.RECENT)
        assertEquals(listOf(1L), recentMatch.map { it.id })

        val favMismatch = BookshelfFilterEngine.filterAndSort(sampleBooks, "hunt", BookshelfFilter.FAVORITES)
        assertEquals(emptyList<Long>(), favMismatch.map { it.id })
    }
}
