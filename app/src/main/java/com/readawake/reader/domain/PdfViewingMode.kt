package com.readawake.reader.domain

enum class PdfFitMode(val label: String, val shortLabel: String) {
    FIT_WIDTH("Fit Width", "Width"),
    FIT_PAGE("Fit Page", "Page")
}

enum class PdfScrollMode(val label: String, val shortLabel: String) {
    CONTINUOUS("Continuous Vertical Scroll", "Scroll"),
    SINGLE_PAGE("Single-Page Pager", "Pager"),
    DUAL_PAGE("Dual-Page Spread", "2-Page")
}

enum class PdfRotation(val degrees: Int, val label: String) {
    DEG_0(0, "0°"),
    DEG_90(90, "90°"),
    DEG_180(180, "180°"),
    DEG_270(270, "270°");

    fun nextClockwise(): PdfRotation = when (this) {
        DEG_0 -> DEG_90
        DEG_90 -> DEG_180
        DEG_180 -> DEG_270
        DEG_270 -> DEG_0
    }

    companion object {
        fun fromDegrees(degrees: Int): PdfRotation {
            val normalized = ((degrees % 360) + 360) % 360
            return entries.firstOrNull { it.degrees == normalized } ?: DEG_0
        }
    }
}

data class PdfViewingState(
    val fitMode: PdfFitMode = PdfFitMode.FIT_WIDTH,
    val scrollMode: PdfScrollMode = PdfScrollMode.CONTINUOUS,
    val rotation: PdfRotation = PdfRotation.DEG_0,
    val zoomScale: Float = 1f,
    val rememberZoom: Boolean = true
) {
    fun rotateClockwise(): PdfViewingState = copy(rotation = rotation.nextClockwise())

    fun toggleFitMode(): PdfViewingState = copy(
        fitMode = if (fitMode == PdfFitMode.FIT_WIDTH) PdfFitMode.FIT_PAGE else PdfFitMode.FIT_WIDTH
    )

    fun toggleScrollMode(): PdfViewingState = copy(
        scrollMode = if (scrollMode == PdfScrollMode.CONTINUOUS) {
            PdfScrollMode.SINGLE_PAGE
        } else {
            PdfScrollMode.CONTINUOUS
        }
    )

    fun withClampedZoom(scale: Float): PdfViewingState = copy(
        zoomScale = PdfViewingMath.clampZoomScale(scale)
    )
}

object PdfViewingMath {
    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 4f
    const val DOUBLE_TAP_ZOOM = 2.2f

    fun clampZoomScale(scale: Float): Float = scale.coerceIn(MIN_ZOOM, MAX_ZOOM)

    fun nextDoubleTapZoom(currentZoom: Float): Float =
        if (currentZoom > 1.2f) MIN_ZOOM else DOUBLE_TAP_ZOOM

    fun computeEffectiveAspectRatio(rawAspectRatio: Float, rotation: PdfRotation): Float {
        val safeRaw = if (rawAspectRatio > 0f && rawAspectRatio.isFinite()) rawAspectRatio else 0.707f
        val oriented = when (rotation) {
            PdfRotation.DEG_0, PdfRotation.DEG_180 -> safeRaw
            PdfRotation.DEG_90, PdfRotation.DEG_270 -> 1f / safeRaw
        }
        return oriented.coerceIn(0.35f, 2.85f)
    }

    fun computeFitPageSize(
        maxWidthPx: Float,
        maxHeightPx: Float,
        pageAspectRatio: Float
    ): Pair<Float, Float> {
        val safeW = maxWidthPx.coerceAtLeast(1f)
        val safeH = maxHeightPx.coerceAtLeast(1f)
        val safeAspect = pageAspectRatio.coerceIn(0.35f, 2.85f)
        val containerAspect = safeW / safeH
        return if (containerAspect > safeAspect) {
            val height = safeH
            val width = (height * safeAspect).coerceAtMost(safeW)
            width to height
        } else {
            val width = safeW
            val height = (width / safeAspect).coerceAtMost(safeH)
            width to height
        }
    }
}

object PdfDualPageHelper {

    fun spreadCount(totalPages: Int): Int {
        val safeTotal = totalPages.coerceAtLeast(1)
        return (safeTotal + 1) / 2
    }

    fun spreadIndexForPage(pageIndex: Int, totalPages: Int): Int {
        val safeTotal = totalPages.coerceAtLeast(1)
        val clamped = pageIndex.coerceIn(0, safeTotal - 1)
        return clamped / 2
    }

    fun firstPageOfSpread(spreadIndex: Int, totalPages: Int): Int {
        val safeTotal = totalPages.coerceAtLeast(1)
        val maxSpread = (spreadCount(safeTotal) - 1).coerceAtLeast(0)
        val clampedSpread = spreadIndex.coerceIn(0, maxSpread)
        return (clampedSpread * 2).coerceIn(0, safeTotal - 1)
    }

    fun pagesInSpread(spreadIndex: Int, totalPages: Int): Pair<Int, Int?> {
        val left = firstPageOfSpread(spreadIndex, totalPages)
        val right = if (left + 1 < totalPages) left + 1 else null
        return left to right
    }
}
