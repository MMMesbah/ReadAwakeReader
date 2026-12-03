package com.readawake.reader.domain

import com.readawake.reader.data.local.BookFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BookCoverStyleTest {

    @Test
    fun `coverStyleFor returns deterministic distinct light and dark styles`() {
        val lightA = BookCoverStyleMapper.coverStyleFor("Operating Systems", BookFormat.PDF, isDarkTheme = false)
        val lightB = BookCoverStyleMapper.coverStyleFor("Operating Systems", BookFormat.PDF, isDarkTheme = false)
        val darkA = BookCoverStyleMapper.coverStyleFor("Operating Systems", BookFormat.PDF, isDarkTheme = true)

        assertEquals(lightA, lightB)
        assertNotEquals(lightA.startArgb, darkA.startArgb)
    }

    @Test
    fun `monogramForTitle handles multi-word, single-word, and blank titles`() {
        assertEquals("DL", BookCoverStyleMapper.monogramForTitle("Deep Learning"))
        assertEquals("NE", BookCoverStyleMapper.monogramForTitle("Neuroscience"))
        assertEquals("RB", BookCoverStyleMapper.monogramForTitle("   "))
    }
}
