package com.readawake.reader.engine.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TtsTextChunkerTest {

    @Test
    fun splitsLongParagraphsWithinMaxLengthAtSentenceBoundaries() {
        val sentence = "Reading deeply builds lasting focus and clarity. "
        val longParagraph = sentence.repeat(12)
        val chunks = TtsTextChunker.chunkParagraphs(listOf(longParagraph), maxChunkChars = 200)

        assertTrue(chunks.size >= 3)
        assertTrue(chunks.all { it.length <= 200 })
        assertEquals(longParagraph.trim(), chunks.joinToString(" "))
    }
}
