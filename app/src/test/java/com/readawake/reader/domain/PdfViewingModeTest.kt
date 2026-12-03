package com.readawake.reader.domain

import com.readawake.reader.engine.pdf.PdfDocumentController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfViewingModeTest {

    @Test
    fun `clockwise rotation cycles 0 to 90 to 180 to 270 and back to 0`() {
        var state = PdfViewingState()
        assertEquals(PdfRotation.DEG_0, state.rotation)

        state = state.rotateClockwise()
        assertEquals(PdfRotation.DEG_90, state.rotation)

        state = state.rotateClockwise()
        assertEquals(PdfRotation.DEG_180, state.rotation)

        state = state.rotateClockwise()
        assertEquals(PdfRotation.DEG_270, state.rotation)

        state = state.rotateClockwise()
        assertEquals(PdfRotation.DEG_0, state.rotation)
    }

    @Test
    fun `fit and scroll mode toggles flip cleanly`() {
        val initial = PdfViewingState()
        assertEquals(PdfFitMode.FIT_WIDTH, initial.fitMode)
        assertEquals(PdfScrollMode.CONTINUOUS, initial.scrollMode)

        val toggled = initial.toggleFitMode().toggleScrollMode()
        assertEquals(PdfFitMode.FIT_PAGE, toggled.fitMode)
        assertEquals(PdfScrollMode.SINGLE_PAGE, toggled.scrollMode)
    }

    @Test
    fun `zoom clamping and double tap behavior stay bounded within 1x to 4x`() {
        assertEquals(1f, PdfViewingMath.clampZoomScale(0.2f), 0.001f)
        assertEquals(4f, PdfViewingMath.clampZoomScale(8.5f), 0.001f)
        assertEquals(2.5f, PdfViewingMath.clampZoomScale(2.5f), 0.001f)

        assertEquals(2.2f, PdfViewingMath.nextDoubleTapZoom(1f), 0.001f)
        assertEquals(1f, PdfViewingMath.nextDoubleTapZoom(2.2f), 0.001f)
    }

    @Test
    fun `effective aspect ratio swaps dimensions on 90 and 270 degree rotations`() {
        val portraitAspect = 0.75f
        assertEquals(0.75f, PdfViewingMath.computeEffectiveAspectRatio(portraitAspect, PdfRotation.DEG_0), 0.001f)
        assertEquals(1.333f, PdfViewingMath.computeEffectiveAspectRatio(portraitAspect, PdfRotation.DEG_90), 0.01f)
        assertEquals(0.75f, PdfViewingMath.computeEffectiveAspectRatio(portraitAspect, PdfRotation.DEG_180), 0.001f)
        assertEquals(1.333f, PdfViewingMath.computeEffectiveAspectRatio(portraitAspect, PdfRotation.DEG_270), 0.01f)
    }

    @Test
    fun `computeFitPageSize fits container bounds without overflow`() {
        // Tall portrait page inside wide landscape box -> limited by height
        val (fitW1, fitH1) = PdfViewingMath.computeFitPageSize(
            maxWidthPx = 1600f,
            maxHeightPx = 900f,
            pageAspectRatio = 0.75f
        )
        assertEquals(900f, fitH1, 0.1f)
        assertEquals(675f, fitW1, 0.1f)

        // Wide landscape page inside portrait phone box -> limited by width
        val (fitW2, fitH2) = PdfViewingMath.computeFitPageSize(
            maxWidthPx = 1000f,
            maxHeightPx = 1800f,
            pageAspectRatio = 1.5f
        )
        assertEquals(1000f, fitW2, 0.1f)
        assertEquals(666.67f, fitH2, 0.5f)
    }

    @Test
    fun `dual page helper calculates spreads for odd and even page counts`() {
        assertEquals(1, PdfDualPageHelper.spreadCount(1))
        assertEquals(3, PdfDualPageHelper.spreadCount(5))
        assertEquals(3, PdfDualPageHelper.spreadCount(6))

        assertEquals(0, PdfDualPageHelper.spreadIndexForPage(0, 5))
        assertEquals(0, PdfDualPageHelper.spreadIndexForPage(1, 5))
        assertEquals(1, PdfDualPageHelper.spreadIndexForPage(2, 5))
        assertEquals(2, PdfDualPageHelper.spreadIndexForPage(4, 5))
        assertEquals(2, PdfDualPageHelper.spreadIndexForPage(99, 5))

        assertEquals(0 to 1, PdfDualPageHelper.pagesInSpread(0, 5))
        assertEquals(2 to 3, PdfDualPageHelper.pagesInSpread(1, 5))
        val lastOdd = PdfDualPageHelper.pagesInSpread(2, 5)
        assertEquals(4, lastOdd.first)
        assertNull(lastOdd.second)
    }

    @Test
    fun `optimal render width scales with density dpi and respects single vs dual caps`() {
        val compactLowDpi = PdfDocumentController.computeOptimalRenderWidthPx(
            containerWidthPx = 480,
            densityDpi = 160,
            isDualPage = false
        )
        val highDpiPhone = PdfDocumentController.computeOptimalRenderWidthPx(
            containerWidthPx = 1080,
            densityDpi = 420,
            isDualPage = false
        )
        val tablet4kSingle = PdfDocumentController.computeOptimalRenderWidthPx(
            containerWidthPx = 3000,
            densityDpi = 440,
            isDualPage = false
        )
        val tabletDual = PdfDocumentController.computeOptimalRenderWidthPx(
            containerWidthPx = 2560,
            densityDpi = 320,
            isDualPage = true
        )

        assertTrue(compactLowDpi >= PdfDocumentController.MIN_RENDER_WIDTH_PX)
        assertTrue(highDpiPhone > compactLowDpi)
        assertEquals(PdfDocumentController.MAX_RENDER_WIDTH_PX, tablet4kSingle)
        assertTrue(tabletDual <= PdfDocumentController.MAX_DUAL_RENDER_WIDTH_PX)
        assertTrue(tabletDual >= PdfDocumentController.MIN_RENDER_WIDTH_PX)
    }
}
