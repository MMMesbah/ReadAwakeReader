package com.readawake.reader.domain

import com.readawake.reader.data.local.BookEntity

enum class BookshelfFilter(val label: String) {
    ALL("All"),
    RECENT("Recent"),
    FAVORITES("Favorites")
}

object BookshelfFilterEngine {
    fun filterAndSort(
        books: List<BookEntity>,
        query: String,
        filter: BookshelfFilter
    ): List<BookEntity> {
        val byFilter = when (filter) {
            BookshelfFilter.ALL -> books
            BookshelfFilter.RECENT -> books.filter { it.lastOpenedAt != null }
            BookshelfFilter.FAVORITES -> books.filter { it.isFavorite }
        }

        val trimmedQuery = query.trim()
        val bySearch = if (trimmedQuery.isEmpty()) {
            byFilter
        } else {
            byFilter.filter { book ->
                book.title.contains(trimmedQuery, ignoreCase = true) ||
                    book.author.contains(trimmedQuery, ignoreCase = true)
            }
        }

        return when (filter) {
            BookshelfFilter.RECENT -> bySearch.sortedWith(
                compareByDescending<BookEntity> { it.lastOpenedAt ?: 0L }
                    .thenByDescending { it.addedAt }
                    .thenByDescending { it.id }
            )
            BookshelfFilter.ALL, BookshelfFilter.FAVORITES -> bySearch.sortedWith(
                compareByDescending<BookEntity> { it.lastOpenedAt ?: it.addedAt }
                    .thenByDescending { it.addedAt }
                    .thenByDescending { it.id }
            )
        }
    }
}
