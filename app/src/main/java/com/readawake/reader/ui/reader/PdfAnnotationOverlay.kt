package com.readawake.reader.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.readawake.reader.data.local.PdfAnnotationEntity
import com.readawake.reader.data.local.PdfAnnotationTool
import com.readawake.reader.domain.NormalizedPoint
import com.readawake.reader.domain.PdfAnnotationCodec
import com.readawake.reader.domain.PdfRotation
import com.readawake.reader.ui.theme.ReadingPalette
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class PdfDrawToolOption(
    val label: String,
    val annotationTool: PdfAnnotationTool?
) {
    PEN("Pen", PdfAnnotationTool.PEN),
    HIGHLIGHTER("Highlight", PdfAnnotationTool.HIGHLIGHTER),
    ARROW("Arrow", PdfAnnotationTool.ARROW),
    RECT("Box", PdfAnnotationTool.RECT),
    ERASER("Eraser", null)
}

val PdfAnnotationSwatches: List<Long> = listOf(
    0xFFE53935L, // Crimson
    0xFF1E88E5L, // Royal Blue
    0xFF2E7D32L, // Emerald
    0xFFFBC02DL, // Amber
    0xFF212121L  // Charcoal
)

@Composable
fun PdfAnnotationCanvasOverlay(
    annotations: List<PdfAnnotationEntity>,
    isAnnotating: Boolean,
    selectedTool: PdfDrawToolOption,
    selectedColorArgb: Long,
    strokeWidthNormalized: Float,
    onCommitStroke: (PdfAnnotationTool, List<NormalizedPoint>) -> Unit,
    onEraseAnnotation: (PdfAnnotationEntity) -> Unit,
    modifier: Modifier = Modifier,
    rotation: PdfRotation = PdfRotation.DEG_0
) {
    val decodedAnnotations = remember(annotations, rotation) {
        annotations.map { entity ->
            val rotated = PdfAnnotationCodec.decodePoints(entity.pointsJson)
                .map { pt -> PdfAnnotationCodec.rotatePoint(pt, rotation) }
            entity to rotated
        }
    }

    var inProgressPoints by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }

    val latestAnnotations by rememberUpdatedState(decodedAnnotations)
    val latestTool by rememberUpdatedState(selectedTool)
    val latestRotation by rememberUpdatedState(rotation)
    val latestOnCommit by rememberUpdatedState(onCommitStroke)
    val latestOnErase by rememberUpdatedState(onEraseAnnotation)

    val gestureModifier = if (isAnnotating) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val w = size.width.coerceAtLeast(1).toFloat()
                val h = size.height.coerceAtLeast(1).toFloat()

                fun toNorm(pos: Offset) = NormalizedPoint(
                    x = (pos.x / w).coerceIn(0f, 1f),
                    y = (pos.y / h).coerceIn(0f, 1f)
                )

                val tool = latestTool
                if (tool == PdfDrawToolOption.ERASER) {
                    val erasedIds = mutableSetOf<Long>()

                    fun eraseAt(norm: NormalizedPoint) {
                        latestAnnotations
                            .lastOrNull { (entity, pts) ->
                                entity.id !in erasedIds &&
                                    PdfAnnotationCodec.isPointNearStroke(norm, pts, entity.toolType)
                            }
                            ?.let { (entity, _) ->
                                erasedIds.add(entity.id)
                                latestOnErase(entity)
                            }
                    }

                    eraseAt(toNorm(down.position))
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.size > 1) break
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        eraseAt(toNorm(change.position))
                    }
                } else {
                    val startNorm = toNorm(down.position)
                    var points = listOf(startNorm)
                    inProgressPoints = points
                    var abortedForMultiTouch = false

                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.size > 1) {
                            abortedForMultiTouch = true
                            break
                        }
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        val nextNorm = toNorm(change.position)
                        points = when (tool) {
                            PdfDrawToolOption.ARROW, PdfDrawToolOption.RECT -> listOf(startNorm, nextNorm)
                            else -> points + nextNorm
                        }
                        inProgressPoints = points
                    }

                    inProgressPoints = emptyList()
                    val commitTool = tool.annotationTool
                    if (!abortedForMultiTouch && commitTool != null && points.isNotEmpty()) {
                        val rawFinalPoints = if (points.size == 1 && commitTool == PdfAnnotationTool.PEN) {
                            listOf(points[0], points[0])
                        } else {
                            points
                        }
                        val finalPoints = rawFinalPoints.map { pt ->
                            PdfAnnotationCodec.unrotatePoint(pt, latestRotation)
                        }
                        if (commitTool == PdfAnnotationTool.ARROW || commitTool == PdfAnnotationTool.RECT) {
                            if (finalPoints.size >= 2) {
                                latestOnCommit(commitTool, finalPoints)
                            }
                        } else {
                            latestOnCommit(commitTool, finalPoints)
                        }
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(gestureModifier)
    ) {
        decodedAnnotations.forEach { (entity, pts) ->
            drawAnnotationStroke(
                toolType = entity.toolType,
                color = Color(entity.colorArgb.toInt()),
                strokeWidthNormalized = entity.strokeWidthNormalized,
                points = pts
            )
        }

        val activeTool = selectedTool.annotationTool
        if (activeTool != null && inProgressPoints.isNotEmpty()) {
            drawAnnotationStroke(
                toolType = activeTool,
                color = Color(selectedColorArgb.toInt()),
                strokeWidthNormalized = strokeWidthNormalized,
                points = inProgressPoints
            )
        }
    }
}

