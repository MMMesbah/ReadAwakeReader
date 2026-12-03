package com.readawake.reader.engine.pdf

import android.content.Context
import android.net.Uri
import android.util.LruCache
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class PdfTextBlock(
    val index: Int,
    val range: IntRange,
    val text: String
)

data class PdfExtractedPageText(
    val pageIndex: Int,
    val fullText: String,
    val blocks: List<PdfTextBlock>,
    val hasSelectableText: Boolean
)

object PdfTextCleaner {

    private val lineTrailingSpaces = Regex("[ \\t]+\\n")
    private val lineLeadingSpaces = Regex("\\n[ \\t]+")
    private val multiSpaces = Regex("[ \\t]{2,}")
    private val softHyphenWrap = Regex("([A-Za-z])-\\n([a-z])")
    private val excessiveNewlines = Regex("\\n{3,}")

    fun cleanExtractedText(raw: String): String {
        if (raw.isBlank()) return ""
        val normalized = raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace('\u00A0', ' ')
            .replace("\u200B", "")
            .replace("\uFEFF", "")
            .replace(lineTrailingSpaces, "\n")
            .replace(lineLeadingSpaces, "\n")
            .replace(softHyphenWrap, "$1$2")
            .replace(excessiveNewlines, "\n\n")
            .replace(multiSpaces, " ")
            .trim()
        return normalized
    }

    fun splitSelectableBlocks(cleanedText: String): List<PdfTextBlock> {
        if (cleanedText.isBlank()) return emptyList()

        val rawParagraphRanges = splitRangesByBlankLines(cleanedText)
        val finalRanges = mutableListOf<IntRange>()

        for (paraRange in rawParagraphRanges) {
            val paraText = cleanedText.substring(paraRange.first, paraRange.last + 1)
            val shouldSubSplit = paraText.length > 280 && paraText.contains('\n')
            if (!shouldSubSplit) {
                finalRanges.add(paraRange)
            } else {
                val lineRanges = splitRangesBySingleNewline(cleanedText, paraRange)
                if (lineRanges.isEmpty()) {
                    finalRanges.add(paraRange)
                } else {
                    finalRanges.addAll(lineRanges)
                }
            }
        }

        return finalRanges.mapIndexed { idx, range ->
            PdfTextBlock(
                index = idx,
                range = range,
                text = cleanedText.substring(range.first, range.last + 1)
            )
        }
    }

    private fun splitRangesByBlankLines(text: String): List<IntRange> {
        val result = mutableListOf<IntRange>()
        var cursor = 0
        val len = text.length
        while (cursor < len) {
            while (cursor < len && text[cursor].isWhitespace()) cursor++
            if (cursor >= len) break

            var end = cursor
            while (end < len) {
                if (text[end] == '\n') {
                    var next = end + 1
                    while (next < len && (text[next] == ' ' || text[next] == '\t')) next++
                    if (next < len && text[next] == '\n') {
                        break
                    }
                }
                end++
            }
            var trimmedEnd = end - 1
            while (trimmedEnd >= cursor && text[trimmedEnd].isWhitespace()) trimmedEnd--
            if (trimmedEnd >= cursor) {
                result.add(cursor..trimmedEnd)
            }
            cursor = end + 1
        }
        return result
    }

    private fun splitRangesBySingleNewline(fullText: String, within: IntRange): List<IntRange> {
        val result = mutableListOf<IntRange>()
        var cursor = within.first
        while (cursor <= within.last) {
            while (cursor <= within.last && fullText[cursor].isWhitespace()) cursor++
            if (cursor > within.last) break

            var end = cursor
            while (end <= within.last && fullText[end] != '\n') end++
            var trimmedEnd = end - 1
            while (trimmedEnd >= cursor && fullText[trimmedEnd].isWhitespace()) trimmedEnd--
            if (trimmedEnd >= cursor) {
                result.add(cursor..trimmedEnd)
            }
            cursor = end + 1
        }
        return result
    }
}

class PdfTextExtractor(
    private val context: Context,
    private val uri: Uri
) : AutoCloseable {

    private val mutex = Mutex()
    private val pageTextCache = LruCache<Int, PdfExtractedPageText>(24)
    private var document: PDDocument? = null
    @Volatile
    private var isClosed: Boolean = false

    suspend fun extractPageText(pageIndex: Int): PdfExtractedPageText = withContext(Dispatchers.IO) {
        if (isClosed || pageIndex < 0) {
            return@withContext PdfExtractedPageText(
                pageIndex = pageIndex.coerceAtLeast(0),
                fullText = "",
                blocks = emptyList(),
                hasSelectableText = false
            )
        }

        pageTextCache.get(pageIndex)?.let { return@withContext it }

        mutex.withLock {
            if (isClosed) {
                return@withLock PdfExtractedPageText(pageIndex, "", emptyList(), hasSelectableText = false)
            }
            pageTextCache.get(pageIndex)?.let { return@withLock it }

            val doc = ensureDocumentOpenLocked()
            val pageCount = doc.numberOfPages
            if (pageIndex >= pageCount) {
                return@withLock PdfExtractedPageText(pageIndex, "", emptyList(), hasSelectableText = false)
            }

            val stripper = PDFTextStripper().apply {
                sortByPosition = true
                startPage = pageIndex + 1
                endPage = pageIndex + 1
            }

            val rawText = stripper.getText(doc)
            val cleaned = PdfTextCleaner.cleanExtractedText(rawText)
            val blocks = PdfTextCleaner.splitSelectableBlocks(cleaned)
            val result = PdfExtractedPageText(
                pageIndex = pageIndex,
                fullText = cleaned,
                blocks = blocks,
                hasSelectableText = cleaned.isNotBlank()
            )
            pageTextCache.put(pageIndex, result)
            result
        }
    }

    private fun ensureDocumentOpenLocked(): PDDocument {
        document?.let { return it }
        val stream = openInputStream()
        return stream.use { input ->
            PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly()).also { loaded ->
                document = loaded
            }
        }
    }

    private fun openInputStream(): InputStream {
        return if (uri.scheme == "file") {
            val path = uri.path ?: throw IllegalStateException("Invalid file URI for PDF text extraction")
            File(path).inputStream()
        } else {
            context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Unable to open PDF stream for text extraction")
        }
    }

    override fun close() {
        isClosed = true
        runCatching { document?.close() }
        document = null
        pageTextCache.evictAll()
    }
}
