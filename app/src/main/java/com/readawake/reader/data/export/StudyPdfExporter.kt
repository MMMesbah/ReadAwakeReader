package com.readawake.reader.data.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.domain.StudyHubItem
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object StudyPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 42f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN * 2).toInt()

    suspend fun exportStudySheetPdf(
        outputStream: OutputStream,
        title: String,
        items: List<StudyHubItem>,
        exportedAtLabel: String
    ) = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        try {
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(28, 27, 31)
                textSize = 18f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(95, 91, 87)
                textSize = 10f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val bookHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(35, 75, 110)
                textSize = 13.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(60, 60, 64)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(28, 27, 31)
                textSize = 11f
                typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(215, 212, 204)
                strokeWidth = 1f
            }

            var pageNumber = 1
            var page = document.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            var canvas: Canvas = page.canvas
            var y = MARGIN

            fun nextPage() {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = page.canvas
                y = MARGIN
            }

            fun drawWrappedText(text: String, paint: TextPaint, indent: Float = 0f, extraSpace: Float = 6f) {
                val width = (CONTENT_WIDTH - indent).toInt().coerceAtLeast(100)
                val layout = StaticLayout.Builder
                    .obtain(text, 0, text.length, paint, width)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2f, 1.15f)
                    .build()

                if (y + layout.height > PAGE_HEIGHT - MARGIN) {
                    nextPage()
                }
                canvas.save()
                canvas.translate(MARGIN + indent, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + extraSpace
            }

            drawWrappedText(title, titlePaint, extraSpace = 4f)
            drawWrappedText("ReadAwake Reader · $exportedAtLabel", metaPaint, extraSpace = 10f)
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
            y += 14f

            if (items.isEmpty()) {
                drawWrappedText("No highlights, bookmarks, or study notes available.", bodyPaint)
            } else {
                val grouped = items.groupBy { it.bookTitle }
                for ((bookTitle, bookItems) in grouped) {
                    if (y > PAGE_HEIGHT - MARGIN - 64f) nextPage()
                    drawWrappedText(bookTitle, bookHeaderPaint, extraSpace = 8f)

                    for (item in bookItems) {
                        val unit = if (item.bookFormat == BookFormat.EPUB) "Chapter" else "Page"
                        val loc = "$unit ${item.pageOrChapterIndex + 1}"

                        when (item) {
                            is StudyHubItem.BookmarkItem -> {
                                val chap = item.bookmark.chapterTitle.takeIf {
                                    it.isNotBlank() && !it.equals(loc, ignoreCase = true)
                                }
                                val label = if (chap != null) "Bookmark · $loc ($chap)" else "Bookmark · $loc"
                                drawWrappedText(label, labelPaint, extraSpace = 4f)
                            }
                            is StudyHubItem.HighlightItem -> {
                                val label = "Highlight [${item.highlight.colorKey.meaning}] · $loc"
                                drawWrappedText(label, labelPaint, extraSpace = 4f)

                                val bgPaint = Paint().apply {
                                    color = when (item.highlight.colorKey) {
                                        HighlightColor.YELLOW -> Color.argb(120, 255, 241, 118)
                                        HighlightColor.GREEN -> Color.argb(120, 200, 230, 201)
                                        HighlightColor.BLUE -> Color.argb(120, 187, 222, 251)
                                        HighlightColor.PINK -> Color.argb(120, 248, 187, 208)
                                    }
                                }
                                val quote = "“${item.highlight.selectedText}”"
                                val layout = StaticLayout.Builder
                                    .obtain(quote, 0, quote.length, bodyPaint, (CONTENT_WIDTH - 16).coerceAtLeast(100))
                                    .setLineSpacing(2f, 1.15f)
                                    .build()
                                if (y + layout.height + 8f > PAGE_HEIGHT - MARGIN) nextPage()
                                canvas.drawRect(
                                    MARGIN + 8f,
                                    y - 2f,
                                    PAGE_WIDTH - MARGIN,
                                    y + layout.height + 4f,
                                    bgPaint
                                )
                                canvas.save()
                                canvas.translate(MARGIN + 12f, y)
                                layout.draw(canvas)
                                canvas.restore()
                                y += layout.height + 8f
                            }
                        }

                        if (item.note.isNotBlank()) {
                            drawWrappedText("Note: ${item.note}", bodyPaint, indent = 12f, extraSpace = 8f)
                        } else {
                            y += 4f
                        }
                    }

                    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
                    y += 12f
                }
            }

            document.finishPage(page)
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }
}
