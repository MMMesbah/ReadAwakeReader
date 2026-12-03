package com.readawake.reader.engine.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfTextExtractorTest {

    @Test
    fun `cleanExtractedText normalizes line endings, whitespace, and soft hyphenation`() {
        val raw = "  Intro\u00A0du-\r\nction  \r\n\r\n\r\nNext   paragraph   line.\u200B  \n"
        val cleaned = PdfTextCleaner.cleanExtractedText(raw)

        assertEquals("Intro duction\n\nNext paragraph line.", cleaned)
    }

    @Test
    fun `cleanExtractedText handles blank or scanned empty text gracefully`() {
        assertEquals("", PdfTextCleaner.cleanExtractedText("   \r\n\t \n "))
        assertTrue(PdfTextCleaner.splitSelectableBlocks("").isEmpty())
    }

    @Test
    fun `splitSelectableBlocks produces blocks whose ranges match substrings exactly`() {
        val raw = """
            First paragraph covers core principles of neural computation.

            Second paragraph explains gradient descent step by step.
        """.trimIndent()

        val cleaned = PdfTextCleaner.cleanExtractedText(raw)
        val blocks = PdfTextCleaner.splitSelectableBlocks(cleaned)

        assertEquals(2, blocks.size)
        for (block in blocks) {
            assertEquals(
                block.text,
                cleaned.substring(block.range.first, block.range.last + 1)
            )
        }
    }

    @Test
    fun `splitSelectableBlocks subdivides long single-newline blocks while preserving offsets`() {
        val line1 = "A".repeat(120) + " end one"
        val line2 = "B".repeat(120) + " end two"
        val line3 = "C".repeat(120) + " end three"
        val raw = "$line1\n$line2\n$line3"

        val cleaned = PdfTextCleaner.cleanExtractedText(raw)
        val blocks = PdfTextCleaner.splitSelectableBlocks(cleaned)

        assertEquals(3, blocks.size)
        assertEquals(line1, blocks[0].text)
        assertEquals(line2, blocks[1].text)
        assertEquals(line3, blocks[2].text)
        for (block in blocks) {
            assertEquals(
                block.text,
                cleaned.substring(block.range.first, block.range.last + 1)
            )
        }
    }
}
