package com.readawake.reader.domain

import kotlin.math.roundToInt

object ReadingProgressCalculator {

    /**
     * Computes percentage (0f..100f) for 0-based page index [currentPage] out of [totalPages].
     * When [hasOpened] is false and [currentPage] <= 0, returns 0f so newly imported books start at 0%.
     */
    fun calculatePageProgress(
        currentPage: Int,
        totalPages: Int,
        hasOpened: Boolean = true
    ): Float {
        if (totalPages <= 0) return 0f
        if (!hasOpened && currentPage <= 0) return 0f

        val clampedPage = currentPage.coerceIn(0, totalPages - 1)
        return (((clampedPage + 1).toFloat() / totalPages.toFloat()) * 100f).coerceIn(0f, 100f)
    }

    /**
     * Computes fine-grained percentage (0f..100f) for chaptered books (EPUB),
     * combining 0-based [currentChapter] and within-chapter scroll fraction [withinChapterFraction] (0f..1f).
     */
    fun calculateChapterProgress(
        currentChapter: Int,
        totalChapters: Int,
        withinChapterFraction: Float = 0f,
        hasOpened: Boolean = true
    ): Float {
        if (totalChapters <= 0) return 0f
        val clampedFraction = withinChapterFraction.coerceIn(0f, 1f)
        if (!hasOpened && currentChapter <= 0 && clampedFraction <= 0f) return 0f

        val clampedChapter = currentChapter.coerceIn(0, totalChapters - 1)
        val raw = ((clampedChapter.toFloat() + clampedFraction) / totalChapters.toFloat()) * 100f
        return raw.coerceIn(0f, 100f)
    }

    fun clampPageIndex(pageIndex: Int, totalPages: Int): Int {
        if (totalPages <= 0) return 0
        return pageIndex.coerceIn(0, totalPages - 1)
    }

    fun formatPercent(progressPercent: Float): String {
        val rounded = progressPercent.roundToInt().coerceIn(0, 100)
        return "$rounded%"
    }
}
