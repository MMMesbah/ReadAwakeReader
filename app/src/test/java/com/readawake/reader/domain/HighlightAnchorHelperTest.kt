package com.readawake.reader.domain

import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.data.local.HighlightEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HighlightAnchorHelperTest {

    @Test
    fun computeBlockRangesAndSliceHighlightsDeterministically() {
        val blocks = listOf("First block.", "Second important line.", "Third block.")
        val ranges = HighlightAnchorHelper.computeBlockRanges(blocks)

        assertEquals(0..11, ranges[0])
        assertEquals(13..34, ranges[1])
        assertEquals(36..47, ranges[2])

        val (absStart, absEnd) = HighlightAnchorHelper.toChapterOffsets(
            blockRange = ranges[1],
            localStart = 7,
            localEnd = 16
        )
        assertEquals(20, absStart)
        assertEquals(29, absEnd)
        assertEquals("important", blocks[1].substring(7, 16))

        val hl = HighlightEntity(
            id = 1L,
            bookId = 1L,
            chapterOrPageIndex = 0,
            startOffset = absStart,
            endOffset = absEnd,
            selectedText = "important",
            colorKey = HighlightColor.YELLOW
        )

        assertEquals(emptyList<BlockHighlightSpan>(), HighlightAnchorHelper.sliceHighlightsForBlock(ranges[0], listOf(hl)))
        val sliced = HighlightAnchorHelper.sliceHighlightsForBlock(ranges[1], listOf(hl))
        assertEquals(1, sliced.size)
        assertEquals(7, sliced[0].localStart)
        assertEquals(16, sliced[0].localEnd)

        assertEquals(hl, HighlightAnchorHelper.findHighlightAtOffset(sliced, 10))
        assertNull(HighlightAnchorHelper.findHighlightAtOffset(sliced, 2))
    }

    @Test
    fun computeWordRangesSplitsNonWhitespaceTokens() {
        val words = HighlightAnchorHelper.computeWordRanges("  Alpha beta\tgamma ")
        assertEquals(3, words.size)
        assertEquals(2..6, words[0])
        assertEquals(8..11, words[1])
        assertEquals(13..17, words[2])
    }
}
