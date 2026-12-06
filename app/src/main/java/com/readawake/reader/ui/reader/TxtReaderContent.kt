package com.readawake.reader.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.readawake.reader.data.local.HighlightEntity
import com.readawake.reader.data.preferences.ReaderSettings
import com.readawake.reader.domain.HighlightAnchorHelper
import com.readawake.reader.domain.LocalAdaptiveLayoutSpec
import com.readawake.reader.engine.txt.TxtBook
import com.readawake.reader.ui.theme.ReadingPalette
import com.readawake.reader.ui.theme.toBackgroundColor
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun TxtReaderContent(
    txtBook: TxtBook,
    listState: LazyListState,
    settings: ReaderSettings,
    palette: ReadingPalette,
    bookHighlights: List<HighlightEntity>,
    onToggleControls: () -> Unit,
    onRequestCreateHighlight: (HighlightCreationTarget) -> Unit,
    onClickExistingHighlight: (HighlightEntity) -> Unit,
    onPositionChanged: (pageIndex: Int, scrollIndex: Int, scrollOffset: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val indentSp = with(density) { settings.paragraphIndentDp.dp.toSp() }
    val fontSize = settings.fontSizeSp.sp
    val lineHeight = (settings.fontSizeSp * settings.lineSpacingMultiplier).sp
    val textAlign = if (settings.justifiedAlignment) TextAlign.Justify else TextAlign.Start
    val marginDp = settings.horizontalMarginDp.dp
    val statusTopInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val layoutSpec = LocalAdaptiveLayoutSpec.current
    val lineWidthModifier = if (layoutSpec.readerMaxLineWidthDp < Int.MAX_VALUE) {
        Modifier
            .widthIn(max = layoutSpec.readerMaxLineWidthDp.dp)
            .fillMaxWidth()
    } else {
        Modifier.fillMaxWidth()
    }

    val paragraphBlockRanges = remember(txtBook) {
        val map = HashMap<Int, IntRange>(txtBook.paragraphs.size)
        val byPage = txtBook.paragraphs.groupBy { it.pageIndex }
        for ((_, pageParas) in byPage) {
            val ranges = HighlightAnchorHelper.computeBlockRanges(pageParas.map { it.text })
            pageParas.forEachIndexed { idx, para ->
                map[para.index] = ranges[idx]
            }
        }
        map
    }

    val highlightsByPage = remember(bookHighlights) {
        bookHighlights.groupBy { it.chapterOrPageIndex }
    }

    LaunchedEffect(listState, txtBook) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }
            .distinctUntilChanged()
            .collect { (firstItemIdx, firstItemOffset) ->
                val para = txtBook.paragraphs.getOrNull(
                    firstItemIdx.coerceIn(0, (txtBook.paragraphs.size - 1).coerceAtLeast(0))
                )
                val pageIdx = para?.pageIndex ?: 0
                onPositionChanged(pageIdx, firstItemIdx, firstItemOffset)
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onToggleControls() })
            }
    ) {
        if (txtBook.paragraphs.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "This text file is empty.",
                    color = palette.textSecondary
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = marginDp,
                    end = marginDp,
                    top = statusTopInset + 72.dp,
                    bottom = navBottomInset + 104.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = txtBook.paragraphs,
                    key = { it.index }
                ) { paragraph ->
                    val pageHighlights = highlightsByPage[paragraph.pageIndex].orEmpty()
                    val blockRange = paragraphBlockRanges[paragraph.index]
                        ?: (0 until paragraph.text.length)
                    val spans = remember(blockRange, pageHighlights) {
                        HighlightAnchorHelper.sliceHighlightsForBlock(blockRange, pageHighlights)
                    }
                    val annotated = remember(paragraph.text, spans, palette.isDark) {
                        buildAnnotatedString {
                            append(paragraph.text)
                            val len = paragraph.text.length
                            for (span in spans) {
                                val s = span.localStart.coerceIn(0, len)
                                val e = span.localEnd.coerceIn(s, len)
                                if (s < e) {
                                    addStyle(
                                        style = SpanStyle(
                                            background = span.highlight.colorKey.toBackgroundColor(palette.isDark)
                                        ),
                                        start = s,
                                        end = e
                                    )
                                }
                            }
                        }
                    }

                    HighlightableReaderText(
                        text = annotated,
                        style = TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontSize = fontSize,
                            lineHeight = lineHeight,
                            textAlign = textAlign,
                            textIndent = TextIndent(firstLine = indentSp),
                            color = palette.textPrimary
                        ),
                        spans = spans,
                        onToggleControls = onToggleControls,
                        onClickHighlight = onClickExistingHighlight,
                        onLongPressBlock = {
                            if (paragraph.text.isNotBlank()) {
                                onRequestCreateHighlight(
                                    HighlightCreationTarget(
                                        chapterOrPageIndex = paragraph.pageIndex,
                                        blockRange = blockRange,
                                        blockText = paragraph.text
                                    )
                                )
                            }
                        },
                        modifier = lineWidthModifier
                    )
                }
            }
        }
    }
}