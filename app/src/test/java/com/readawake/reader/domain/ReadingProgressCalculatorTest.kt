package com.readawake.reader.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingProgressCalculatorTest {

    @Test
    fun pageProgressReturnsZeroWhenTotalPagesInvalidOrBookUnopened() {
        assertEquals(0f, ReadingProgressCalculator.calculatePageProgress(0, 0, true), 0.001f)
        assertEquals(0f, ReadingProgressCalculator.calculatePageProgress(0, -5, true), 0.001f)
        assertEquals(0f, ReadingProgressCalculator.calculatePageProgress(0, 20, hasOpened = false), 0.001f)
    }

    @Test
    fun pageProgressCalculatesStartMiddleAndEndAccurately() {
        assertEquals(100f, ReadingProgressCalculator.calculatePageProgress(0, 1, hasOpened = true), 0.001f)
        assertEquals(10f, ReadingProgressCalculator.calculatePageProgress(0, 10, hasOpened = true), 0.001f)
        assertEquals(50f, ReadingProgressCalculator.calculatePageProgress(4, 10, hasOpened = true), 0.001f)
        assertEquals(100f, ReadingProgressCalculator.calculatePageProgress(9, 10, hasOpened = true), 0.001f)
    }

    @Test
    fun pageProgressClampsOutOfRangePages() {
        assertEquals(10f, ReadingProgressCalculator.calculatePageProgress(-3, 10, hasOpened = true), 0.001f)
        assertEquals(100f, ReadingProgressCalculator.calculatePageProgress(42, 10, hasOpened = true), 0.001f)
    }

    @Test
    fun chapterProgressCombinesChapterIndexAndWithinChapterFraction() {
        assertEquals(0f, ReadingProgressCalculator.calculateChapterProgress(0, 4, 0f, hasOpened = false), 0.001f)
        assertEquals(12.5f, ReadingProgressCalculator.calculateChapterProgress(0, 4, 0.5f, hasOpened = true), 0.001f)
        assertEquals(62.5f, ReadingProgressCalculator.calculateChapterProgress(2, 4, 0.5f, hasOpened = true), 0.001f)
        assertEquals(100f, ReadingProgressCalculator.calculateChapterProgress(3, 4, 1.0f, hasOpened = true), 0.001f)
    }

    @Test
    fun formatPercentRoundsAndClamps() {
        assertEquals("0%", ReadingProgressCalculator.formatPercent(-4f))
        assertEquals("43%", ReadingProgressCalculator.formatPercent(42.6f))
        assertEquals("100%", ReadingProgressCalculator.formatPercent(104.2f))
    }
}
