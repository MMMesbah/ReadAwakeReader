package com.readawake.reader.domain

import com.readawake.reader.data.local.PdfAnnotationTool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfAnnotationCodecTest {

    @Test
    fun `encodePoints clamps out of bounds values and round-trips through decodePoints`() {
        val raw = listOf(
            NormalizedPoint(-0.2f, 0.25f),
            NormalizedPoint(0.5f, 1.4f),
            NormalizedPoint(0.8123f, 0.4321f)
        )

        val encoded = PdfAnnotationCodec.encodePoints(raw)
        val decoded = PdfAnnotationCodec.decodePoints(encoded)

        assertEquals(3, decoded.size)
        assertEquals(0f, decoded[0].x, 0.001f)
        assertEquals(0.25f, decoded[0].y, 0.001f)
        assertEquals(0.5f, decoded[1].x, 0.001f)
        assertEquals(1f, decoded[1].y, 0.001f)
        assertEquals(0.8123f, decoded[2].x, 0.001f)
        assertEquals(0.4321f, decoded[2].y, 0.001f)
    }

    @Test
    fun `empty encoding and decoding behave safely`() {
        assertEquals("[]", PdfAnnotationCodec.encodePoints(emptyList()))
        assertTrue(PdfAnnotationCodec.decodePoints("[]").isEmpty())
        assertTrue(PdfAnnotationCodec.decodePoints("  ").isEmpty())
    }

    @Test
    fun `isPointNearStroke matches pen segment and misses far point`() {
        val points = listOf(
            NormalizedPoint(0.1f, 0.2f),
            NormalizedPoint(0.5f, 0.2f),
            NormalizedPoint(0.5f, 0.6f)
        )

        assertTrue(
            PdfAnnotationCodec.isPointNearStroke(
                tap = NormalizedPoint(0.3f, 0.21f),
                points = points,
                toolType = PdfAnnotationTool.PEN
            )
        )
        assertFalse(
            PdfAnnotationCodec.isPointNearStroke(
                tap = NormalizedPoint(0.1f, 0.9f),
                points = points,
                toolType = PdfAnnotationTool.PEN
            )
        )
    }

    @Test
    fun `isPointNearStroke hits arrow shaft and rect borders cleanly`() {
        val endpoints = listOf(
            NormalizedPoint(0.2f, 0.2f),
            NormalizedPoint(0.6f, 0.6f)
        )

        assertTrue(
            PdfAnnotationCodec.isPointNearStroke(
                tap = NormalizedPoint(0.4f, 0.41f),
                points = endpoints,
                toolType = PdfAnnotationTool.ARROW
            )
        )

        // Rect edges hit; hollow center does not hit edge eraser
        assertTrue(
            PdfAnnotationCodec.isPointNearStroke(
                tap = NormalizedPoint(0.4f, 0.2f),
                points = endpoints,
                toolType = PdfAnnotationTool.RECT
            )
        )
        assertFalse(
            PdfAnnotationCodec.isPointNearStroke(
                tap = NormalizedPoint(0.4f, 0.4f),
                points = endpoints,
                toolType = PdfAnnotationTool.RECT
            )
        )
    }

    @Test
    fun `isPointNearStroke handles single point strokes`() {
        val dot = listOf(NormalizedPoint(0.5f, 0.5f))
        assertTrue(
            PdfAnnotationCodec.isPointNearStroke(
                tap = NormalizedPoint(0.51f, 0.51f),
                points = dot,
                toolType = PdfAnnotationTool.HIGHLIGHTER
            )
        )
        assertFalse(
            PdfAnnotationCodec.isPointNearStroke(
                tap = NormalizedPoint(0.8f, 0.5f),
                points = dot,
                toolType = PdfAnnotationTool.HIGHLIGHTER
            )
        )
    }

    @Test
    fun `rotatePoint and unrotatePoint round-trip accurately across all four orientations`() {
        val sample = NormalizedPoint(0.22f, 0.78f)
        PdfRotation.entries.forEach { rotation ->
            val rotated = PdfAnnotationCodec.rotatePoint(sample, rotation)
            val restored = PdfAnnotationCodec.unrotatePoint(rotated, rotation)
            assertEquals(sample.x, restored.x, 0.0001f)
            assertEquals(sample.y, restored.y, 0.0001f)
        }
    }
}
