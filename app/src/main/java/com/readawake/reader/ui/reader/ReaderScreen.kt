package com.readawake.reader.ui.reader

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.provider.Settings
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.data.local.HighlightEntity
import com.readawake.reader.data.preferences.ReaderSettings
import com.readawake.reader.data.preferences.ReadingTheme
import com.readawake.reader.domain.LocalAdaptiveLayoutSpec
import com.readawake.reader.domain.PdfDualPageHelper
import com.readawake.reader.domain.PdfFitMode
import com.readawake.reader.domain.PdfRotation
import com.readawake.reader.domain.PdfScrollMode
import com.readawake.reader.domain.ReadingProgressCalculator
import com.readawake.reader.engine.tts.AccelerometerShakeMonitor
import com.readawake.reader.engine.tts.TtsPlaybackState
import com.readawake.reader.engine.tts.TtsUiState
import com.readawake.reader.ui.flashcards.FlashcardEditorDialog
import com.readawake.reader.ui.theme.ReadingPalette
import com.readawake.reader.ui.theme.toPalette
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    bookId: Long,
    viewModel: ReaderViewModel,
    onRegisterVolumeKeyHandler: (((KeyEvent) -> Boolean)?) -> Unit,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val highlights by viewModel.highlights.collectAsStateWithLifecycle()
    val pdfAnnotations by viewModel.pdfAnnotations.collectAsStateWithLifecycle()
    val pdfPageTextState by viewModel.pdfPageTextState.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val palette = settings.defaultReadingTheme.toPalette()

    val context = LocalContext.current
    val activity = context as? Activity
    val window = activity?.window
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }
    val layoutSpec = LocalAdaptiveLayoutSpec.current
    val isDualPageSupported = layoutSpec.isDualPagePdfSupported
    val effectivePdfScrollMode = if (settings.pdfScrollMode == PdfScrollMode.DUAL_PAGE && !isDualPageSupported) {
        PdfScrollMode.SINGLE_PAGE
    } else {
        settings.pdfScrollMode
    }

    fun cyclePdfScrollMode(current: PdfScrollMode): PdfScrollMode {
        return when (current) {
            PdfScrollMode.CONTINUOUS -> PdfScrollMode.SINGLE_PAGE
            PdfScrollMode.SINGLE_PAGE -> {
                if (isDualPageSupported) PdfScrollMode.DUAL_PAGE else PdfScrollMode.CONTINUOUS
            }
            PdfScrollMode.DUAL_PAGE -> PdfScrollMode.CONTINUOUS
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var showReaderSettingsSheet by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showPdfThumbnailsSheet by remember { mutableStateOf(false) }
    var showPdfTextSheet by remember { mutableStateOf(false) }
    var showMoreToolsSheet by remember { mutableStateOf(false) }
    var showThemeQuickBar by remember { mutableStateOf(false) }
    var showRulerQuickControls by remember { mutableStateOf(false) }
    var showGoToPageDialog by remember { mutableStateOf(false) }
    var pendingHighlightTarget by remember { mutableStateOf<HighlightCreationTarget?>(null) }
    var editingHighlight by remember { mutableStateOf<HighlightEntity?>(null) }
    var pendingFlashcardDraft by remember { mutableStateOf<Pair<String, String>?>(null) }
    var isPdfAnnotating by remember { mutableStateOf(false) }
    var selectedDrawTool by remember { mutableStateOf(PdfDrawToolOption.PEN) }
    var selectedDrawColorArgb by remember { mutableLongStateOf(PdfAnnotationSwatches.first()) }
    var strokeWidthNormalized by remember { mutableFloatStateOf(0.006f) }
    var isStudyWorkspaceOpen by rememberSaveable { mutableStateOf(false) }
    var workspaceSplitFraction by rememberSaveable { mutableFloatStateOf(0.62f) }
    var portraitWorkspaceExpanded by rememberSaveable { mutableStateOf(false) }
    var isAutoScrollBarVisible by remember { mutableStateOf(false) }
    var isAutoScrolling by remember { mutableStateOf(false) }
    var viewportHeightPx by remember { mutableIntStateOf(1600) }

    BackHandler(
        enabled = isPdfAnnotating || isStudyWorkspaceOpen || showThemeQuickBar || isAutoScrollBarVisible
    ) {
        when {
            isPdfAnnotating -> isPdfAnnotating = false
            isStudyWorkspaceOpen -> isStudyWorkspaceOpen = false
            showThemeQuickBar -> showThemeQuickBar = false
            isAutoScrollBarVisible -> {
                isAutoScrollBarVisible = false
                isAutoScrolling = false
            }
        }
    }

    val isCurrentBookmarked = remember(bookmarks, uiState.currentPage) {
        bookmarks.any { it.pageIndex == uiState.currentPage }
    }
    val bookmarkedPagesSet = remember(bookmarks) {
        bookmarks.map { it.pageIndex }.toSet()
    }

    // Brightness state for left-edge 18% slide gesture
    var brightnessFraction by remember {
        mutableFloatStateOf(readCurrentScreenBrightness(activity))
    }
    var isAdjustingBrightness by remember { mutableStateOf(false) }
    var showBrightnessHud by remember { mutableStateOf(false) }

    LaunchedEffect(isAdjustingBrightness, showBrightnessHud) {
        if (!isAdjustingBrightness && showBrightnessHud) {
            delay(1_100L)
            showBrightnessHud = false
        }
    }

    LaunchedEffect(Unit) {
        viewModel.notices.collect { notice ->
            when (notice) {
                is ReaderNoticeEvent.Message -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(notice.text)
                }
                is ReaderNoticeEvent.BookmarkAdded -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = "Bookmarked ${notice.label}",
                        actionLabel = "Notes",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        showBookmarksSheet = true
                    }
                }
            }
        }
    }

    // Auto Keep Screen On while reading
    DisposableEffect(window, settings.keepScreenOn) {
        if (window != null) {
            if (settings.keepScreenOn) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Restore system brightness override when exiting reader
    DisposableEffect(window) {
        onDispose {
            if (window != null) {
                val attrs = window.attributes
                attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = attrs
            }
        }
    }

    // Track active reading duration + save progress on pause/resume/exit
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.onReaderResumed()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onReaderResumed()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    viewModel.onReaderPausedAndFlush()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onReaderPausedAndFlush()
        }
    }

    // Shake to Speak: register accelerometer ONLY while Reader is resumed & toggle is ON
    val shakeMonitor = remember(context) {
        AccelerometerShakeMonitor(context) {
            viewModel.toggleTtsFromShake()
        }
    }
    DisposableEffect(lifecycleOwner, settings.shakeToSpeakEnabled, shakeMonitor) {
        if (settings.shakeToSpeakEnabled &&
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) {
            shakeMonitor.start()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (settings.shakeToSpeakEnabled) {
                        shakeMonitor.start()
                    }
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    shakeMonitor.stop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            shakeMonitor.stop()
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val doc = uiState.document
    val activeListState: LazyListState? = when (doc) {
        is LoadedDocument.Pdf -> key(bookId, doc.pageCount) {
            rememberLazyListState(
                initialFirstVisibleItemIndex = uiState.initialScrollIndex,
                initialFirstVisibleItemScrollOffset = uiState.initialScrollOffset
            )
        }
        is LoadedDocument.Epub -> key(bookId, uiState.currentPage) {
            rememberLazyListState(
                initialFirstVisibleItemIndex = uiState.initialScrollIndex,
                initialFirstVisibleItemScrollOffset = uiState.initialScrollOffset
            )
        }
        is LoadedDocument.Txt -> key(bookId, doc.book.paragraphs.size) {
            rememberLazyListState(
                initialFirstVisibleItemIndex = uiState.initialScrollIndex,
                initialFirstVisibleItemScrollOffset = uiState.initialScrollOffset
            )
        }
        else -> null
    }
    val pdfPagerState: PagerState? = when (doc) {
        is LoadedDocument.Pdf -> key(bookId, doc.pageCount) {
            rememberPagerState(
                initialPage = uiState.initialScrollIndex.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0)),
                pageCount = { doc.pageCount }
            )
        }
        else -> null
    }
    val pdfDualPagerState: PagerState? = when (doc) {
        is LoadedDocument.Pdf -> key(bookId, doc.pageCount) {
            val initialSpread = PdfDualPageHelper.spreadIndexForPage(
                pageIndex = uiState.initialScrollIndex,
                totalPages = doc.pageCount
            )
            rememberPagerState(
                initialPage = initialSpread,
                pageCount = { PdfDualPageHelper.spreadCount(doc.pageCount) }
            )
        }
        else -> null
    }

    fun jumpToPageOrChapter(targetIndex: Int, recordInHistory: Boolean = true) {
        val clamped = ReadingProgressCalculator.clampPageIndex(targetIndex, uiState.totalPages)
        if (recordInHistory && doc is LoadedDocument.Pdf) {
            viewModel.recordExplicitJump(clamped)
        }
        when (doc) {
            is LoadedDocument.Pdf -> {
                coroutineScope.launch {
                    when (effectivePdfScrollMode) {
                        PdfScrollMode.SINGLE_PAGE -> pdfPagerState?.scrollToPage(clamped)
                        PdfScrollMode.DUAL_PAGE -> {
                            val targetSpread = PdfDualPageHelper.spreadIndexForPage(clamped, doc.pageCount)
                            pdfDualPagerState?.scrollToPage(targetSpread)
                        }
                        PdfScrollMode.CONTINUOUS -> activeListState?.scrollToItem(clamped)
                    }
                }
            }
            is LoadedDocument.Epub -> {
                viewModel.selectEpubChapter(clamped)
            }
            is LoadedDocument.Txt -> {
                val paraIndex = doc.book.pageFirstParagraphIndex[clamped] ?: 0
                coroutineScope.launch {
                    activeListState?.scrollToItem(paraIndex)
                }
            }
            else -> Unit
        }
    }

    // Volume Key Paging handler
    val latestVolumePagingEnabled by rememberUpdatedState(settings.volumeKeyPaging)
    val latestDoc by rememberUpdatedState(doc)
    val latestActiveListState by rememberUpdatedState(activeListState)
    val latestPdfPagerState by rememberUpdatedState(pdfPagerState)
    val latestPdfDualPagerState by rememberUpdatedState(pdfDualPagerState)
    val latestPdfScrollMode by rememberUpdatedState(effectivePdfScrollMode)
    val latestCurrentPage by rememberUpdatedState(uiState.currentPage)
    val latestTotalPages by rememberUpdatedState(uiState.totalPages)
    val latestViewportHeight by rememberUpdatedState(viewportHeightPx)

    DisposableEffect(Unit) {
        val handler: (KeyEvent) -> Boolean = { event ->
            if (!latestVolumePagingEnabled) {
                false
            } else {
                val isUp = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP
                val isDown = event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
                if (!isUp && !isDown) {
                    false
                } else {
                    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                        val listState = latestActiveListState
                        val currentDoc = latestDoc
                        if (listState != null) {
                            coroutineScope.launch {
                                when (currentDoc) {
                                    is LoadedDocument.Pdf -> {
                                        when (latestPdfScrollMode) {
                                            PdfScrollMode.DUAL_PAGE -> {
                                                val spreadCount = PdfDualPageHelper.spreadCount(latestTotalPages)
                                                val currentSpread = latestPdfDualPagerState?.currentPage
                                                    ?: PdfDualPageHelper.spreadIndexForPage(latestCurrentPage, latestTotalPages)
                                                val nextSpread = if (isDown) {
                                                    (currentSpread + 1).coerceAtMost(spreadCount - 1)
                                                } else {
                                                    (currentSpread - 1).coerceAtLeast(0)
                                                }
                                                latestPdfDualPagerState?.animateScrollToPage(nextSpread)
                                            }
                                            PdfScrollMode.SINGLE_PAGE -> {
                                                val next = if (isDown) {
                                                    (latestCurrentPage + 1).coerceAtMost(latestTotalPages - 1)
                                                } else {
                                                    (latestCurrentPage - 1).coerceAtLeast(0)
                                                }
                                                latestPdfPagerState?.animateScrollToPage(next)
                                            }
                                            PdfScrollMode.CONTINUOUS -> {
                                                val next = if (isDown) {
                                                    (latestCurrentPage + 1).coerceAtMost(latestTotalPages - 1)
                                                } else {
                                                    (latestCurrentPage - 1).coerceAtLeast(0)
                                                }
                                                listState.animateScrollToItem(next)
                                            }
                                        }
                                    }
                                    is LoadedDocument.Epub -> {
                                        val step = latestViewportHeight * 0.85f
                                        if (isDown) {
                                            if (listState.canScrollForward) {
                                                listState.animateScrollBy(step)
                                            } else if (latestCurrentPage < latestTotalPages - 1) {
                                                viewModel.selectEpubChapter(latestCurrentPage + 1)
                                            }
                                        } else {
                                            if (listState.canScrollBackward) {
                                                listState.animateScrollBy(-step)
                                            } else if (latestCurrentPage > 0) {
                                                viewModel.selectEpubChapter(latestCurrentPage - 1)
                                            }
                                        }
                                    }
                                    is LoadedDocument.Txt -> {
                                        val step = latestViewportHeight * 0.85f
                                        listState.animateScrollBy(if (isDown) step else -step)
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                    true
                }
            }
        }
        onRegisterVolumeKeyHandler(handler)
        onDispose {
            onRegisterVolumeKeyHandler(null)
        }
    }

    // Smooth real-time Auto-Scroll loop
    LaunchedEffect(
        isAutoScrolling,
        settings.autoScrollSpeed,
        activeListState,
        uiState.currentPage,
        doc
    ) {
        val listState = activeListState ?: return@LaunchedEffect
        if (!isAutoScrolling) return@LaunchedEffect

        var lastFrameNanos = 0L
        while (isAutoScrolling) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L && !listState.isScrollInProgress) {
                    val dtSeconds = ((frameNanos - lastFrameNanos) / 1_000_000_000f)
                        .coerceIn(0f, 0.05f)
                    val dpPerSecond = 18f + (settings.autoScrollSpeed.coerceIn(0.05f, 1f) * 220f)
                    val pxPerSecond = with(density) { dpPerSecond.dp.toPx() }
                    val deltaPx = pxPerSecond * dtSeconds

                    if (listState.canScrollForward) {
                        listState.dispatchRawDelta(deltaPx)
                    } else if (doc is LoadedDocument.Epub &&
                        uiState.currentPage < uiState.totalPages - 1
                    ) {
                        viewModel.selectEpubChapter(uiState.currentPage + 1)
                    } else {
                        isAutoScrolling = false
                    }
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    val pdfDoc = doc as? LoadedDocument.Pdf
    val epubDoc = doc as? LoadedDocument.Epub
    val isPdf = pdfDoc != null
    val isEpub = epubDoc != null
    val isTtsBarVisible = ttsState.playbackState != TtsPlaybackState.IDLE

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isEpub,
        drawerContent = {
            if (epubDoc != null) {
                EpubTocDrawerSheet(
                    title = epubDoc.book.title,
                    tocItems = epubDoc.book.tableOfContents,
                    currentChapterIndex = uiState.currentPage,
                    palette = palette,
                    onSelectChapter = { chapterIndex ->
                        viewModel.selectEpubChapter(chapterIndex)
                        coroutineScope.launch { drawerState.close() }
                    }
                )
            }
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
        ) {
            val isWideWorkspace = maxWidth >= 600.dp
            val totalContainerWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
            val showSideSplitPane = isWideWorkspace && isStudyWorkspaceOpen
            val showPortraitNotesOverlay = !isWideWorkspace && isStudyWorkspaceOpen

            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(if (showSideSplitPane) workspaceSplitFraction else 1f)
                        .fillMaxHeight()
                        .background(palette.background)
                        .onSizeChanged { viewportHeightPx = it.height.coerceAtLeast(1) }
                ) {
            when (doc) {
                LoadedDocument.Loading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        CircularProgressIndicator(color = palette.accent)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Opening book...",
                            color = palette.textSecondary
                        )
                    }
                }
                is LoadedDocument.Error -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp)
                    ) {
                        Text(
                            text = "Could not open book",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = doc.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        TextButton(onClick = onNavigateBack) {
                            Text("Back to Bookshelf", color = palette.accent)
                        }
                    }
                }
                is LoadedDocument.Pdf -> {
                    if (activeListState != null && pdfPagerState != null && pdfDualPagerState != null) {
                        PdfReaderContent(
                            controller = doc.controller,
                            pageCount = doc.pageCount,
                            listState = activeListState,
                            pagerState = pdfPagerState,
                            dualPagerState = pdfDualPagerState,
                            fitMode = settings.pdfFitMode,
                            scrollMode = effectivePdfScrollMode,
                            rotation = uiState.pdfRotation,
                            initialZoomScale = uiState.initialPdfZoom,
                            controlsVisible = controlsVisible,
                            palette = palette,
                            annotations = pdfAnnotations,
                            isAnnotating = isPdfAnnotating,
                            selectedTool = selectedDrawTool,
                            selectedColorArgb = selectedDrawColorArgb,
                            strokeWidthNormalized = strokeWidthNormalized,
                            onCommitStroke = { pageIndex, tool, points ->
                                viewModel.commitPdfAnnotation(
                                    pageIndex = pageIndex,
                                    toolType = tool,
                                    colorArgb = selectedDrawColorArgb,
                                    strokeWidthNormalized = strokeWidthNormalized,
                                    points = points
                                )
                            },
                            onEraseAnnotation = viewModel::erasePdfAnnotation,
                            onZoomScaleCommitted = viewModel::onPdfZoomChanged,
                            onToggleControls = {
                                controlsVisible = !controlsVisible
                                if (!controlsVisible) {
                                    showThemeQuickBar = false
                                    showRulerQuickControls = false
                                }
                            },
                            onPositionChanged = { page, idx, off ->
                                viewModel.onPageOrScrollChanged(page, idx, off)
                            }
                        )
                    }
                }
                is LoadedDocument.Epub -> {
                    if (activeListState != null) {
                        val chapterHighlights = remember(highlights, uiState.currentPage) {
                            highlights.filter { it.chapterOrPageIndex == uiState.currentPage }
                        }
                        EpubReaderContent(
                            epubBook = doc.book,
                            currentChapterIndex = uiState.currentPage,
                            listState = activeListState,
                            settings = settings,
                            palette = palette,
                            chapterHighlights = chapterHighlights,
                            onToggleControls = {
                                controlsVisible = !controlsVisible
                                if (!controlsVisible) {
                                    showThemeQuickBar = false
                                    showRulerQuickControls = false
                                }
                            },
                            onSelectChapter = viewModel::selectEpubChapter,
                            onRequestCreateHighlight = { target -> pendingHighlightTarget = target },
                            onClickExistingHighlight = { existing -> editingHighlight = existing },
                            onPositionChanged = { chapter, idx, off, frac ->
                                viewModel.onPageOrScrollChanged(chapter, idx, off, frac)
                            }
                        )
                    }
                }
                is LoadedDocument.Txt -> {
                    if (activeListState != null) {
                        TxtReaderContent(
                            txtBook = doc.book,
                            listState = activeListState,
                            settings = settings,
                            palette = palette,
                            bookHighlights = highlights,
                            onToggleControls = {
                                controlsVisible = !controlsVisible
                                if (!controlsVisible) {
                                    showThemeQuickBar = false
                                    showRulerQuickControls = false
                                }
                            },
                            onRequestCreateHighlight = { target -> pendingHighlightTarget = target },
                            onClickExistingHighlight = { existing -> editingHighlight = existing },
                            onPositionChanged = { page, idx, off ->
                                viewModel.onPageOrScrollChanged(page, idx, off)
                            }
                        )
                    }
                }
            }

            // Reading Ruler Focus Overlay
            if (settings.readingRulerEnabled &&
                doc !is LoadedDocument.Loading &&
                doc !is LoadedDocument.Error
            ) {
                var liveRulerPos by remember(settings.readingRulerPositionFraction) {
                    mutableFloatStateOf(settings.readingRulerPositionFraction)
                }
                ReadingRulerOverlay(
                    style = settings.readingRulerStyle,
                    positionFraction = liveRulerPos,
                    bandHeightDp = settings.readingRulerBandHeightDp,
                    opacity = settings.readingRulerOpacity,
                    palette = palette,
                    showQuickControls = showRulerQuickControls,
                    onPositionFractionChange = { liveRulerPos = it },
                    onPositionDragFinished = viewModel::setReadingRulerPositionFraction,
                    onToggleQuickControls = { showRulerQuickControls = !showRulerQuickControls },
                    onStyleChange = viewModel::setReadingRulerStyle,
                    onBandHeightChange = viewModel::setReadingRulerBandHeightDp,
                    onOpacityChange = viewModel::setReadingRulerOpacity,
                    onDisableRuler = {
                        showRulerQuickControls = false
                        viewModel.setReadingRulerEnabled(false)
                    }
                )
            }

            // Left-Edge 18% Vertical Brightness Gesture Zone (paused while drawing annotations)
            if (!isPdfAnnotating && doc !is LoadedDocument.Loading && doc !is LoadedDocument.Error) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.18f)
                        .align(Alignment.CenterStart)
                        .pointerInput(window) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var accumDy = 0f
                                var dragging = false
                                val slop = viewConfiguration.touchSlop

                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.size > 1) {
                                        break
                                    }
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break

                                    val dy = change.position.y - change.previousPosition.y
                                    val dx = change.position.x - change.previousPosition.x

                                    if (!dragging) {
                                        accumDy += dy
                                        if (abs(accumDy) > slop && abs(accumDy) > abs(dx)) {
                                            dragging = true
                                            isAdjustingBrightness = true
                                            showBrightnessHud = true
                                            if (window != null && window.attributes.screenBrightness < 0f) {
                                                brightnessFraction = readCurrentScreenBrightness(activity)
                                            }
                                        }
                                    }

                                    if (dragging) {
                                        change.consume()
                                        val delta = -dy / (size.height.coerceAtLeast(1) * 0.65f)
                                        val updated = (brightnessFraction + delta).coerceIn(0.02f, 1.0f)
                                        brightnessFraction = updated
                                        if (window != null) {
                                            val attrs = window.attributes
                                            attrs.screenBrightness = updated
                                            window.attributes = attrs
                                        }
                                    }
                                }
                                isAdjustingBrightness = false
                            }
                        }
                )
            }

            // Sleek On-Screen Brightness HUD Indicator
            androidx.compose.animation.AnimatedVisibility(
                visible = showBrightnessHud,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                BrightnessHud(
                    brightness = brightnessFraction,
                    palette = palette
                )
            }

            // Top Reader Bar
            androidx.compose.animation.AnimatedVisibility(
                visible = controlsVisible,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                ReaderTopBar(
                    title = uiState.book?.title ?: "Reader",
                    isEpub = isEpub,
                    isBookmarked = isCurrentBookmarked,
                    isWorkspaceOpen = isStudyWorkspaceOpen,
                    isUltraCompact = layoutSpec.isUltraCompactPhone,
                    palette = palette,
                    onBack = {
                        viewModel.onReaderPausedAndFlush()
                        onNavigateBack()
                    },
                    onToggleBookmark = viewModel::toggleBookmarkAtCurrentPage,
                    onToggleStudyWorkspace = { isStudyWorkspaceOpen = !isStudyWorkspaceOpen },
                    onOpenToc = {
                        coroutineScope.launch { drawerState.open() }
                    },
                    onOpenSettings = { showReaderSettingsSheet = true }
                )
            }

            // Quick PDF View Controls Pill (Fit / Scroll / Rotate 90° CW)
            androidx.compose.animation.AnimatedVisibility(
                visible = isPdf && controlsVisible && !showThemeQuickBar && !isPdfAnnotating,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = 64.dp, end = 14.dp)
            ) {
                PdfQuickControlsPill(
                    fitMode = settings.pdfFitMode,
                    scrollMode = effectivePdfScrollMode,
                    rotation = uiState.pdfRotation,
                    palette = palette,
                    onToggleFitMode = {
                        val next = if (settings.pdfFitMode == PdfFitMode.FIT_WIDTH) {
                            PdfFitMode.FIT_PAGE
                        } else {
                            PdfFitMode.FIT_WIDTH
                        }
                        viewModel.setPdfFitMode(next)
                    },
                    onToggleScrollMode = {
                        viewModel.setPdfScrollMode(cyclePdfScrollMode(effectivePdfScrollMode))
                    },
                    onRotateClockwise = viewModel::rotatePdfClockwise
                )
            }

            // Compact PDF Back / Forward Jump History buttons
            androidx.compose.animation.AnimatedVisibility(
                visible = isPdf && controlsVisible && !showThemeQuickBar &&
                    (uiState.canJumpBack || uiState.canJumpForward),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = 64.dp, start = 14.dp)
            ) {
                PdfJumpHistoryPill(
                    canGoBack = uiState.canJumpBack,
                    canGoForward = uiState.canJumpForward,
                    palette = palette,
                    onJumpBack = {
                        viewModel.popJumpBackTarget()?.let { target ->
                            jumpToPageOrChapter(target, recordInHistory = false)
                        }
                    },
                    onJumpForward = {
                        viewModel.popJumpForwardTarget()?.let { target ->
                            jumpToPageOrChapter(target, recordInHistory = false)
                        }
                    }
                )
            }

            // Instant 4-Theme Quick Switcher Bar
            androidx.compose.animation.AnimatedVisibility(
                visible = controlsVisible && showThemeQuickBar,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = 64.dp, start = 16.dp, end = 16.dp)
            ) {
                ThemeQuickBar(
                    selectedTheme = settings.defaultReadingTheme,
                    palette = palette,
                    onSelectTheme = viewModel::setReadingTheme
                )
            }

            val dockVisible = controlsVisible && !showPortraitNotesOverlay
            val bottomOverlayOffset = when {
                dockVisible && isAutoScrollBarVisible && isTtsBarVisible -> 252.dp
                dockVisible -> 170.dp
                else -> 20.dp
            }

            // Floating TTS Mini-Player
            androidx.compose.animation.AnimatedVisibility(
                visible = isTtsBarVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (dockVisible && !isAutoScrollBarVisible) 170.dp
                        else if (dockVisible && isAutoScrollBarVisible) 248.dp
                        else if (isAutoScrollBarVisible) 98.dp
                        else 20.dp
                    )
            ) {
                TtsMiniPlayer(
                    ttsState = ttsState,
                    palette = palette,
                    onTogglePlayPause = {
                        if (ttsState.playbackState == TtsPlaybackState.PLAYING) {
                            viewModel.pauseTts()
                        } else {
                            viewModel.resumeTts()
                        }
                    },
                    onStop = viewModel::stopTts,
                    onSpeedChange = viewModel::setTtsSpeed
                )
            }

            // Floating Auto-Scroll Play/Pause & Speed Control
            androidx.compose.animation.AnimatedVisibility(
                visible = isAutoScrollBarVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (dockVisible) 170.dp else 20.dp
                    )
            ) {
                AutoScrollFloatingControl(
                    isPlaying = isAutoScrolling,
                    speed = settings.autoScrollSpeed,
                    palette = palette,
                    onTogglePlay = { isAutoScrolling = !isAutoScrolling },
                    onSpeedChange = viewModel::setAutoScrollSpeed,
                    onClose = {
                        isAutoScrolling = false
                        isAutoScrollBarVisible = false
                    }
                )
            }

            // Floating PDF Annotation Drawing Toolbar
            androidx.compose.animation.AnimatedVisibility(
                visible = isPdf && isPdfAnnotating && !showPortraitNotesOverlay,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(
                        start = 12.dp,
                        end = 12.dp,
                        bottom = if (dockVisible) 170.dp else 16.dp
                    )
            ) {
                PdfAnnotationToolbar(
                    selectedTool = selectedDrawTool,
                    selectedColorArgb = selectedDrawColorArgb,
                    strokeWidthNormalized = strokeWidthNormalized,
                    canUndo = uiState.canUndoAnnotation,
                    canRedo = uiState.canRedoAnnotation,
                    palette = palette,
                    onSelectTool = { selectedDrawTool = it },
                    onSelectColor = { selectedDrawColorArgb = it },
                    onStrokeWidthChange = { strokeWidthNormalized = it },
                    onUndo = viewModel::undoPdfAnnotation,
                    onRedo = viewModel::redoPdfAnnotation,
                    onDone = { isPdfAnnotating = false }
                )
            }

            // Immersive Floating Rounded Bottom Control Dock
            androidx.compose.animation.AnimatedVisibility(
                visible = dockVisible && doc !is LoadedDocument.Loading && doc !is LoadedDocument.Error,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                ReaderBottomBar(
                    currentPage = uiState.currentPage,
                    totalPages = uiState.totalPages,
                    progressPercent = uiState.progressPercent,
                    isPdf = isPdf,
                    isEpub = isEpub,
                    chapterTitle = epubDoc?.book?.chapters?.getOrNull(uiState.currentPage)?.title,
                    isTtsActive = isTtsBarVisible,
                    isPdfAnnotating = isPdfAnnotating,
                    isUltraCompact = layoutSpec.isUltraCompactPhone,
                    palette = palette,
                    onScrubToPage = { target -> jumpToPageOrChapter(target, recordInHistory = true) },
                    onOpenGoToPage = { showGoToPageDialog = true },
                    onOpenPdfThumbnails = { showPdfThumbnailsSheet = true },
                    onOpenPdfSelectCopy = {
                        viewModel.loadPdfPageText(uiState.currentPage)
                        showPdfTextSheet = true
                    },
                    onTogglePdfAnnotate = {
                        val next = !isPdfAnnotating
                        isPdfAnnotating = next
                        if (next) {
                            isAutoScrolling = false
                            isAutoScrollBarVisible = false
                            showThemeQuickBar = false
                            showRulerQuickControls = false
                        }
                    },
                    onOpenEpubToc = {
                        coroutineScope.launch { drawerState.open() }
                    },
                    onOpenBookmarksSheet = { showBookmarksSheet = true },
                    onToggleThemePicker = { showThemeQuickBar = !showThemeQuickBar },
                    onToggleTts = viewModel::startOrToggleTts,
                    onOpenMoreTools = { showMoreToolsSheet = true }
                )
            }

            // Quick-Toggle Study Notes Panel (Portrait / Narrow Phone Overlay)
            androidx.compose.animation.AnimatedVisibility(
                visible = showPortraitNotesOverlay && doc !is LoadedDocument.Loading && doc !is LoadedDocument.Error,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(if (portraitWorkspaceExpanded) 0.78f else 0.46f)
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                StudyWorkspacePanel(
                    isSidePane = false,
                    isExpandedPortrait = portraitWorkspaceExpanded,
                    onToggleExpandPortrait = { portraitWorkspaceExpanded = !portraitWorkspaceExpanded },
                    onClose = { isStudyWorkspaceOpen = false },
                    isEpub = isEpub,
                    currentPage = uiState.currentPage,
                    currentLocationLabel = viewModel.currentChapterOrPageLabel(),
                    bookmarks = bookmarks,
                    highlights = highlights,
                    palette = palette,
                    onSaveNoteForCurrentPage = { note ->
                        viewModel.saveNoteForPage(
                            pageIndex = uiState.currentPage,
                            chapterTitle = viewModel.currentChapterOrPageLabel(),
                            note = note
                        )
                    },
                    onUpdateBookmarkNote = viewModel::updateBookmarkNote,
                    onDeleteBookmark = viewModel::deleteBookmark,
                    onJumpToLocation = { target -> jumpToPageOrChapter(target, recordInHistory = true) },
                    onEditHighlight = { editingHighlight = it },
                    onDeleteHighlight = viewModel::deleteHighlight,
                    onTurnBookmarkToFlashcard = { bm ->
                        pendingFlashcardDraft = buildBookmarkFlashcardDraft(
                            bookmark = bm,
                            isEpub = isEpub,
                            fallbackBookTitle = uiState.book?.title ?: "Reading Note"
                        )
                    },
                    onTurnHighlightToFlashcard = { hl ->
                        pendingFlashcardDraft = hl.selectedText.trim() to hl.note.trim()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = bottomOverlayOffset.coerceAtLeast(16.dp))
            )
        }

        // Side-by-Side Split-Screen Study Workspace (Tablet / Landscape >= 600.dp)
        if (showSideSplitPane) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(12.dp)
                    .fillMaxHeight()
                    .background(palette.surface)
                    .pointerInput(totalContainerWidthPx) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val delta = dragAmount / totalContainerWidthPx
                            workspaceSplitFraction = (workspaceSplitFraction + delta).coerceIn(0.40f, 0.78f)
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.divider)
                )
            }

            StudyWorkspacePanel(
                isSidePane = true,
                isExpandedPortrait = false,
                onToggleExpandPortrait = {},
                onClose = { isStudyWorkspaceOpen = false },
                isEpub = isEpub,
                currentPage = uiState.currentPage,
                currentLocationLabel = viewModel.currentChapterOrPageLabel(),
                bookmarks = bookmarks,
                highlights = highlights,
                palette = palette,
                onSaveNoteForCurrentPage = { note ->
                    viewModel.saveNoteForPage(
                        pageIndex = uiState.currentPage,
                        chapterTitle = viewModel.currentChapterOrPageLabel(),
                        note = note
                    )
                },
                onUpdateBookmarkNote = viewModel::updateBookmarkNote,
                onDeleteBookmark = viewModel::deleteBookmark,
                onJumpToLocation = { target -> jumpToPageOrChapter(target, recordInHistory = true) },
                onEditHighlight = { editingHighlight = it },
                onDeleteHighlight = viewModel::deleteHighlight,
                onTurnBookmarkToFlashcard = { bm ->
                    pendingFlashcardDraft = buildBookmarkFlashcardDraft(
                        bookmark = bm,
                        isEpub = isEpub,
                        fallbackBookTitle = uiState.book?.title ?: "Reading Note"
                    )
                },
                onTurnHighlightToFlashcard = { hl ->
                    pendingFlashcardDraft = hl.selectedText.trim() to hl.note.trim()
                },
                modifier = Modifier
                    .weight(1f - workspaceSplitFraction)
                    .fillMaxHeight()
                    .background(palette.surface)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            )
        }
            }
        }
    }

    if (showGoToPageDialog) {
        GoToPageDialog(
            currentPage = uiState.currentPage,
            totalPages = uiState.totalPages,
            isEpub = isEpub,
            onDismiss = { showGoToPageDialog = false },
            onJump = { pageIndex ->
                showGoToPageDialog = false
                jumpToPageOrChapter(pageIndex, recordInHistory = true)
            }
        )
    }

    if (showPdfThumbnailsSheet && pdfDoc != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPdfThumbnailsSheet = false },
            sheetState = sheetState,
            containerColor = palette.surface,
            contentColor = palette.textPrimary,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            PdfThumbnailsSheetContent(
                controller = pdfDoc.controller,
                pageCount = pdfDoc.pageCount,
                currentPage = uiState.currentPage,
                bookmarkedPages = bookmarkedPagesSet,
                palette = palette,
                onSelectPage = { pageIndex ->
                    showPdfThumbnailsSheet = false
                    jumpToPageOrChapter(pageIndex, recordInHistory = true)
                }
            )
        }
    }

    if (showPdfTextSheet && pdfDoc != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val currentPageHighlights = remember(highlights, uiState.currentPage) {
            highlights.filter { it.chapterOrPageIndex == uiState.currentPage }
        }
        ModalBottomSheet(
            onDismissRequest = { showPdfTextSheet = false },
            sheetState = sheetState,
            containerColor = palette.surface,
            contentColor = palette.textPrimary,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            PdfPageTextSheetContent(
                pageIndex = uiState.currentPage,
                state = pdfPageTextState,
                pageHighlights = currentPageHighlights,
                palette = palette,
                onRetry = { viewModel.loadPdfPageText(uiState.currentPage) },
                onCopyFullPage = { fullText ->
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(
                        ClipData.newPlainText(
                            "${uiState.book?.title ?: "PDF"} Page ${uiState.currentPage + 1}",
                            fullText
                        )
                    )
                    viewModel.showNoticeMessage("Page ${uiState.currentPage + 1} copied to clipboard")
                },
                onSelectBlockToHighlight = { target ->
                    showPdfTextSheet = false
                    pendingHighlightTarget = target
                },
                onClickExistingHighlight = { existing ->
                    showPdfTextSheet = false
                    editingHighlight = existing
                },
                onTurnBlockToFlashcard = { blockText ->
                    showPdfTextSheet = false
                    pendingFlashcardDraft = blockText.trim() to ""
                },
                onSwitchToDrawingHighlighter = {
                    showPdfTextSheet = false
                    isPdfAnnotating = true
                    selectedDrawTool = PdfDrawToolOption.HIGHLIGHTER
                    isAutoScrolling = false
                    isAutoScrollBarVisible = false
                    showThemeQuickBar = false
                    showRulerQuickControls = false
                }
            )
        }
    }

    if (showMoreToolsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMoreToolsSheet = false },
            sheetState = sheetState,
            containerColor = palette.surface,
            contentColor = palette.textPrimary,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            ReaderMoreToolsSheetContent(
                isPdf = isPdf,
                isEpub = isEpub,
                isRulerActive = settings.readingRulerEnabled,
                isAutoScrollActive = isAutoScrollBarVisible,
                isTtsActive = isTtsBarVisible,
                isWorkspaceOpen = isStudyWorkspaceOpen,
                bookmarkCount = bookmarks.size,
                pdfFitMode = settings.pdfFitMode,
                pdfScrollMode = effectivePdfScrollMode,
                pdfRotation = uiState.pdfRotation,
                palette = palette,
                onToggleRuler = {
                    showMoreToolsSheet = false
                    val next = !settings.readingRulerEnabled
                    viewModel.setReadingRulerEnabled(next)
                    showRulerQuickControls = next
                },
                onToggleAutoScroll = {
                    showMoreToolsSheet = false
                    if (isAutoScrollBarVisible) {
                        isAutoScrolling = false
                        isAutoScrollBarVisible = false
                    } else {
                        isAutoScrollBarVisible = true
                        isAutoScrolling = true
                    }
                },
                onToggleTts = {
                    showMoreToolsSheet = false
                    viewModel.startOrToggleTts()
                },
                onToggleStudyWorkspace = {
                    showMoreToolsSheet = false
                    isStudyWorkspaceOpen = !isStudyWorkspaceOpen
                },
                onOpenBookmarksSheet = {
                    showMoreToolsSheet = false
                    showBookmarksSheet = true
                },
                onOpenGoToPage = {
                    showMoreToolsSheet = false
                    showGoToPageDialog = true
                },
                onOpenSettings = {
                    showMoreToolsSheet = false
                    showReaderSettingsSheet = true
                },
                onOpenPdfSelectCopy = {
                    showMoreToolsSheet = false
                    viewModel.loadPdfPageText(uiState.currentPage)
                    showPdfTextSheet = true
                },
                onOpenPdfThumbnails = {
                    showMoreToolsSheet = false
                    showPdfThumbnailsSheet = true
                },
                onTogglePdfFitMode = {
                    val next = if (settings.pdfFitMode == PdfFitMode.FIT_WIDTH) {
                        PdfFitMode.FIT_PAGE
                    } else {
                        PdfFitMode.FIT_WIDTH
                    }
                    viewModel.setPdfFitMode(next)
                },
                onTogglePdfScrollMode = {
                    viewModel.setPdfScrollMode(cyclePdfScrollMode(effectivePdfScrollMode))
                },
                onRotatePdfClockwise = viewModel::rotatePdfClockwise
            )
        }
    }

    if (showBookmarksSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBookmarksSheet = false },
            sheetState = sheetState,
            containerColor = palette.surface,
            contentColor = palette.textPrimary,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            BookmarksSheetContent(
                bookTitle = uiState.book?.title ?: "Book",
                isEpub = isEpub,
                currentPage = uiState.currentPage,
                currentChapterTitle = viewModel.currentChapterOrPageLabel(),
                bookmarks = bookmarks,
                palette = palette,
                onJumpToBookmark = { bookmark ->
                    showBookmarksSheet = false
                    jumpToPageOrChapter(bookmark.pageIndex, recordInHistory = true)
                },
                onSaveNoteForPage = viewModel::saveNoteForPage,
                onUpdateBookmarkNote = viewModel::updateBookmarkNote,
                onDeleteBookmark = viewModel::deleteBookmark,
                onTurnIntoFlashcard = { bm ->
                    showBookmarksSheet = false
                    pendingFlashcardDraft = buildBookmarkFlashcardDraft(
                        bookmark = bm,
                        isEpub = isEpub,
                        fallbackBookTitle = uiState.book?.title ?: "Reading Note"
                    )
                }
            )
        }
    }

    val createTarget = pendingHighlightTarget
    if (createTarget != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { pendingHighlightTarget = null },
            sheetState = sheetState,
            containerColor = palette.surface,
            contentColor = palette.textPrimary,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            CreateHighlightSheetContent(
                target = createTarget,
                palette = palette,
                onDismiss = { pendingHighlightTarget = null },
                onSave = { startOffset, endOffset, selectedText, color, note ->
                    viewModel.addHighlight(
                        chapterOrPageIndex = createTarget.chapterOrPageIndex,
                        startOffset = startOffset,
                        endOffset = endOffset,
                        selectedText = selectedText,
                        color = color,
                        note = note
                    )
                    pendingHighlightTarget = null
                }
            )
        }
    }

    val activeEditHighlight = editingHighlight
    if (activeEditHighlight != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editingHighlight = null },
            sheetState = sheetState,
            containerColor = palette.surface,
            contentColor = palette.textPrimary,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            EditHighlightSheetContent(
                highlight = activeEditHighlight,
                palette = palette,
                onDismiss = { editingHighlight = null },
                onUpdate = { id, color, note ->
                    viewModel.updateHighlight(id, color, note)
                    editingHighlight = null
                },
                onDelete = { id ->
                    viewModel.deleteHighlight(id)
                    editingHighlight = null
                },
                onTurnIntoFlashcard = { hl ->
                    editingHighlight = null
                    pendingFlashcardDraft = hl.selectedText.trim() to hl.note.trim()
                }
            )
        }
    }

    val flashcardDraft = pendingFlashcardDraft
    if (flashcardDraft != null) {
        val defaultDeck = uiState.book?.title?.ifBlank { "General" } ?: "General"
        FlashcardEditorDialog(
            title = "Create Flashcard",
            initialDeck = defaultDeck,
            initialFront = flashcardDraft.first,
            initialBack = flashcardDraft.second,
            suggestedDecks = listOf(defaultDeck),
            onDismiss = { pendingFlashcardDraft = null },
            onSave = { deckName, front, back ->
                viewModel.createFlashcardFromReader(deckName, front, back)
                pendingFlashcardDraft = null
            }
        )
    }

    if (showReaderSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showReaderSettingsSheet = false },
            sheetState = sheetState,
            containerColor = palette.surface,
            contentColor = palette.textPrimary,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            ReaderSettingsSheetContent(
                bookFormat = uiState.book?.format ?: BookFormat.PDF,
                settings = settings,
                effectivePdfScrollMode = effectivePdfScrollMode,
                isDualPageSupported = isDualPageSupported,
                pdfRotation = uiState.pdfRotation,
                palette = palette,
                onThemeSelected = viewModel::setReadingTheme,
                onFontSizeChange = viewModel::setFontSizeSp,
                onLineSpacingChange = viewModel::setLineSpacingMultiplier,
                onParagraphIndentChange = viewModel::setParagraphIndentDp,
                onMarginChange = viewModel::setHorizontalMarginDp,
                onJustifiedChange = viewModel::setJustifiedAlignment,
                onPdfFitModeChange = viewModel::setPdfFitMode,
                onPdfScrollModeChange = viewModel::setPdfScrollMode,
                onSetPdfRotation = viewModel::setPdfRotation,
                onRotatePdfClockwise = viewModel::rotatePdfClockwise,
                onRememberPdfZoomChange = viewModel::setRememberPdfZoom,
                onKeepScreenOnChange = viewModel::setKeepScreenOn,
                onVolumeKeyPagingChange = viewModel::setVolumeKeyPaging,
                onShakeToSpeakChange = viewModel::setShakeToSpeakEnabled,
                onReadingRulerChange = { enabled ->
                    viewModel.setReadingRulerEnabled(enabled)
                    showRulerQuickControls = enabled
                }
            )
        }
    }
}