private fun DrawScope.drawAnnotationStroke(
    toolType: PdfAnnotationTool,
    color: Color,
    strokeWidthNormalized: Float,
    points: List<NormalizedPoint>
) {
    if (points.isEmpty()) return
    val baseWidth = (strokeWidthNormalized * size.width).coerceAtLeast(2f)

    when (toolType) {
        PdfAnnotationTool.PEN -> {
            drawFreehandPath(
                points = points,
                color = color,
                strokeWidth = baseWidth
            )
        }
        PdfAnnotationTool.HIGHLIGHTER -> {
            drawFreehandPath(
                points = points,
                color = color.copy(alpha = 0.36f),
                strokeWidth = (baseWidth * 3.2f).coerceAtLeast(10f)
            )
        }
        PdfAnnotationTool.ARROW -> {
            if (points.size < 2) return
            val start = Offset(points.first().x * size.width, points.first().y * size.height)
            val end = Offset(points.last().x * size.width, points.last().y * size.height)
            drawLine(
                color = color,
                start = start,
                end = end,
                strokeWidth = baseWidth,
                cap = StrokeCap.Round
            )
            val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
            val headLen = (size.minDimension * 0.032f).coerceIn(14f, 42f)
            val wingAngle = Math.toRadians(28.0)
            val leftWing = Offset(
                x = end.x - (headLen * cos(angle - wingAngle)).toFloat(),
                y = end.y - (headLen * sin(angle - wingAngle)).toFloat()
            )
            val rightWing = Offset(
                x = end.x - (headLen * cos(angle + wingAngle)).toFloat(),
                y = end.y - (headLen * sin(angle + wingAngle)).toFloat()
            )
            drawLine(color, end, leftWing, strokeWidth = baseWidth, cap = StrokeCap.Round)
            drawLine(color, end, rightWing, strokeWidth = baseWidth, cap = StrokeCap.Round)
        }
        PdfAnnotationTool.RECT -> {
            if (points.size < 2) return
            val p1 = points.first()
            val p2 = points.last()
            val left = minOf(p1.x, p2.x) * size.width
            val top = minOf(p1.y, p2.y) * size.height
            val rectW = abs(p2.x - p1.x) * size.width
            val rectH = abs(p2.y - p1.y) * size.height
            drawRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(rectW, rectH),
                style = Stroke(width = baseWidth, join = StrokeJoin.Round)
            )
        }
    }
}

