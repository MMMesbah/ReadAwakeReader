package com.readawake.reader.engine.txt

import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TxtDocumentParserTest {

    @Test
    fun parseTextStripsUtf8BomAndPaginatesParagraphs() {
        val longPara = "A".repeat(1500)
        val raw = "\uFEFF$longPara\r\n\r\n$longPara\r\n\r\nFinal paragraph."
        val stream = ByteArrayInputStream(raw.toByteArray(StandardCharsets.UTF_8))

        val book = TxtDocumentParser.parse(stream, title = "Sample TXT")
        assertEquals("Sample TXT", book.title)
        assertEquals(3, book.paragraphs.size)
        assertTrue(book.totalPages >= 2)
        assertEquals("Final paragraph.", book.paragraphs.last().text)
    }
}
