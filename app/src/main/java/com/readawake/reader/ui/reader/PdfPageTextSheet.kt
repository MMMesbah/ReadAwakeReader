package com.readawake.reader.ui.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.readawake.reader.data.local.HighlightEntity
import com.readawake.reader.domain.BlockHighlightSpan
import com.readawake.reader.domain.HighlightAnchorHelper
import com.readawake.reader.engine.pdf.PdfExtractedPageText
import com.readawake.reader.engine.pdf.PdfTextBlock
import com.readawake.reader.ui.theme.ReadingPalette
import com.readawake.reader.ui.theme.toBackgroundColor
import com.readawake.reader.ui.theme.toSwatchColor

private enum class PdfTextSheetTab(val label: String) {
    SELECT_COPY("Select & Copy"),
    MARK_HIGHLIGHT("Mark & Highlight")
}

@Composable
fun PdfPageTextSheetContent(
    pageIndex: Int,
    state: PdfPageTextUiState,
    pageHighlights: List<HighlightEntity>,
    palette: ReadingPalette,
    onRetry: () -> Unit,
    onCopyFullPage: (String) -> Unit,
    onSelectBlockToHighlight: (HighlightCreationTarget) -> Unit,
    onClickExistingHighlight: (HighlightEntity) -> Unit,
    onTurnBlockToFlashcard: (String) -> Unit,
    onSwitchToDrawingHighlighter: () -> Unit
) {
    var activeTab by remember { mutableStateOf(PdfTextSheetTab.SELECT_COPY) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Page ${pageIndex + 1} Text",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = "Copy excerpts or mark study highlights",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
            }

            if (state is PdfPageTextUiState.Ready && state.pageText.hasSelectableText) {
                FilledTonalButton(
                    onClick = { onCopyFullPage(state.pageText.fullText) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Page")
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (state) {
            PdfPageTextUiState.Idle,
            is PdfPageTextUiState.Loading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = palette.accent)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Extracting selectable text...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            is PdfPageTextUiState.Error -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(onClick = onRetry) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Try Again")
                        }
                    }
                }
            }

            is PdfPageTextUiState.Ready -> {
                val pageData = state.pageText
                if (!pageData.hasSelectableText) {
                    ScannedPdfEmptyNotice(
                        palette = palette,
                        onSwitchToDrawingHighlighter = onSwitchToDrawingHighlighter
                    )
                } else {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        PdfTextSheetTab.entries.forEachIndexed { index, tab ->
                            SegmentedButton(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = PdfTextSheetTab.entries.size
                                )
                            ) {
                                Text(tab.label)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when (activeTab) {
                        PdfTextSheetTab.SELECT_COPY -> {
                            FreeTextSelectionPane(
                                pageText = pageData,
                                pageHighlights = pageHighlights,
                                palette = palette
                            )
                        }
                        PdfTextSheetTab.MARK_HIGHLIGHT -> {
                            TappableParagraphHighlightPane(
                                pageIndex = pageIndex,
                                pageText = pageData,
                                pageHighlights = pageHighlights,
                                palette = palette,
                                onSelectBlockToHighlight = onSelectBlockToHighlight,
                                onClickExistingHighlight = onClickExistingHighlight,
                                onTurnBlockToFlashcard = onTurnBlockToFlashcard
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannedPdfEmptyNotice(
    palette: ReadingPalette,
    onSwitchToDrawingHighlighter: () -> Unit
) {
    Surface(
        color = palette.background,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.ImageSearch,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No selectable text on this page — use the Highlighter drawing tool to mark scanned pages",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            FilledTonalButton(
                onClick = onSwitchToDrawingHighlighter,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Brush,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Highlighter Tool")
            }
        }
    }
}

@Composable
private fun FreeTextSelectionPane(
    pageText: PdfExtractedPageText,
    pageHighlights: List<HighlightEntity>,
    palette: ReadingPalette
) {
    val fullRange = remember(pageText.fullText) {
        if (pageText.fullText.isEmpty()) IntRange.EMPTY else 0 until pageText.fullText.length
    }
    val spans = remember(pageText.fullText, pageHighlights, fullRange) {
        HighlightAnchorHelper.sliceHighlightsForBlock(fullRange, pageHighlights)
    }
    val annotated = remember(pageText.fullText, spans, palette.isDark) {
        buildHighlightedBlockText(pageText.fullText, spans, palette.isDark)
    }

    Text(
        text = "Long-press anywhere below to select words or sentences and copy.",
        style = MaterialTheme.typography.labelMedium,
        color = palette.textSecondary
    )
    Spacer(modifier = Modifier.height(8.dp))

    Surface(
        color = palette.background,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 180.dp, max = 420.dp)
    ) {
        SelectionContainer {
            Text(
                text = annotated,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                color = palette.textPrimary,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            )
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun TappableParagraphHighlightPane(
    pageIndex: Int,
    pageText: PdfExtractedPageText,
    pageHighlights: List<HighlightEntity>,
    palette: ReadingPalette,
    onSelectBlockToHighlight: (HighlightCreationTarget) -> Unit,
    onClickExistingHighlight: (HighlightEntity) -> Unit,
    onTurnBlockToFlashcard: (String) -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 180.dp, max = 430.dp)
    ) {
        items(pageText.blocks, key = { it.index }) { block ->
            val spans = remember(block.range, pageHighlights) {
                HighlightAnchorHelper.sliceHighlightsForBlock(block.range, pageHighlights)
            }
            PdfParagraphMarkCard(
                pageIndex = pageIndex,
                block = block,
                spans = spans,
                palette = palette,
                onCopy = { copyPdfBlockToClipboard(context, block.text) },
                onHighlight = {
                    onSelectBlockToHighlight(
                        HighlightCreationTarget(
                            chapterOrPageIndex = pageIndex,
                            blockRange = block.range,
                            blockText = block.text
                        )
                    )
                },
                onEditHighlight = { hl -> onClickExistingHighlight(hl) },
                onFlashcard = { onTurnBlockToFlashcard(block.text) }
            )
        }
    }
}

@Composable
private fun PdfParagraphMarkCard(
    pageIndex: Int,
    block: PdfTextBlock,
    spans: List<BlockHighlightSpan>,
    palette: ReadingPalette,
    onCopy: () -> Unit,
    onHighlight: () -> Unit,
    onEditHighlight: (HighlightEntity) -> Unit,
    onFlashcard: () -> Unit
) {
    val annotated = remember(block.text, spans, palette.isDark) {
        buildHighlightedBlockText(block.text, spans, palette.isDark)
    }

    Surface(
        color = palette.background,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (spans.isNotEmpty()) palette.accent.copy(alpha = 0.45f) else palette.divider.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable {
                val firstExisting = spans.firstOrNull()?.highlight
                if (firstExisting != null) {
                    onEditHighlight(firstExisting)
                } else {
                    onHighlight()
                }
            }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = annotated,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = palette.textPrimary
            )

            if (spans.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    spans.distinctBy { it.highlight.id }.forEach { span ->
                        Surface(
                            onClick = { onEditHighlight(span.highlight) },
                            color = span.highlight.colorKey.toBackgroundColor(palette.isDark),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(span.highlight.colorKey.toSwatchColor())
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = span.highlight.colorKey.meaning,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                color = palette.divider.copy(alpha = 0.5f),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Page ${pageIndex + 1} · Block ${block.index + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy paragraph",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onHighlight, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.BorderColor,
                        contentDescription = "Mark highlight",
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onFlashcard, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Style,
                        contentDescription = "Turn into flashcard",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun buildHighlightedBlockText(
    text: String,
    spans: List<BlockHighlightSpan>,
    isDark: Boolean
): AnnotatedString = buildAnnotatedString {
    append(text)
    for (span in spans) {
        val s = span.localStart.coerceIn(0, text.length)
        val e = span.localEnd.coerceIn(s, text.length)
        if (s < e) {
            addStyle(
                style = SpanStyle(background = span.highlight.colorKey.toBackgroundColor(isDark)),
                start = s,
                end = e
            )
        }
    }
}

private fun copyPdfBlockToClipboard(context: Context, text: String) {
    if (text.isBlank()) return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("ReadAwake PDF Excerpt", text))
    Toast.makeText(context, "Paragraph copied", Toast.LENGTH_SHORT).show()
}