@Composable
private fun PdfJumpHistoryPill(
    canGoBack: Boolean,
    canGoForward: Boolean,
    palette: ReadingPalette,
    onJumpBack: () -> Unit,
    onJumpForward: () -> Unit
) {
    Surface(
        color = palette.surface.copy(alpha = 0.94f),
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 4.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            IconButton(
                onClick = onJumpBack,
                enabled = canGoBack,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Jump back",
                    tint = if (canGoBack) palette.accent else palette.textSecondary.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onJumpForward,
                enabled = canGoForward,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Redo,
                    contentDescription = "Jump forward",
                    tint = if (canGoForward) palette.accent else palette.textSecondary.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PdfQuickControlsPill(
    fitMode: PdfFitMode,
    scrollMode: PdfScrollMode,
    rotation: PdfRotation,
    palette: ReadingPalette,
    onToggleFitMode: () -> Unit,
    onToggleScrollMode: () -> Unit,
    onRotateClockwise: () -> Unit
) {
    Surface(
        color = palette.surface.copy(alpha = 0.94f),
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 4.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleFitMode)
                    .padding(horizontal = 7.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.FitScreen,
                    contentDescription = "Fit Mode",
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = fitMode.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleScrollMode)
                    .padding(horizontal = 7.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ViewStream,
                    contentDescription = "Scroll Mode",
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = scrollMode.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onRotateClockwise)
                    .padding(horizontal = 7.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.RotateRight,
                    contentDescription = "Rotate 90° clockwise",
                    tint = if (rotation != PdfRotation.DEG_0) palette.accent else palette.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
                if (rotation != PdfRotation.DEG_0) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = rotation.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderTopBar(
    title: String,
    isEpub: Boolean,
    isBookmarked: Boolean,
    isWorkspaceOpen: Boolean,
    isUltraCompact: Boolean,
    palette: ReadingPalette,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleStudyWorkspace: () -> Unit,
    onOpenToc: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val actionSize = if (isUltraCompact) 34.dp else 38.dp
    Surface(
        color = palette.surface.copy(alpha = 0.95f),
        contentColor = palette.textPrimary,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(if (isUltraCompact) 36.dp else 40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onToggleStudyWorkspace, modifier = Modifier.size(actionSize)) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = "Study Notes",
                    tint = if (isWorkspaceOpen) palette.accent else palette.textPrimary
                )
            }
            IconButton(onClick = onToggleBookmark, modifier = Modifier.size(actionSize)) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (isBookmarked) "Remove bookmark" else "Add bookmark",
                    tint = if (isBookmarked) palette.accent else palette.textPrimary
                )
            }
            if (isEpub) {
                IconButton(onClick = onOpenToc, modifier = Modifier.size(actionSize)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.List,
                        contentDescription = "Table of Contents"
                    )
                }
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(actionSize)) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Reader Settings"
                )
            }
        }
    }
}

