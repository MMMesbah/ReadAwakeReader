package com.readawake.reader.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.readawake.reader.data.preferences.ReaderSettings
import com.readawake.reader.engine.txt.TxtBook
import com.readawake.reader.ui.theme.ReadingPalette
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun TxtReaderContent(
    txtBook: TxtBook,
    listState: LazyListState,
    settings: ReaderSettings,
    palette: ReadingPalette,
    onToggleControls: () -> Unit,
    onPositionChanged: (pageIndex: Int, scrollIndex: Int, scrollOffset: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val indentSp = with(density) { settings.paragraphIndentDp.dp.toSp() }
    val fontSize = settings.fontSizeSp.sp
    val lineHeight = (settings.fontSizeSp * settings.lineSpacingMultiplier).sp
    val textAlign = if (settings.justifiedAlignment) TextAlign.Justify else TextAlign.Start
    val marginDp = settings.horizontalMarginDp.dp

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
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = marginDp,
                end = marginDp,
                top = 72.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = txtBook.paragraphs,
                key = { it.index }
            ) { paragraph ->
                Text(
                    text = paragraph.text,
                    style = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontSize = fontSize,
                        lineHeight = lineHeight,
                        textAlign = textAlign,
                        textIndent = TextIndent(firstLine = indentSp),
                        color = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