private fun DrawScope.drawFreehandPath(
    points: List<NormalizedPoint>,
    color: Color,
    strokeWidth: Float
) {
    if (points.size == 1) {
        drawCircle(
            color = color,
            radius = strokeWidth / 2f,
            center = Offset(points[0].x * size.width, points[0].y * size.height)
        )
        return
    }
    val path = Path().apply {
        val x0 = points[0].x * size.width
        val y0 = points[0].y * size.height
        moveTo(x0, y0)
        if (points.size == 2) {
            lineTo(points[1].x * size.width, points[1].y * size.height)
        } else {
            for (i in 1 until points.size - 1) {
                val px = points[i].x * size.width
                val py = points[i].y * size.height
                val nx = points[i + 1].x * size.width
                val ny = points[i + 1].y * size.height
                quadraticTo(px, py, (px + nx) / 2f, (py + ny) / 2f)
            }
            val last = points.last()
            lineTo(last.x * size.width, last.y * size.height)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

@Composable
fun PdfAnnotationToolbar(
    selectedTool: PdfDrawToolOption,
    selectedColorArgb: Long,
    strokeWidthNormalized: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    palette: ReadingPalette,
    onSelectTool: (PdfDrawToolOption) -> Unit,
    onSelectColor: (Long) -> Unit,
    onStrokeWidthChange: (Float) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = palette.surface.copy(alpha = 0.97f),
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 8.dp,
        modifier = modifier
            .widthIn(max = 620.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ToolIconButton(
                        icon = Icons.Outlined.Edit,
                        contentDescription = "Pen",
                        selected = selectedTool == PdfDrawToolOption.PEN,
                        palette = palette,
                        onClick = { onSelectTool(PdfDrawToolOption.PEN) }
                    )
                    ToolIconButton(
                        icon = Icons.Outlined.Brush,
                        contentDescription = "Highlighter",
                        selected = selectedTool == PdfDrawToolOption.HIGHLIGHTER,
                        palette = palette,
                        onClick = { onSelectTool(PdfDrawToolOption.HIGHLIGHTER) }
                    )
                    ToolIconButton(
                        icon = Icons.Outlined.ArrowOutward,
                        contentDescription = "Arrow",
                        selected = selectedTool == PdfDrawToolOption.ARROW,
                        palette = palette,
                        onClick = { onSelectTool(PdfDrawToolOption.ARROW) }
                    )
                    ToolIconButton(
                        icon = Icons.Outlined.CropSquare,
                        contentDescription = "Rectangle",
                        selected = selectedTool == PdfDrawToolOption.RECT,
                        palette = palette,
                        onClick = { onSelectTool(PdfDrawToolOption.RECT) }
                    )
                    ToolIconButton(
                        icon = Icons.Outlined.AutoFixHigh,
                        contentDescription = "Eraser",
                        selected = selectedTool == PdfDrawToolOption.ERASER,
                        palette = palette,
                        onClick = { onSelectTool(PdfDrawToolOption.ERASER) }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo stroke",
                            tint = if (canUndo) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo stroke",
                            tint = if (canRedo) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    TextButton(onClick = onDone) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Done",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (selectedTool == PdfDrawToolOption.ERASER) {
                Text(
                    text = "Tap or drag over any mark to erase it",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PdfAnnotationSwatches.forEach { argb ->
                            val isSelected = selectedColorArgb == argb
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb.toInt()))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) palette.accent else palette.divider,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectColor(argb) }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.widthIn(min = 140.dp, max = 260.dp)
                    ) {
                        Text(
                            text = "Size",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1
                        )
                        Slider(
                            value = strokeWidthNormalized.coerceIn(0.003f, 0.020f),
                            onValueChange = onStrokeWidthChange,
                            valueRange = 0.003f..0.020f,
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                                .padding(start = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolIconButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    palette: ReadingPalette,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) palette.accent.copy(alpha = 0.2f) else Color.Transparent,
        contentColor = if (selected) palette.accent else palette.textPrimary,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.size(36.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}