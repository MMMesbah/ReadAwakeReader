package com.readawake.reader.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PageJumpHistoryTest {

    @Test
    fun recordsJumpsAndSupportsBackAndForwardNavigation() {
        val history = PageJumpHistory()
        assertFalse(history.canGoBack)
        assertFalse(history.canGoForward)

        history.recordJump(fromPage = 0, toPage = 15)
        history.recordJump(fromPage = 15, toPage = 42)

        assertTrue(history.canGoBack)
        assertFalse(history.canGoForward)

        assertEquals(15, history.goBack())
        assertTrue(history.canGoBack)
        assertTrue(history.canGoForward)

        assertEquals(0, history.goBack())
        assertFalse(history.canGoBack)
        assertTrue(history.canGoForward)
        assertNull(history.goBack())

        assertEquals(15, history.goForward())
        // Jump from earlier step discards old forward entry (42)
        history.recordJump(fromPage = 15, toPage = 88)
        assertFalse(history.canGoForward)
        assertEquals(15, history.goBack())
        assertEquals(88, history.goForward())
    }

    @Test
    fun ignoresSameOrNegativePagesAndCapsMaxEntries() {
        val history = PageJumpHistory(maxEntries = 5)
        history.recordJump(fromPage = 4, toPage = 4)
        history.recordJump(fromPage = -1, toPage = 5)
        assertEquals(0, history.size)

        for (i in 0 until 10) {
            history.recordJump(fromPage = i * 5, toPage = (i + 1) * 5)
        }
        assertEquals(5, history.size)
        assertTrue(history.canGoBack)
        assertFalse(history.canGoForward)
    }
}
