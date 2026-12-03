package com.readawake.reader.ui.reader

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.readawake.reader.data.local.PdfAnnotationEntity
import com.readawake.reader.data.local.PdfAnnotationTool
import com.readawake.reader.domain.NormalizedPoint
import com.readawake.reader.engine.pdf.PdfDocumentController
import com.readawake.reader.ui.theme.ReadingPalette
import com.readawake.reader.ui.theme.pdfColorFilterFor
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun PdfReaderContent(
    controller: PdfDocumentController,
    pageCount: Int,
    listState: LazyListState,
    palette: ReadingPalette,
    annotations: List<PdfAnnotationEntity>,
    isAnnotating: Boolean,
    selectedTool: PdfDrawToolOption,
    selectedColorArgb: Long,
    strokeWidthNormalized: Float,
    onCommitStroke: (pageIndex: Int, tool: PdfAnnotationTool, points: List<NormalizedPoint>) -> Unit,
    onEraseAnnotation: (PdfAnnotationEntity) -> Unit,
    onToggleControls: () -> Unit,
    onPositionChanged: (pageIndex: Int, scrollIndex: Int, scrollOffset: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var viewportWidthPx by remember { mutableIntStateOf(1080) }
    var viewportHeightPx by remember { mutableIntStateOf(1920) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffsetX by remember { mutableFloatStateOf(0f) }

    val targetRenderWidth = remember(viewportWidthPx) {
        (viewportWidthPx * 1.5f).roundToInt().coerceIn(720, 2048)
    }

    val annotationsByPage = remember(annotations) {
        annotations.groupBy { it.pageIndex }
    }

    LaunchedEffect(listState, pageCount, targetRenderWidth) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }
            .distinctUntilChanged()
            .collect { (firstIndex, offset) ->
                val safePage = firstIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                onPositionChanged(safePage, safePage, offset)
                controller.prefetchNeighbors(safePage, targetRenderWidth)
            }
    }

    val colorFilter = remember(palette.theme) { pdfColorFilterFor(palette.theme) }
    val viewportHeightDp = with(density) { viewportHeightPx.toDp() }
    val zoomPaddingDp = remember(viewportHeightDp, zoomScale) {
        if (zoomScale > 1.02f) {
            ((viewportHeightDp * (zoomScale - 1f)) / (2f * zoomScale)).coerceAtLeast(12.dp)
        } else {
            12.dp
        }
    }

    fun clampPanX(candidate: Float, zoom: Float): Float {
        val maxPan = ((zoom - 1f) * viewportWidthPx) / 2f
        return candidate.coerceIn(-maxPan, maxPan)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .onSizeChanged { size ->
                viewportWidthPx = size.width.coerceAtLeast(1)
                viewportHeightPx = size.height.coerceAtLeast(1)
                panOffsetX = clampPanX(panOffsetX, zoomScale)
            }
            .pointerInput(isAnnotating) {
                if (!isAnnotating) {
                    detectTapGestures(
                        onTap = { onToggleControls() },
                        onDoubleTap = {
                            if (zoomScale > 1.2f) {
                                zoomScale = 1f
                                panOffsetX = 0f
                            } else {
                                zoomScale = 2.2f
                                panOffsetX = clampPanX(panOffsetX, zoomScale)
                            }
                        }
                    )
                }
            }
            .pointerInput(listState) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            val zoomChange = event.calculateZoom()
                            val pan = event.calculatePan()
                            val newZoom = (zoomScale * zoomChange).coerceIn(1f, 4f)
                            zoomScale = newZoom
                            panOffsetX = if (newZoom <= 1.01f) {
                                0f
                            } else {
                                clampPanX(panOffsetX + pan.x, newZoom)
                            }
                            if (pan.y != 0f) {
                                listState.dispatchRawDelta(-pan.y / newZoom)
                            }
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            .pointerInput(zoomScale, isAnnotating) {
                if (!isAnnotating && zoomScale > 1.02f) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        panOffsetX = clampPanX(panOffsetX + dragAmount, zoomScale)
                    }
                }
            }
    ) {
        LazyColumn(
            state = listState,
            userScrollEnabled = !isAnnotating,
            contentPadding = PaddingValues(
                top = zoomPaddingDp,
                bottom = zoomPaddingDp,
                start = 8.dp,
                end = 8.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffsetX
                }
        ) {
            items(
                count = pageCount,
                key = { it }
            ) { pageIndex ->
                PdfPageCard(
                    controller = controller,
                    pageIndex = pageIndex,
                    targetWidthPx = targetRenderWidth,
                    colorFilter = colorFilter,
                    palette = palette,
                    pageAnnotations = annotationsByPage[pageIndex].orEmpty(),
                    isAnnotating = isAnnotating,
                    selectedTool = selectedTool,
                    selectedColorArgb = selectedColorArgb,
                    strokeWidthNormalized = strokeWidthNormalized,
                    onCommitStroke = { tool, pts -> onCommitStroke(pageIndex, tool, pts) },
                    onEraseAnnotation = onEraseAnnotation
                )
            }
        }

        if (zoomScale > 1.05f) {
            Surface(
                onClick = {
                    zoomScale = 1f
                    panOffsetX = 0f
                },
                color = palette.surface.copy(alpha = 0.9f),
                contentColor = palette.textPrimary,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 72.dp, end = 16.dp)
            ) {
                Text(
                    text = "${"%.1f".format(zoomScale)}x · Reset",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun PdfPageCard(
    controller: PdfDocumentController,
    pageIndex: Int,
    targetWidthPx: Int,
    colorFilter: androidx.compose.ui.graphics.ColorFilter?,
    palette: ReadingPalette,
    pageAnnotations: List<PdfAnnotationEntity>,
    isAnnotating: Boolean,
    selectedTool: PdfDrawToolOption,
    selectedColorArgb: Long,
    strokeWidthNormalized: Float,
    onCommitStroke: (PdfAnnotationTool, List<NormalizedPoint>) -> Unit,
    onEraseAnnotation: (PdfAnnotationEntity) -> Unit
) {
    val aspectRatio by produceState(initialValue = 0.707f, pageIndex) {
        value = controller.getPageDimension(pageIndex).aspectRatio.coerceIn(0.35f, 2.5f)
    }

    val bitmap by produceState<Bitmap?>(
        initialValue = controller.getCachedPage(pageIndex),
        pageIndex,
        targetWidthPx
    ) {
        value = controller.renderPage(pageIndex, targetWidthPx)
    }

    val placeholderBg = if (palette.isDark) Color(0xFF1E1F24) else Color(0xFFFFFFFF)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(4.dp))
            .background(placeholderBg)
    ) {
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = "Page ${pageIndex + 1}",
                contentScale = ContentScale.FillWidth,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
            PdfAnnotationCanvasOverlay(
                annotations = pageAnnotations,
                isAnnotating = isAnnotating,
                selectedTool = selectedTool,
                selectedColorArgb = selectedColorArgb,
                strokeWidthNormalized = strokeWidthNormalized,
                onCommitStroke = onCommitStroke,
                onEraseAnnotation = onEraseAnnotation,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CircularProgressIndicator(
                color = palette.accent
            )
        }
    }
}
