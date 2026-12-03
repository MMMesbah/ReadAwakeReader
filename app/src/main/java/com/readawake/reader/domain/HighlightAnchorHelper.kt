package com.readawake.reader.domain

import com.readawake.reader.data.local.HighlightEntity

data class BlockHighlightSpan(
    val highlight: HighlightEntity,
    val localStart: Int,
    val localEnd: Int
)

object HighlightAnchorHelper {

    /**
     * Computes deterministic character coordinate ranges [start, endInclusive] in a chapter/page
     * for each block's plain text, separated by 1 virtual newline character.
     */
    fun computeBlockRanges(blockTexts: List<String>): List<IntRange> {
        val ranges = ArrayList<IntRange>(blockTexts.size)
        var cursor = 0
        for (text in blockTexts) {
            val endInclusive = cursor + text.length - 1
            ranges.add(if (text.isEmpty()) IntRange.EMPTY else cursor..endInclusive)
            cursor += text.length + 1
        }
        return ranges
    }

    /**
     * Intersects chapter/page-level [highlights] with a block's coordinate [blockRange],
     * producing block-local [0, length) highlight spans.
     */
    fun sliceHighlightsForBlock(
        blockRange: IntRange,
        highlights: List<HighlightEntity>
    ): List<BlockHighlightSpan> {
        if (blockRange.isEmpty() || highlights.isEmpty()) return emptyList()
        val blockStart = blockRange.first
        val blockEndExclusive = blockRange.last + 1

        val spans = mutableListOf<BlockHighlightSpan>()
        for (highlight in highlights) {
            val overlapStart = maxOf(highlight.startOffset, blockStart)
            val overlapEnd = minOf(highlight.endOffset, blockEndExclusive)
            if (overlapStart < overlapEnd) {
                spans.add(
                    BlockHighlightSpan(
                        highlight = highlight,
                        localStart = overlapStart - blockStart,
                        localEnd = overlapEnd - blockStart
                    )
                )
            }
        }
        return spans
    }

    fun toChapterOffsets(
        blockRange: IntRange,
        localStart: Int,
        localEnd: Int
    ): Pair<Int, Int> {
        val base = if (blockRange.isEmpty()) 0 else blockRange.first
        val safeStart = localStart.coerceAtLeast(0)
        val safeEnd = localEnd.coerceAtLeast(safeStart + 1)
        return (base + safeStart) to (base + safeEnd)
    }

    fun findHighlightAtOffset(
        spans: List<BlockHighlightSpan>,
        localCharOffset: Int
    ): HighlightEntity? {
        return spans
            .filter { localCharOffset in it.localStart until it.localEnd }
            .minByOrNull { it.localEnd - it.localStart }
            ?.highlight
    }

    /**
     * Extracts [start, endInclusive] character ranges for each non-whitespace word token in [text].
     */
    fun computeWordRanges(text: String): List<IntRange> {
        val words = mutableListOf<IntRange>()
        var i = 0
        while (i < text.length) {
            while (i < text.length && text[i].isWhitespace()) i++
            if (i >= text.length) break
            val start = i
            while (i < text.length && !text[i].isWhitespace()) i++
            words.add(start until i)
        }
        return words
    }
}
