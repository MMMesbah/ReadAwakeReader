package com.readawake.reader.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutSpecTest {

    @Test
    fun `ultra compact phone 320dp uses compact layout with 12dp padding`() {
        val spec = AdaptiveLayoutSpec.fromWidthDp(320f)
        assertEquals(AppWindowSizeClass.COMPACT, spec.windowSizeClass)
        assertTrue(spec.isUltraCompactPhone)
        assertFalse(spec.useNavigationRail)
        assertEquals(12, spec.horizontalPaddingDp)
        assertEquals(2, spec.bookshelfGridColumns)
        assertFalse(spec.useAdaptiveBookshelfGrid)
        assertEquals(2, spec.statsKpiColumns)
        assertEquals(1, spec.flashcardDeckColumns)
        assertFalse(spec.isSplitStudyWorkspaceSupported)
        assertFalse(spec.isDualPagePdfSupported)
        assertEquals(Int.MAX_VALUE, spec.readerMaxLineWidthDp)
    }

    @Test
    fun `standard phone 412dp uses compact layout with 16dp padding`() {
        val spec = AdaptiveLayoutSpec.fromWidthDp(412f)
        assertEquals(AppWindowSizeClass.COMPACT, spec.windowSizeClass)
        assertFalse(spec.isUltraCompactPhone)
        assertFalse(spec.useNavigationRail)
        assertEquals(16, spec.horizontalPaddingDp)
        assertEquals(2, spec.bookshelfGridColumns)
        assertEquals(2, spec.statsKpiColumns)
        assertEquals(1, spec.flashcardDeckColumns)
        assertFalse(spec.isSplitStudyWorkspaceSupported)
        assertFalse(spec.isDualPagePdfSupported)
    }

    @Test
    fun `medium foldable 700dp uses rail, 3 columns, split notes, and 760dp line measure`() {
        val spec = AdaptiveLayoutSpec.fromWidthDp(700f)
        assertEquals(AppWindowSizeClass.MEDIUM, spec.windowSizeClass)
        assertFalse(spec.isUltraCompactPhone)
        assertTrue(spec.useNavigationRail)
        assertEquals(20, spec.horizontalPaddingDp)
        assertEquals(3, spec.bookshelfGridColumns)
        assertFalse(spec.useAdaptiveBookshelfGrid)
        assertEquals(2, spec.statsKpiColumns)
        assertEquals(2, spec.flashcardDeckColumns)
        assertTrue(spec.isSplitStudyWorkspaceSupported)
        assertFalse(spec.isDualPagePdfSupported)
        assertEquals(AdaptiveLayoutSpec.TABLET_LINE_MEASURE_DP, spec.readerMaxLineWidthDp)
    }

    @Test
    fun `expanded tablet 1024dp enables adaptive bookshelf, 4 KPI cols, centered forms, and dual-page pdf`() {
        val spec = AdaptiveLayoutSpec.fromWidthDp(1024f)
        assertEquals(AppWindowSizeClass.EXPANDED, spec.windowSizeClass)
        assertTrue(spec.useNavigationRail)
        assertEquals(24, spec.horizontalPaddingDp)
        assertTrue(spec.useAdaptiveBookshelfGrid)
        assertEquals(5, spec.bookshelfGridColumns)
        assertEquals(4, spec.statsKpiColumns)
        assertEquals(2, spec.flashcardDeckColumns)
        assertTrue(spec.isSplitStudyWorkspaceSupported)
        assertTrue(spec.isDualPagePdfSupported)
        assertEquals(AdaptiveLayoutSpec.EXPANDED_MAX_CONTENT_DP, spec.maxFormContentWidthDp)
        assertEquals(AdaptiveLayoutSpec.TABLET_LINE_MEASURE_DP, spec.readerMaxLineWidthDp)
    }

    @Test
    fun `breakpoint boundaries transition accurately at 600dp and 840dp`() {
        assertEquals(AppWindowSizeClass.COMPACT, AdaptiveLayoutSpec.fromWidthDp(599.9f).windowSizeClass)
        assertEquals(AppWindowSizeClass.MEDIUM, AdaptiveLayoutSpec.fromWidthDp(600f).windowSizeClass)
        assertEquals(AppWindowSizeClass.MEDIUM, AdaptiveLayoutSpec.fromWidthDp(839.9f).windowSizeClass)
        assertEquals(AppWindowSizeClass.EXPANDED, AdaptiveLayoutSpec.fromWidthDp(840f).windowSizeClass)
    }
}
