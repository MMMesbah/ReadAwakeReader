package com.readawake.reader.ui.reader

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.readawake.reader.data.local.PdfAnnotationEntity
import com.readawake.reader.data.local.PdfAnnotationTool
import com.readawake.reader.domain.NormalizedPoint
import com.readawake.reader.domain.PdfDualPageHelper
import com.readawake.reader.domain.PdfFitMode
import com.readawake.reader.domain.PdfRotation
import com.readawake.reader.domain.PdfScrollMode
import com.readawake.reader.domain.PdfViewingMath
import com.readawake.reader.engine.pdf.PdfDocumentController
import com.readawake.reader.ui.theme.ReadingPalette
import com.readawake.reader.ui.theme.pdfColorFilterFor
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun PdfReaderContent(
    controller: PdfDocumentController,
    pageCount: Int,
    listState: LazyListState,
    pagerState: PagerState,
    dualPagerState: PagerState,
    fitMode: PdfFitMode,
    scrollMode: PdfScrollMode,
    rotation: PdfRotation,
    initialZoomScale: Float,
    controlsVisible: Boolean,
    palette: ReadingPalette,
    annotations: List<PdfAnnotationEntity>,
    isAnnotating: Boolean,
    selectedTool: PdfDrawToolOption,
    selectedColorArgb: Long,
    strokeWidthNormalized: Float,
    onCommitStroke: (pageIndex: Int, tool: PdfAnnotationTool, points: List<NormalizedPoint>) -> Unit,
    onEraseAnnotation: (PdfAnnotationEntity) -> Unit,
    onZoomScaleCommitted: (Float) -> Unit,
    onToggleControls: () -> Unit,
    onPositionChanged: (pageIndex: Int, scrollIndex: Int, scrollOffset: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val densityDpi = configuration.densityDpi
    var viewportWidthPx by remember { mutableIntStateOf(1080) }
    var viewportHeightPx by remember { mutableIntStateOf(1920) }
    var zoomScale by remember(controller) {
        mutableFloatStateOf(PdfViewingMath.clampZoomScale(initialZoomScale))
    }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }
    var lastReportedPage by remember(controller) {
        mutableIntStateOf(listState.firstVisibleItemIndex.coerceAtLeast(0))
    }

    val statusTopInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val isDualPage = scrollMode == PdfScrollMode.DUAL_PAGE
    val targetRenderWidth = remember(viewportWidthPx, densityDpi, isDualPage) {
        PdfDocumentController.computeOptimalRenderWidthPx(
            containerWidthPx = viewportWidthPx,
            densityDpi = densityDpi,
            isDualPage = isDualPage
        )
    }

    val annotationsByPage = remember(annotations) {
        annotations.groupBy { it.pageIndex }
    }

    // Persist settled zoom scale smoothly per book
    LaunchedEffect(zoomScale) {
        delay(320L)
        onZoomScaleCommitted(zoomScale)
    }

    // Keep LazyColumn, HorizontalPager, and Dual-Page Spread pager aligned when switching scroll modes
    LaunchedEffect(scrollMode, pageCount) {
        val target = lastReportedPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        panOffsetY = 0f
        when (scrollMode) {
            PdfScrollMode.SINGLE_PAGE -> {
                if (pagerState.currentPage != target) {
                    pagerState.scrollToPage(target)
                }
            }
            PdfScrollMode.DUAL_PAGE -> {
                val targetSpread = PdfDualPageHelper.spreadIndexForPage(target, pageCount)
                if (dualPagerState.currentPage != targetSpread) {
                    dualPagerState.scrollToPage(targetSpread)
                }
            }
            PdfScrollMode.CONTINUOUS -> {
                if (listState.firstVisibleItemIndex != target) {
                    listState.scrollToItem(target)
                }
            }
        }
    }

    LaunchedEffect(listState, pagerState, dualPagerState, scrollMode, pageCount, targetRenderWidth, rotation) {
        when (scrollMode) {
            PdfScrollMode.CONTINUOUS -> {
                snapshotFlow {
                    listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                }
                    .distinctUntilChanged()
                    .collect { (firstIndex, offset) ->
                        val safePage = firstIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                        lastReportedPage = safePage
                        onPositionChanged(safePage, safePage, offset)
                        controller.prefetchNeighbors(safePage, targetRenderWidth, rotation.degrees)
                    }
            }
            PdfScrollMode.SINGLE_PAGE -> {
                snapshotFlow { pagerState.currentPage }
                    .distinctUntilChanged()
                    .collect { page ->
                        val safePage = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                        lastReportedPage = safePage
                        onPositionChanged(safePage, safePage, 0)
                        controller.prefetchNeighbors(safePage, targetRenderWidth, rotation.degrees)
                    }
            }
            PdfScrollMode.DUAL_PAGE -> {
                snapshotFlow { dualPagerState.currentPage }
                    .distinctUntilChanged()
                    .collect { spread ->
                        val firstPage = PdfDualPageHelper.firstPageOfSpread(spread, pageCount)
                        lastReportedPage = firstPage
                        onPositionChanged(firstPage, firstPage, 0)
                        val (_, rightPage) = PdfDualPageHelper.pagesInSpread(spread, pageCount)
                        controller.prefetchNeighbors(firstPage, targetRenderWidth, rotation.degrees)
                        if (rightPage != null) {
                            controller.prefetchNeighbors(rightPage, targetRenderWidth, rotation.degrees)
                        }
                    }
            }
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

    fun clampPanY(candidate: Float, zoom: Float): Float {
        val maxPan = ((zoom - 1f) * viewportHeightPx) / 2f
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
                panOffsetY = if (scrollMode != PdfScrollMode.CONTINUOUS) {
                    clampPanY(panOffsetY, zoomScale)
                } else {
                    0f
                }
            }
            .pointerInput(isAnnotating) {
                if (!isAnnotating) {
                    detectTapGestures(
                        onTap = { onToggleControls() },
                        onDoubleTap = {
                            val nextZoom = PdfViewingMath.nextDoubleTapZoom(zoomScale)
                            zoomScale = nextZoom
                            if (nextZoom <= 1.01f) {
                                panOffsetX = 0f
                                panOffsetY = 0f
                            } else {
                                panOffsetX = clampPanX(panOffsetX, nextZoom)
                            }
                        }
                    )
                }
            }
            .pointerInput(listState, scrollMode) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            val zoomChange = event.calculateZoom()
                            val pan = event.calculatePan()
                            val newZoom = PdfViewingMath.clampZoomScale(zoomScale * zoomChange)
                            zoomScale = newZoom
                            panOffsetX = if (newZoom <= 1.01f) {
                                0f
                            } else {
                                clampPanX(panOffsetX + pan.x, newZoom)
                            }
                            if (scrollMode == PdfScrollMode.CONTINUOUS) {
                                if (pan.y != 0f) {
                                    listState.dispatchRawDelta(-pan.y / newZoom)
                                }
                            } else {
                                panOffsetY = if (newZoom <= 1.01f) {
                                    0f
                                } else {
                                    clampPanY(panOffsetY + pan.y, newZoom)
                                }
                            }
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            .pointerInput(zoomScale, isAnnotating, scrollMode) {
                if (!isAnnotating && zoomScale > 1.02f) {
                    if (scrollMode == PdfScrollMode.CONTINUOUS) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            panOffsetX = clampPanX(panOffsetX + dragAmount, zoomScale)
                        }
                    } else {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            panOffsetX = clampPanX(panOffsetX + dragAmount.x, zoomScale)
                            panOffsetY = clampPanY(panOffsetY + dragAmount.y, zoomScale)
                        }
                    }
                }
            }
    ) {
        val zoomGraphicsModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0.5f)
                scaleX = zoomScale
                scaleY = zoomScale
                translationX = panOffsetX
                translationY = if (scrollMode != PdfScrollMode.CONTINUOUS) panOffsetY else 0f
            }

        when (scrollMode) {
            PdfScrollMode.CONTINUOUS -> {
                LazyColumn(
                    state = listState,
                    userScrollEnabled = !isAnnotating,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(
                        top = statusTopInset + 64.dp + zoomPaddingDp,
                        bottom = navBottomInset + 92.dp + zoomPaddingDp,
                        start = 8.dp,
                        end = 8.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = zoomGraphicsModifier
                ) {
                    items(
                        count = pageCount,
                        key = { it }
                    ) { pageIndex ->
                        PdfPageCard(
                            controller = controller,
                            pageIndex = pageIndex,
                            targetWidthPx = targetRenderWidth,
                            viewportWidthPx = viewportWidthPx,
                            viewportHeightPx = viewportHeightPx,
                            fitMode = fitMode,
                            rotation = rotation,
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
            }
            PdfScrollMode.SINGLE_PAGE -> {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isAnnotating && zoomScale <= 1.02f,
                    modifier = zoomGraphicsModifier
                ) { pageIndex ->
                    val pageContainerModifier = if (fitMode == PdfFitMode.FIT_WIDTH) {
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(
                                state = rememberScrollState(),
                                enabled = !isAnnotating && zoomScale <= 1.02f
                            )
                            .padding(
                                start = 8.dp,
                                end = 8.dp,
                                top = statusTopInset + 64.dp,
                                bottom = navBottomInset + 88.dp
                            )
                    } else {
                        Modifier
                            .fillMaxSize()
                            .padding(
                                start = 8.dp,
                                end = 8.dp,
                                top = statusTopInset + 12.dp,
                                bottom = navBottomInset + 12.dp
                            )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = pageContainerModifier
                    ) {
                        PdfPageCard(
                            controller = controller,
                            pageIndex = pageIndex,
                            targetWidthPx = targetRenderWidth,
                            viewportWidthPx = viewportWidthPx,
                            viewportHeightPx = viewportHeightPx,
                            fitMode = fitMode,
                            rotation = rotation,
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
            }
            PdfScrollMode.DUAL_PAGE -> {
                HorizontalPager(
                    state = dualPagerState,
                    userScrollEnabled = !isAnnotating && zoomScale <= 1.02f,
                    modifier = zoomGraphicsModifier
                ) { spreadIndex ->
                    val (leftPage, rightPage) = PdfDualPageHelper.pagesInSpread(spreadIndex, pageCount)
                    val spreadPadPx = with(density) { 12.dp.roundToPx() }
                    val halfViewportWidthPx = ((viewportWidthPx - spreadPadPx * 3) / 2).coerceAtLeast(180)
                    val spreadRowModifier = if (fitMode == PdfFitMode.FIT_WIDTH) {
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(
                                state = rememberScrollState(),
                                enabled = !isAnnotating && zoomScale <= 1.02f
                            )
                            .padding(
                                start = 12.dp,
                                end = 12.dp,
                                top = statusTopInset + 64.dp,
                                bottom = navBottomInset + 88.dp
                            )
                    } else {
                        Modifier
                            .fillMaxSize()
                            .padding(
                                start = 12.dp,
                                end = 12.dp,
                                top = statusTopInset + 12.dp,
                                bottom = navBottomInset + 12.dp
                            )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = spreadRowModifier
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f)
                        ) {
                            PdfPageCard(
                                controller = controller,
                                pageIndex = leftPage,
                                targetWidthPx = targetRenderWidth,
                                viewportWidthPx = halfViewportWidthPx,
                                viewportHeightPx = viewportHeightPx,
                                fitMode = fitMode,
                                rotation = rotation,
                                colorFilter = colorFilter,
                                palette = palette,
                                pageAnnotations = annotationsByPage[leftPage].orEmpty(),
                                isAnnotating = isAnnotating,
                                selectedTool = selectedTool,
                                selectedColorArgb = selectedColorArgb,
                                strokeWidthNormalized = strokeWidthNormalized,
                                onCommitStroke = { tool, pts -> onCommitStroke(leftPage, tool, pts) },
                                onEraseAnnotation = onEraseAnnotation
                            )
                        }
                        if (rightPage != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.weight(1f)
                            ) {
                                PdfPageCard(
                                    controller = controller,
                                    pageIndex = rightPage,
                                    targetWidthPx = targetRenderWidth,
                                    viewportWidthPx = halfViewportWidthPx,
                                    viewportHeightPx = viewportHeightPx,
                                    fitMode = fitMode,
                                    rotation = rotation,
                                    colorFilter = colorFilter,
                                    palette = palette,
                                    pageAnnotations = annotationsByPage[rightPage].orEmpty(),
                                    isAnnotating = isAnnotating,
                                    selectedTool = selectedTool,
                                    selectedColorArgb = selectedColorArgb,
                                    strokeWidthNormalized = strokeWidthNormalized,
                                    onCommitStroke = { tool, pts -> onCommitStroke(rightPage, tool, pts) },
                                    onEraseAnnotation = onEraseAnnotation
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (zoomScale > 1.05f) {
            Surface(
                onClick = {
                    zoomScale = 1f
                    panOffsetX = 0f
                    panOffsetY = 0f
                },
                color = palette.surface.copy(alpha = 0.9f),
                contentColor = palette.textPrimary,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = if (controlsVisible) 108.dp else 16.dp, end = 16.dp)
            ) {
                Text(
                    text = "${String.format(Locale.US, "%.1f", zoomScale)}x · Reset",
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
    viewportWidthPx: Int,
    viewportHeightPx: Int,
    fitMode: PdfFitMode,
    rotation: PdfRotation,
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
    val density = LocalDensity.current

    val aspectRatio by produceState(initialValue = 0.707f, pageIndex, rotation.degrees) {
        val dim = controller.getPageDimension(pageIndex, rotation.degrees)
        value = dim.aspectRatio.coerceIn(0.35f, 2.85f)
    }

    val bitmap by produceState<Bitmap?>(
        initialValue = controller.getCachedPage(pageIndex, rotation.degrees),
        pageIndex,
        targetWidthPx,
        rotation.degrees
    ) {
        value = controller.renderPage(pageIndex, targetWidthPx, rotation.degrees)
    }

    val placeholderBg = if (palette.isDark) Color(0xFF1E1F24) else Color(0xFFFFFFFF)

    val sizingModifier = if (fitMode == PdfFitMode.FIT_PAGE) {
        val horizontalMarginPx = with(density) { 16.dp.toPx() }
        val verticalMarginPx = with(density) { 24.dp.toPx() }
        val (fitW, fitH) = PdfViewingMath.computeFitPageSize(
            maxWidthPx = (viewportWidthPx - horizontalMarginPx).coerceAtLeast(120f),
            maxHeightPx = (viewportHeightPx - verticalMarginPx).coerceAtLeast(120f),
            pageAspectRatio = aspectRatio
        )
        val wDp = with(density) { fitW.toDp() }
        val hDp = with(density) { fitH.toDp() }
        Modifier.size(width = wDp, height = hDp)
    } else {
        Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = sizingModifier
            .clip(RoundedCornerShape(4.dp))
            .background(placeholderBg)
    ) {
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = "Page ${pageIndex + 1}",
                contentScale = ContentScale.FillBounds,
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
                rotation = rotation,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CircularProgressIndicator(
                color = palette.accent
            )
        }
    }
}