package com.readawake.reader.domain

import com.readawake.reader.data.local.PdfAnnotationTool
import java.util.Locale
import kotlin.math.hypot

data class NormalizedPoint(
    val x: Float,
    val y: Float
)

object PdfAnnotationCodec {

    private val pairRegex = Regex("\\[\\s*([-+]?[0-9]*\\.?[0-9]+)\\s*,\\s*([-+]?[0-9]*\\.?[0-9]+)\\s*\\]")

    fun encodePoints(points: List<NormalizedPoint>): String {
        if (points.isEmpty()) return "[]"
        val sb = StringBuilder(points.size * 18)
        sb.append('[')
        points.forEachIndexed { index, pt ->
            if (index > 0) sb.append(',')
            val cx = pt.x.coerceIn(0f, 1f)
            val cy = pt.y.coerceIn(0f, 1f)
            sb.append('[')
            sb.append(String.format(Locale.US, "%.4f", cx))
            sb.append(',')
            sb.append(String.format(Locale.US, "%.4f", cy))
            sb.append(']')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodePoints(json: String): List<NormalizedPoint> {
        if (json.isBlank()) return emptyList()
        return pairRegex.findAll(json).mapNotNull { match ->
            val x = match.groupValues.getOrNull(1)?.toFloatOrNull() ?: return@mapNotNull null
            val y = match.groupValues.getOrNull(2)?.toFloatOrNull() ?: return@mapNotNull null
            NormalizedPoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
        }.toList()
    }

    fun rotatePoint(point: NormalizedPoint, rotation: PdfRotation): NormalizedPoint = when (rotation) {
        PdfRotation.DEG_0 -> NormalizedPoint(point.x.coerceIn(0f, 1f), point.y.coerceIn(0f, 1f))
        PdfRotation.DEG_90 -> NormalizedPoint((1f - point.y).coerceIn(0f, 1f), point.x.coerceIn(0f, 1f))
        PdfRotation.DEG_180 -> NormalizedPoint((1f - point.x).coerceIn(0f, 1f), (1f - point.y).coerceIn(0f, 1f))
        PdfRotation.DEG_270 -> NormalizedPoint(point.y.coerceIn(0f, 1f), (1f - point.x).coerceIn(0f, 1f))
    }

    fun unrotatePoint(point: NormalizedPoint, rotation: PdfRotation): NormalizedPoint = when (rotation) {
        PdfRotation.DEG_0 -> NormalizedPoint(point.x.coerceIn(0f, 1f), point.y.coerceIn(0f, 1f))
        PdfRotation.DEG_90 -> NormalizedPoint(point.y.coerceIn(0f, 1f), (1f - point.x).coerceIn(0f, 1f))
        PdfRotation.DEG_180 -> NormalizedPoint((1f - point.x).coerceIn(0f, 1f), (1f - point.y).coerceIn(0f, 1f))
        PdfRotation.DEG_270 -> NormalizedPoint((1f - point.y).coerceIn(0f, 1f), point.x.coerceIn(0f, 1f))
    }

    fun isPointNearStroke(
        tap: NormalizedPoint,
        points: List<NormalizedPoint>,
        toolType: PdfAnnotationTool,
        thresholdNormalized: Float = 0.035f
    ): Boolean {
        if (points.isEmpty()) return false
        if (points.size == 1) {
            return hypot(tap.x - points[0].x, tap.y - points[0].y) <= thresholdNormalized
        }

        return when (toolType) {
            PdfAnnotationTool.PEN, PdfAnnotationTool.HIGHLIGHTER -> {
                for (i in 0 until points.lastIndex) {
                    if (distancePointToSegment(tap, points[i], points[i + 1]) <= thresholdNormalized) {
                        return true
                    }
                }
                false
            }
            PdfAnnotationTool.ARROW -> {
                distancePointToSegment(tap, points.first(), points.last()) <= thresholdNormalized
            }
            PdfAnnotationTool.RECT -> {
                val p1 = points.first()
                val p2 = points.last()
                val left = minOf(p1.x, p2.x)
                val right = maxOf(p1.x, p2.x)
                val top = minOf(p1.y, p2.y)
                val bottom = maxOf(p1.y, p2.y)

                val corners = listOf(
                    NormalizedPoint(left, top),
                    NormalizedPoint(right, top),
                    NormalizedPoint(right, bottom),
                    NormalizedPoint(left, bottom)
                )
                for (i in 0 until 4) {
                    val a = corners[i]
                    val b = corners[(i + 1) % 4]
                    if (distancePointToSegment(tap, a, b) <= thresholdNormalized) {
                        return true
                    }
                }
                false
            }
        }
    }

    private fun distancePointToSegment(
        p: NormalizedPoint,
        a: NormalizedPoint,
        b: NormalizedPoint
    ): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq <= 1e-8f) {
            return hypot(p.x - a.x, p.y - a.y)
        }
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = a.x + t * dx
        val projY = a.y + t * dy
        return hypot(p.x - projX, p.y - projY)
    }
}
