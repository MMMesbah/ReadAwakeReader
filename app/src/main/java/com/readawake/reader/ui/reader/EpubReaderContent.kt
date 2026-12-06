package com.readawake.reader.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.readawake.reader.data.local.HighlightEntity
import com.readawake.reader.data.preferences.ReaderSettings
import com.readawake.reader.domain.BlockHighlightSpan
import com.readawake.reader.domain.HighlightAnchorHelper
import com.readawake.reader.domain.LocalAdaptiveLayoutSpec
import com.readawake.reader.engine.epub.EpubBlock
import com.readawake.reader.engine.epub.EpubBook
import com.readawake.reader.engine.epub.EpubInlineRun
import com.readawake.reader.ui.theme.ReadingPalette
import com.readawake.reader.ui.theme.toBackgroundColor
import kotlin.math.max
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun EpubReaderContent(
    epubBook: EpubBook,
    currentChapterIndex: Int,
    listState: LazyListState,
    settings: ReaderSettings,
    palette: ReadingPalette,
    chapterHighlights: List<HighlightEntity>,
    onToggleControls: () -> Unit,
    onSelectChapter: (Int) -> Unit,
    onRequestCreateHighlight: (HighlightCreationTarget) -> Unit,
    onClickExistingHighlight: (HighlightEntity) -> Unit,
    onPositionChanged: (chapterIndex: Int, scrollIndex: Int, scrollOffset: Int, withinFraction: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val chapters = epubBook.chapters
    val safeChapterIndex = currentChapterIndex.coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
    val chapter = chapters.getOrNull(safeChapterIndex)

    val blockTexts = remember(chapter) {
        chapter?.blocks?.map { it.plainText() }.orEmpty()
    }
    val blockRanges = remember(blockTexts) {
        HighlightAnchorHelper.computeBlockRanges(blockTexts)
    }
    val estimatedMinutes = remember(blockTexts) {
        val totalWords = blockTexts.sumOf { text ->
            text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        }
        max(1, (totalWords + 199) / 200)
    }

    LaunchedEffect(listState, safeChapterIndex, chapter) {
        if (chapter == null) return@LaunchedEffect
        snapshotFlow {
            val firstIdx = listState.firstVisibleItemIndex
            val firstOffset = listState.firstVisibleItemScrollOffset
            val canScrollForward = listState.canScrollForward
            val totalItems = listState.layoutInfo.totalItemsCount.coerceAtLeast(1)
            val fraction = when {
                !canScrollForward && (firstIdx > 0 || firstOffset > 0 || totalItems <= 2) -> 1f
                totalItems <= 1 -> 0f
                else -> (firstIdx.toFloat() / (totalItems - 1).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            }
            Triple(firstIdx, firstOffset, fraction)
        }
            .distinctUntilChanged()
            .collect { (scrollIdx, scrollOff, fraction) ->
                onPositionChanged(safeChapterIndex, scrollIdx, scrollOff, fraction)
            }
    }

    val bodyFontSize = settings.fontSizeSp.sp
    val bodyLineHeight = (settings.fontSizeSp * settings.lineSpacingMultiplier).sp
    val bodyAlign = if (settings.justifiedAlignment) TextAlign.Justify else TextAlign.Start
    val marginDp = settings.horizontalMarginDp.dp
    val statusTopInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onToggleControls() })
            }
    ) {
        if (chapter == null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text("No readable chapters found.", color = palette.textSecondary)
            }
        } else {
            val layoutSpec = LocalAdaptiveLayoutSpec.current
            val lineWidthModifier = if (layoutSpec.readerMaxLineWidthDp < Int.MAX_VALUE) {
                Modifier
                    .widthIn(max = layoutSpec.readerMaxLineWidthDp.dp)
                    .fillMaxWidth()
            } else {
                Modifier.fillMaxWidth()
            }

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
                item(key = "chapter_header_${chapter.index}") {
                    Column(modifier = lineWidthModifier) {
                        Text(
                            text = "CHAPTER ${chapter.index + 1} OF ${chapters.size} · ~$estimatedMinutes MIN READ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.9.sp,
                            color = palette.accent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = chapter.title,
                            fontSize = (settings.fontSizeSp * 1.45f).sp,
                            lineHeight = (settings.fontSizeSp * 1.45f * 1.25f).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = palette.divider)
                    }
                }

                itemsIndexed(
                    items = chapter.blocks,
                    key = { idx, _ -> "blk_${chapter.index}_$idx" }
                ) { idx, block ->
                    val blockRange = blockRanges.getOrElse(idx) { IntRange.EMPTY }
                    val blockText = blockTexts.getOrElse(idx) { "" }
                    val blockSpans = remember(blockRange, chapterHighlights) {
                        HighlightAnchorHelper.sliceHighlightsForBlock(blockRange, chapterHighlights)
                    }

                    Box(modifier = lineWidthModifier) {
                        when (block) {
                            is EpubBlock.Heading -> {
                                val scale = when (block.level) {
                                    1 -> 1.45f
                                    2 -> 1.28f
                                    3 -> 1.15f
                                    else -> 1.06f
                                }
                                val annotated = remember(block.runs, blockSpans, palette) {
                                    block.runs.toHighlightedAnnotatedString(blockSpans, palette)
                                }
                                HighlightableReaderText(
                                    text = annotated,
                                    style = TextStyle(
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = (settings.fontSizeSp * scale).sp,
                                        lineHeight = (settings.fontSizeSp * scale * 1.25f).sp,
                                        color = palette.textPrimary
                                    ),
                                    spans = blockSpans,
                                    onToggleControls = onToggleControls,
                                    onClickHighlight = onClickExistingHighlight,
                                    onLongPressBlock = {
                                        if (blockText.isNotBlank()) {
                                            onRequestCreateHighlight(
                                                HighlightCreationTarget(safeChapterIndex, blockRange, blockText)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 2.dp)
                                )
                            }
                            is EpubBlock.Paragraph -> {
                                val annotated = remember(block.runs, blockSpans, palette) {
                                    block.runs.toHighlightedAnnotatedString(blockSpans, palette)
                                }
                                HighlightableReaderText(
                                    text = annotated,
                                    style = TextStyle(
                                        fontFamily = FontFamily.Serif,
                                        fontSize = bodyFontSize,
                                        lineHeight = bodyLineHeight,
                                        textAlign = bodyAlign,
                                        color = palette.textPrimary
                                    ),
                                    spans = blockSpans,
                                    onToggleControls = onToggleControls,
                                    onClickHighlight = onClickExistingHighlight,
                                    onLongPressBlock = {
                                        if (blockText.isNotBlank()) {
                                            onRequestCreateHighlight(
                                                HighlightCreationTarget(safeChapterIndex, blockRange, blockText)
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            is EpubBlock.Quote -> {
                                val annotated = remember(block.runs, blockSpans, palette) {
                                    block.runs.toHighlightedAnnotatedString(blockSpans, palette)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .padding(vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .fillMaxHeight()
                                            .background(palette.accent, RoundedCornerShape(2.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    HighlightableReaderText(
                                        text = annotated,
                                        style = TextStyle(
                                            fontFamily = FontFamily.Serif,
                                            fontStyle = FontStyle.Italic,
                                            fontSize = bodyFontSize,
                                            lineHeight = bodyLineHeight,
                                            textAlign = bodyAlign,
                                            color = palette.textSecondary
                                        ),
                                        spans = blockSpans,
                                        onToggleControls = onToggleControls,
                                        onClickHighlight = onClickExistingHighlight,
                                        onLongPressBlock = {
                                            if (blockText.isNotBlank()) {
                                                onRequestCreateHighlight(
                                                    HighlightCreationTarget(safeChapterIndex, blockRange, blockText)
                                                )
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            is EpubBlock.ListItem -> {
                                val annotated = remember(block.runs, blockSpans, palette) {
                                    block.runs.toHighlightedAnnotatedString(blockSpans, palette)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp)
                                ) {
                                    Text(
                                        text = block.bullet,
                                        style = TextStyle(
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = bodyFontSize,
                                            lineHeight = bodyLineHeight,
                                            color = palette.accent
                                        ),
                                        modifier = Modifier.width(24.dp)
                                    )
                                    HighlightableReaderText(
                                        text = annotated,
                                        style = TextStyle(
                                            fontFamily = FontFamily.Serif,
                                            fontSize = bodyFontSize,
                                            lineHeight = bodyLineHeight,
                                            textAlign = bodyAlign,
                                            color = palette.textPrimary
                                        ),
                                        spans = blockSpans,
                                        onToggleControls = onToggleControls,
                                        onClickHighlight = onClickExistingHighlight,
                                        onLongPressBlock = {
                                            if (blockText.isNotBlank()) {
                                                onRequestCreateHighlight(
                                                    HighlightCreationTarget(safeChapterIndex, blockRange, blockText)
                                                )
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            EpubBlock.Divider -> {
                                HorizontalDivider(
                                    color = palette.divider,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                item(key = "chapter_footer_${chapter.index}") {
                    Column(modifier = lineWidthModifier) {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = palette.divider)
                        Spacer(modifier = Modifier.height(16.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (safeChapterIndex > 0) {
                                OutlinedButton(
                                    onClick = { onSelectChapter(safeChapterIndex - 1) },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = palette.accent
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Previous",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(1.dp))
                            }

                            if (safeChapterIndex < chapters.size - 1) {
                                OutlinedButton(
                                    onClick = { onSelectChapter(safeChapterIndex + 1) },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = palette.accent
                                    )
                                ) {
                                    Text(
                                        text = "Next Chapter",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HighlightableReaderText(
    text: AnnotatedString,
    style: TextStyle,
    spans: List<BlockHighlightSpan>,
    onToggleControls: () -> Unit,
    onClickHighlight: (HighlightEntity) -> Unit,
    onLongPressBlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val haptic = LocalHapticFeedback.current

    Text(
        text = text,
        style = style,
        onTextLayout = { layoutResult = it },
        modifier = modifier.pointerInput(spans, onClickHighlight, onLongPressBlock, onToggleControls) {
            detectTapGestures(
                onTap = { pos ->
                    val layout = layoutResult
                    val hit = if (layout != null && spans.isNotEmpty()) {
                        val charOffset = layout.getOffsetForPosition(pos)
                        HighlightAnchorHelper.findHighlightAtOffset(spans, charOffset)
                    } else {
                        null
                    }
                    if (hit != null) {
                        onClickHighlight(hit)
                    } else {
                        onToggleControls()
                    }
                },
                onLongPress = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPressBlock()
                }
            )
        }
    )
}

private fun EpubBlock.plainText(): String = when (this) {
    is EpubBlock.Heading -> runs.joinToString("") { it.text }
    is EpubBlock.Paragraph -> runs.joinToString("") { it.text }
    is EpubBlock.Quote -> runs.joinToString("") { it.text }
    is EpubBlock.ListItem -> runs.joinToString("") { it.text }
    EpubBlock.Divider -> ""
}

private fun List<EpubInlineRun>.toHighlightedAnnotatedString(
    spans: List<BlockHighlightSpan>,
    palette: ReadingPalette
): AnnotatedString {
    return buildAnnotatedString {
        for (run in this@toHighlightedAnnotatedString) {
            val style = SpanStyle(
                fontWeight = if (run.bold) FontWeight.Bold else null,
                fontStyle = if (run.italic) FontStyle.Italic else null,
                textDecoration = if (run.underline) TextDecoration.Underline else null,
                fontFamily = if (run.monospace) FontFamily.Monospace else null,
                background = if (run.monospace) palette.surface else Color.Unspecified
            )
            pushStyle(style)
            append(run.text)
            pop()
        }
        val totalLen = length
        for (span in spans) {
            val s = span.localStart.coerceIn(0, totalLen)
            val e = span.localEnd.coerceIn(s, totalLen)
            if (s < e) {
                addStyle(
                    style = SpanStyle(background = span.highlight.colorKey.toBackgroundColor(palette.isDark)),
                    start = s,
                    end = e
                )
            }
        }
    }
}