@Composable
private fun ThemeQuickBar(
    selectedTheme: ReadingTheme,
    palette: ReadingPalette,
    onSelectTheme: (ReadingTheme) -> Unit
) {
    Surface(
        color = palette.surface.copy(alpha = 0.97f),
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 6.dp
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            ReadingTheme.entries.forEach { theme ->
                val themePalette = theme.toPalette()
                val isSelected = selectedTheme == theme
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) palette.accent.copy(alpha = 0.16f)
                            else androidx.compose.ui.graphics.Color.Transparent
                        )
                        .clickable { onSelectTheme(theme) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(themePalette.background)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) palette.accent else themePalette.divider,
                                shape = CircleShape
                            )
                    ) {
                        Text(
                            text = "Aa",
                            style = MaterialTheme.typography.labelMedium,
                            color = themePalette.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = theme.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) palette.accent else palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderBottomBar(
    currentPage: Int,
    totalPages: Int,
    progressPercent: Float,
    isPdf: Boolean,
    isEpub: Boolean,
    chapterTitle: String?,
    isTtsActive: Boolean,
    isPdfAnnotating: Boolean,
    isUltraCompact: Boolean,
    palette: ReadingPalette,
    onScrubToPage: (Int) -> Unit,
    onOpenGoToPage: () -> Unit,
    onOpenPdfThumbnails: () -> Unit,
    onOpenPdfSelectCopy: () -> Unit,
    onTogglePdfAnnotate: () -> Unit,
    onOpenEpubToc: () -> Unit,
    onOpenBookmarksSheet: () -> Unit,
    onToggleThemePicker: () -> Unit,
    onToggleTts: () -> Unit,
    onOpenMoreTools: () -> Unit
) {
    val safeTotal = totalPages.coerceAtLeast(1)
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember(currentPage) { mutableFloatStateOf(currentPage.toFloat()) }

    val displayPage = if (isScrubbing) scrubValue.roundToInt().coerceIn(0, safeTotal - 1) else currentPage
    val unit = if (isEpub) "Chapter" else "Page"

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(
                horizontal = if (isUltraCompact) 8.dp else 12.dp,
                vertical = 10.dp
            )
    ) {
        Surface(
            color = palette.surface.copy(alpha = 0.97f),
            contentColor = palette.textPrimary,
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 4.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = palette.divider.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(24.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isUltraCompact) 12.dp else 16.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenGoToPage)
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = "$unit ${displayPage + 1} of $safeTotal · ${
                                ReadingProgressCalculator.formatPercent(progressPercent)
                            }",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!chapterTitle.isNullOrBlank()) {
                            Text(
                                text = chapterTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenGoToPage,
                        color = palette.background,
                        contentColor = palette.accent,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FindInPage,
                                contentDescription = "Go to Page",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Jump",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (safeTotal > 1) {
                    Slider(
                        value = if (isScrubbing) scrubValue else currentPage.toFloat(),
                        onValueChange = { value ->
                            isScrubbing = true
                            scrubValue = value
                        },
                        onValueChangeFinished = {
                            val target = scrubValue.roundToInt().coerceIn(0, safeTotal - 1)
                            isScrubbing = false
                            onScrubToPage(target)
                        },
                        valueRange = 0f..(safeTotal - 1).toFloat(),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isPdf) {
                        DockActionItem(
                            icon = Icons.Outlined.ContentCopy,
                            label = "Text",
                            active = false,
                            palette = palette,
                            onClick = onOpenPdfSelectCopy,
                            modifier = Modifier.weight(1f)
                        )
                        DockActionItem(
                            icon = Icons.Outlined.Edit,
                            label = "Draw",
                            active = isPdfAnnotating,
                            palette = palette,
                            onClick = onTogglePdfAnnotate,
                            modifier = Modifier.weight(1f)
                        )
                        DockActionItem(
                            icon = Icons.Outlined.GridView,
                            label = "Pages",
                            active = false,
                            palette = palette,
                            onClick = onOpenPdfThumbnails,
                            modifier = Modifier.weight(1f)
                        )
                        DockActionItem(
                            icon = Icons.Outlined.Palette,
                            label = "Theme",
                            active = false,
                            palette = palette,
                            onClick = onToggleThemePicker,
                            modifier = Modifier.weight(1f)
                        )
                        DockActionItem(
                            icon = Icons.Outlined.Apps,
                            label = "Tools",
                            active = false,
                            palette = palette,
                            onClick = onOpenMoreTools,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        if (isEpub) {
                            DockActionItem(
                                icon = Icons.AutoMirrored.Outlined.List,
                                label = "Chapters",
                                active = false,
                                palette = palette,
                                onClick = onOpenEpubToc,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            DockActionItem(
                                icon = Icons.Outlined.FindInPage,
                                label = "Go To",
                                active = false,
                                palette = palette,
                                onClick = onOpenGoToPage,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        DockActionItem(
                            icon = Icons.Outlined.RecordVoiceOver,
                            label = "Speak",
                            active = isTtsActive,
                            palette = palette,
                            onClick = onToggleTts,
                            modifier = Modifier.weight(1f)
                        )
                        DockActionItem(
                            icon = Icons.Outlined.Bookmarks,
                            label = "Notes",
                            active = false,
                            palette = palette,
                            onClick = onOpenBookmarksSheet,
                            modifier = Modifier.weight(1f)
                        )
                        DockActionItem(
                            icon = Icons.Outlined.Palette,
                            label = "Theme",
                            active = false,
                            palette = palette,
                            onClick = onToggleThemePicker,
                            modifier = Modifier.weight(1f)
                        )
                        DockActionItem(
                            icon = Icons.Outlined.Apps,
                            label = "Tools",
                            active = false,
                            palette = palette,
                            onClick = onOpenMoreTools,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    palette: ReadingPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (active) palette.accent else palette.textPrimary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (active) palette.accent.copy(alpha = 0.14f)
                else androidx.compose.ui.graphics.Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) palette.accent else palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReaderMoreToolsSheetContent(
    isPdf: Boolean,
    isEpub: Boolean,
    isRulerActive: Boolean,
    isAutoScrollActive: Boolean,
    isTtsActive: Boolean,
    isWorkspaceOpen: Boolean,
    bookmarkCount: Int,
    pdfFitMode: PdfFitMode,
    pdfScrollMode: PdfScrollMode,
    pdfRotation: PdfRotation,
    palette: ReadingPalette,
    onToggleRuler: () -> Unit,
    onToggleAutoScroll: () -> Unit,
    onToggleTts: () -> Unit,
    onToggleStudyWorkspace: () -> Unit,
    onOpenBookmarksSheet: () -> Unit,
    onOpenGoToPage: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPdfSelectCopy: () -> Unit,
    onOpenPdfThumbnails: () -> Unit,
    onTogglePdfFitMode: () -> Unit,
    onTogglePdfScrollMode: () -> Unit,
    onRotatePdfClockwise: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Reader Tools",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (isPdf) {
            Text(
                text = "PDF Tools & Layout",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ToolActionTile(
                    icon = Icons.Outlined.ContentCopy,
                    title = "Select & Copy Text",
                    subtitle = "Extract or mark excerpt",
                    active = false,
                    palette = palette,
                    onClick = onOpenPdfSelectCopy,
                    modifier = Modifier.weight(1f)
                )
                ToolActionTile(
                    icon = Icons.Outlined.GridView,
                    title = "Page Thumbnails",
                    subtitle = "Grid & jump history",
                    active = false,
                    palette = palette,
                    onClick = onOpenPdfThumbnails,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ToolActionTile(
                    icon = Icons.Outlined.FitScreen,
                    title = pdfFitMode.label,
                    subtitle = "Tap to switch fit",
                    active = true,
                    palette = palette,
                    onClick = onTogglePdfFitMode,
                    modifier = Modifier.weight(1f)
                )
                ToolActionTile(
                    icon = Icons.Outlined.ViewStream,
                    title = pdfScrollMode.shortLabel,
                    subtitle = when (pdfScrollMode) {
                        PdfScrollMode.CONTINUOUS -> "Vertical stream"
                        PdfScrollMode.SINGLE_PAGE -> "Single pager"
                        PdfScrollMode.DUAL_PAGE -> "2-page spread"
                    },
                    active = true,
                    palette = palette,
                    onClick = onTogglePdfScrollMode,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ToolActionTile(
                    icon = Icons.AutoMirrored.Outlined.RotateRight,
                    title = "Rotate Page",
                    subtitle = "Current: ${pdfRotation.label}",
                    active = pdfRotation != PdfRotation.DEG_0,
                    palette = palette,
                    onClick = onRotatePdfClockwise,
                    modifier = Modifier.weight(1f)
                )
                ToolActionTile(
                    icon = Icons.Outlined.FindInPage,
                    title = "Go to Page",
                    subtitle = "Jump directly",
                    active = false,
                    palette = palette,
                    onClick = onOpenGoToPage,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(
            text = "Focus, Audio & Study",
            style = MaterialTheme.typography.labelLarge,
            color = palette.textSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ToolActionTile(
                icon = Icons.Outlined.CenterFocusStrong,
                title = "Reading Ruler",
                subtitle = if (isRulerActive) "Active" else "Focus guide",
                active = isRulerActive,
                palette = palette,
                onClick = onToggleRuler,
                modifier = Modifier.weight(1f)
            )
            ToolActionTile(
                icon = Icons.Outlined.PlayCircle,
                title = "Auto-Scroll",
                subtitle = if (isAutoScrollActive) "Open" else "Hands-free scroll",
                active = isAutoScrollActive,
                palette = palette,
                onClick = onToggleAutoScroll,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ToolActionTile(
                icon = Icons.Outlined.EditNote,
                title = "Study Workspace",
                subtitle = if (isWorkspaceOpen) "Panel open" else "Side/quick notes",
                active = isWorkspaceOpen,
                palette = palette,
                onClick = onToggleStudyWorkspace,
                modifier = Modifier.weight(1f)
            )
            ToolActionTile(
                icon = Icons.Outlined.Bookmarks,
                title = "Bookmarks ($bookmarkCount)",
                subtitle = "All saved notes",
                active = false,
                palette = palette,
                onClick = onOpenBookmarksSheet,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ToolActionTile(
                icon = Icons.Outlined.RecordVoiceOver,
                title = "Read Aloud (TTS)",
                subtitle = if (isTtsActive) "Playing" else "Voice reader",
                active = isTtsActive,
                palette = palette,
                onClick = onToggleTts,
                modifier = Modifier.weight(1f)
            )
            ToolActionTile(
                icon = Icons.Outlined.Tune,
                title = "Reader Settings",
                subtitle = if (isEpub) "Typography & Pro" else "PDF & Pro controls",
                active = false,
                palette = palette,
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ToolActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    palette: ReadingPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (active) palette.accent.copy(alpha = 0.14f) else palette.background,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(
            width = 1.dp,
            color = if (active) palette.accent.copy(alpha = 0.5f) else palette.divider.copy(alpha = 0.4f),
            shape = RoundedCornerShape(16.dp)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) palette.accent else palette.textPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TtsMiniPlayer(
    ttsState: TtsUiState,
    palette: ReadingPalette,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onSpeedChange: (Float) -> Unit
) {
    val isPlaying = ttsState.playbackState == TtsPlaybackState.PLAYING
    val partNumber = (ttsState.currentChunkIndex + 1).coerceAtLeast(1)
    val totalParts = ttsState.totalChunks.coerceAtLeast(1)

    Surface(
        color = palette.surface.copy(alpha = 0.96f),
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 8.dp,
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause TTS" else "Resume TTS",
                        tint = palette.accent
                    )
                }
                IconButton(onClick = onStop, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = "Stop TTS",
                        tint = palette.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Read Aloud · $partNumber/$totalParts",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${String.format(java.util.Locale.US, "%.2f", ttsState.speechRate)}x",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
            }
            Slider(
                value = ttsState.speechRate.coerceIn(0.75f, 2.0f),
                onValueChange = onSpeedChange,
                valueRange = 0.75f..2.0f,
                steps = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            )
        }
    }
}

@Composable
private fun AutoScrollFloatingControl(
    isPlaying: Boolean,
    speed: Float,
    palette: ReadingPalette,
    onTogglePlay: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = palette.surface.copy(alpha = 0.96f),
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 8.dp,
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            IconButton(onClick = onTogglePlay) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pause auto-scroll" else "Play auto-scroll",
                    tint = palette.accent
                )
            }
            Text(
                text = "Slow",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
            Slider(
                value = speed.coerceIn(0.05f, 1.0f),
                onValueChange = onSpeedChange,
                valueRange = 0.05f..1.0f,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )
            Text(
                text = "Fast",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close auto-scroll",
                    tint = palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun BrightnessHud(
    brightness: Float,
    palette: ReadingPalette
) {
    val percent = (brightness.coerceIn(0.02f, 1f) * 100f).roundToInt()
    Surface(
        color = palette.surface.copy(alpha = 0.92f),
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 8.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(150.dp)
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Brightness6,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Brightness $percent%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { brightness.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun EpubTocDrawerSheet(
    title: String,
    tocItems: List<com.readawake.reader.engine.epub.EpubTocItem>,
    currentChapterIndex: Int,
    palette: ReadingPalette,
    onSelectChapter: (Int) -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = palette.surface,
        drawerContentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(300.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Table of Contents",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(color = palette.divider)
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(tocItems) { item ->
                    val selected = item.chapterIndex == currentChapterIndex
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = item.title,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) palette.accent else palette.textPrimary,
                                modifier = Modifier.padding(start = (item.depth.coerceAtMost(3) * 14).dp)
                            )
                        },
                        selected = selected,
                        onClick = { onSelectChapter(item.chapterIndex) },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GoToPageDialog(
    currentPage: Int,
    totalPages: Int,
    isEpub: Boolean,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit
) {
    val label = if (isEpub) "Chapter" else "Page"
    var input by remember { mutableStateOf((currentPage + 1).toString()) }
    val parsed = input.trim().toIntOrNull()
    val isValid = parsed != null && parsed in 1..totalPages.coerceAtLeast(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Go to $label") },
        text = {
            Column {
                Text("Enter a $label number between 1 and ${totalPages.coerceAtLeast(1)}.")
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { text ->
                        if (text.all { it.isDigit() }) {
                            input = text
                        }
                    },
                    label = { Text("$label number") },
                    singleLine = true,
                    isError = input.isNotEmpty() && !isValid,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Go
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            if (isValid) {
                                onJump(parsed - 1)
                            }
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = isValid,
                onClick = {
                    if (isValid) {
                        onJump(parsed - 1)
                    }
                }
            ) {
                Text("Jump")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ReaderSettingsSheetContent(
    bookFormat: BookFormat,
    settings: ReaderSettings,
    effectivePdfScrollMode: PdfScrollMode,
    isDualPageSupported: Boolean,
    pdfRotation: PdfRotation,
    palette: ReadingPalette,
    onThemeSelected: (ReadingTheme) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onParagraphIndentChange: (Float) -> Unit,
    onMarginChange: (Float) -> Unit,
    onJustifiedChange: (Boolean) -> Unit,
    onPdfFitModeChange: (PdfFitMode) -> Unit,
    onPdfScrollModeChange: (PdfScrollMode) -> Unit,
    onSetPdfRotation: (PdfRotation) -> Unit,
    onRotatePdfClockwise: () -> Unit,
    onRememberPdfZoomChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onVolumeKeyPagingChange: (Boolean) -> Unit,
    onShakeToSpeakChange: (Boolean) -> Unit,
    onReadingRulerChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Reader Settings",
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary
        )
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Reading Theme",
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ReadingTheme.entries.forEach { theme ->
                val themePalette = theme.toPalette()
                val selected = settings.defaultReadingTheme == theme
                Surface(
                    onClick = { onThemeSelected(theme) },
                    color = themePalette.background,
                    contentColor = themePalette.textPrimary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) palette.accent else themePalette.divider,
                            shape = RoundedCornerShape(12.dp)
                        )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = "Aa",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = theme.shortLabel,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        if (bookFormat == BookFormat.EPUB || bookFormat == BookFormat.TXT) {
            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = palette.divider)
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Typography",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            SliderSettingRow(
                label = "Font Size",
                valueText = "${settings.fontSizeSp.roundToInt()} sp",
                value = settings.fontSizeSp,
                range = 12f..32f,
                palette = palette,
                onValueChange = onFontSizeChange
            )

            SliderSettingRow(
                label = "Line Spacing",
                valueText = "${String.format(java.util.Locale.US, "%.2f", settings.lineSpacingMultiplier)}x",
                value = settings.lineSpacingMultiplier,
                range = 1.1f..2.2f,
                palette = palette,
                onValueChange = onLineSpacingChange
            )

            if (bookFormat == BookFormat.TXT) {
                SliderSettingRow(
                    label = "Paragraph Indent",
                    valueText = "${settings.paragraphIndentDp.roundToInt()} dp",
                    value = settings.paragraphIndentDp,
                    range = 0f..36f,
                    palette = palette,
                    onValueChange = onParagraphIndentChange
                )
            }

            SliderSettingRow(
                label = "Side Margins",
                valueText = "${settings.horizontalMarginDp.roundToInt()} dp",
                value = settings.horizontalMarginDp,
                range = 8f..40f,
                palette = palette,
                onValueChange = onMarginChange
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onJustifiedChange(!settings.justifiedAlignment) }
                    .padding(vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.FormatAlignLeft,
                    contentDescription = null,
                    tint = palette.textSecondary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Justified Alignment",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = settings.justifiedAlignment,
                    onCheckedChange = onJustifiedChange
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tip: Long-press any paragraph to highlight & add a note, or tap an existing highlight to edit.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        } else {
            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = palette.divider)
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "PDF View & Navigation",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Fit Mode",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PdfFitMode.entries.forEach { mode ->
                    val selected = settings.pdfFitMode == mode
                    Surface(
                        onClick = { onPdfFitModeChange(mode) },
                        color = if (selected) palette.accent.copy(alpha = 0.16f) else palette.background,
                        contentColor = if (selected) palette.accent else palette.textPrimary,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.accent else palette.divider,
                                shape = RoundedCornerShape(10.dp)
                            )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Scroll Mode",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            val visibleScrollModes = remember(isDualPageSupported) {
                if (isDualPageSupported) {
                    PdfScrollMode.entries
                } else {
                    listOf(PdfScrollMode.CONTINUOUS, PdfScrollMode.SINGLE_PAGE)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                visibleScrollModes.forEach { mode ->
                    val selected = effectivePdfScrollMode == mode
                    Surface(
                        onClick = { onPdfScrollModeChange(mode) },
                        color = if (selected) palette.accent.copy(alpha = 0.16f) else palette.background,
                        contentColor = if (selected) palette.accent else palette.textPrimary,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.accent else palette.divider,
                                shape = RoundedCornerShape(10.dp)
                            )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = when (mode) {
                                    PdfScrollMode.CONTINUOUS -> "Continuous"
                                    PdfScrollMode.SINGLE_PAGE -> "Single Page"
                                    PdfScrollMode.DUAL_PAGE -> "2-Page Spread"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Rotate Page",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary
                )
                TextButton(onClick = onRotatePdfClockwise) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.RotateRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rotate 90° CW")
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PdfRotation.entries.forEach { rot ->
                    val selected = pdfRotation == rot
                    Surface(
                        onClick = { onSetPdfRotation(rot) },
                        color = if (selected) palette.accent.copy(alpha = 0.16f) else palette.background,
                        contentColor = if (selected) palette.accent else palette.textPrimary,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.accent else palette.divider,
                                shape = RoundedCornerShape(10.dp)
                            )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = rot.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            ReaderSheetSwitchRow(
                title = "Remember Zoom",
                subtitle = "Restore last pinch-to-zoom scale per book",
                checked = settings.rememberPdfZoom,
                palette = palette,
                onCheckedChange = onRememberPdfZoomChange
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tip: Pinch or double-tap to zoom (1x–4x). Annotations automatically align with rotated pages.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = palette.divider)
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Pro Study & Controls",
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))

        ReaderSheetSwitchRow(
            title = "Keep Screen On",
            subtitle = "Prevent display from sleeping while reading",
            checked = settings.keepScreenOn,
            palette = palette,
            onCheckedChange = onKeepScreenOnChange
        )

        ReaderSheetSwitchRow(
            title = "Volume Key Paging",
            subtitle = "Turn pages or scroll with volume buttons",
            checked = settings.volumeKeyPaging,
            palette = palette,
            onCheckedChange = onVolumeKeyPagingChange
        )

        ReaderSheetSwitchRow(
            title = "Shake to Speak",
            subtitle = "Shake device to start or stop Text-to-Speech",
            checked = settings.shakeToSpeakEnabled,
            palette = palette,
            onCheckedChange = onShakeToSpeakChange
        )

        ReaderSheetSwitchRow(
            title = "Reading Ruler",
            subtitle = "Focus reading overlay (Focus Strip, Underline, Top Dimmer)",
            checked = settings.readingRulerEnabled,
            palette = palette,
            onCheckedChange = onReadingRulerChange
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ReaderSheetSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    palette: ReadingPalette,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SliderSettingRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    palette: ReadingPalette,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.accent
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun readCurrentScreenBrightness(activity: Activity?): Float {
    val windowBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
    if (windowBrightness in 0.01f..1.0f) {
        return windowBrightness
    }
    return runCatching {
        val sys = Settings.System.getInt(
            activity?.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
            128
        )
        (sys / 255f).coerceIn(0.05f, 1.0f)
    }.getOrDefault(0.5f)
}

private fun buildBookmarkFlashcardDraft(
    bookmark: BookmarkEntity,
    isEpub: Boolean,
    fallbackBookTitle: String
): Pair<String, String> {
    val unitLabel = if (isEpub) "Chapter ${bookmark.pageIndex + 1}" else "Page ${bookmark.pageIndex + 1}"
    val titlePrefix = bookmark.chapterTitle.ifBlank { fallbackBookTitle }
    val front = if (bookmark.note.isNotBlank()) {
        "$titlePrefix ($unitLabel)"
    } else {
        "Key concept: $titlePrefix ($unitLabel)"
    }
    return front to bookmark.note.trim()
}
