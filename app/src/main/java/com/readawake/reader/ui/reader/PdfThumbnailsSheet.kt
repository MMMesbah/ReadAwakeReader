package com.readawake.reader.ui.reader

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.FirstPage
import androidx.compose.material.icons.outlined.LastPage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.readawake.reader.engine.pdf.PdfDocumentController
import com.readawake.reader.ui.theme.ReadingPalette
import com.readawake.reader.ui.theme.pdfColorFilterFor

@Composable
fun PdfThumbnailsSheetContent(
    controller: PdfDocumentController,
    pageCount: Int,
    currentPage: Int,
    bookmarkedPages: Set<Int>,
    palette: ReadingPalette,
    onSelectPage: (Int) -> Unit
) {
    var bookmarkedOnly by remember { mutableStateOf(false) }

    val visiblePages = remember(pageCount, bookmarkedPages, bookmarkedOnly) {
        if (bookmarkedOnly) {
            bookmarkedPages.filter { it in 0 until pageCount }.sorted()
        } else {
            (0 until pageCount).toList()
        }
    }

    val initialGridIndex = remember(visiblePages, currentPage) {
        visiblePages.indexOf(currentPage).coerceAtLeast(0)
    }
    val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = initialGridIndex)
    val colorFilter = remember(palette.theme) { pdfColorFilterFor(palette.theme) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Page Thumbnails",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )
            FilterChip(
                selected = bookmarkedOnly,
                onClick = { bookmarkedOnly = !bookmarkedOnly },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Bookmarked Only") }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = { onSelectPage(0) },
                enabled = pageCount > 0,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.FirstPage,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("First Page")
            }
            OutlinedButton(
                onClick = { onSelectPage((pageCount - 1).coerceAtLeast(0)) },
                enabled = pageCount > 0,
                modifier = Modifier.weight(1f)
            ) {
                Text("Last Page")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Outlined.LastPage,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = palette.divider)

        if (visiblePages.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp)
            ) {
                Text(
                    text = "No bookmarked pages in this PDF yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 102.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
            ) {
                items(visiblePages, key = { it }) { pageIndex ->
                    PdfThumbnailTile(
                        controller = controller,
                        pageIndex = pageIndex,
                        isCurrent = pageIndex == currentPage,
                        isBookmarked = pageIndex in bookmarkedPages,
                        colorFilter = colorFilter,
                        palette = palette,
                        onClick = { onSelectPage(pageIndex) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfThumbnailTile(
    controller: PdfDocumentController,
    pageIndex: Int,
    isCurrent: Boolean,
    isBookmarked: Boolean,
    colorFilter: ColorFilter?,
    palette: ReadingPalette,
    onClick: () -> Unit
) {
    val aspectRatio by produceState(initialValue = 0.707f, pageIndex) {
        value = controller.getPageDimension(pageIndex).aspectRatio.coerceIn(0.45f, 1.8f)
    }

    val thumbnail by produceState<Bitmap?>(
        initialValue = controller.getCachedThumbnail(pageIndex),
        pageIndex
    ) {
        value = controller.renderThumbnail(pageIndex, maxWidthPx = 180)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(RoundedCornerShape(8.dp))
                .background(if (palette.isDark) Color(0xFF1E1F24) else Color.White)
                .border(
                    width = if (isCurrent) 2.5.dp else 1.dp,
                    color = if (isCurrent) palette.accent else palette.divider,
                    shape = RoundedCornerShape(8.dp)
                )
        ) {
            val bmp = thumbnail
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Thumbnail Page ${pageIndex + 1}",
                    contentScale = ContentScale.FillWidth,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = palette.accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (isBookmarked) {
                Surface(
                    color = palette.accent,
                    contentColor = palette.background,
                    shape = RoundedCornerShape(bottomStart = 8.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = "Bookmarked",
                        modifier = Modifier
                            .padding(3.dp)
                            .size(13.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${pageIndex + 1}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = if (isCurrent) palette.accent else palette.textSecondary
        )
    }
}
