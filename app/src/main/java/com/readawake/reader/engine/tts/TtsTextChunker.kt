package com.readawake.reader.engine.tts

import com.readawake.reader.engine.epub.EpubBlock
import com.readawake.reader.engine.epub.EpubChapter
import com.readawake.reader.engine.txt.TxtBook

object TtsTextChunker {

    private const val DEFAULT_MAX_CHUNK_CHARS = 1000

    fun extractEpubChapterChunks(chapter: EpubChapter): List<String> {
        val rawParagraphs = buildList {
            if (chapter.title.isNotBlank()) {
                add(chapter.title.trim())
            }
            for (block in chapter.blocks) {
                val text = when (block) {
                    is EpubBlock.Heading -> block.runs.joinToString("") { it.text }
                    is EpubBlock.Paragraph -> block.runs.joinToString("") { it.text }
                    is EpubBlock.Quote -> block.runs.joinToString("") { it.text }
                    is EpubBlock.ListItem -> block.runs.joinToString("") { it.text }
                    EpubBlock.Divider -> ""
                }.trim()
                if (text.isNotEmpty()) {
                    add(text)
                }
            }
        }
        return chunkParagraphs(rawParagraphs)
    }

    fun extractTxtChunks(txtBook: TxtBook, startParagraphIndex: Int = 0): List<String> {
        val safeStart = startParagraphIndex.coerceIn(0, (txtBook.paragraphs.size - 1).coerceAtLeast(0))
        val slice = txtBook.paragraphs.drop(safeStart).map { it.text.trim() }.filter { it.isNotEmpty() }
        return chunkParagraphs(slice)
    }

    fun chunkParagraphs(
        paragraphs: List<String>,
        maxChunkChars: Int = DEFAULT_MAX_CHUNK_CHARS
    ): List<String> {
        val limit = maxChunkChars.coerceAtLeast(120)
        val chunks = mutableListOf<String>()
        for (raw in paragraphs) {
            val cleaned = raw.replace(Regex("\\s+"), " ").trim()
            if (cleaned.isEmpty()) continue
            if (cleaned.length <= limit) {
                chunks.add(cleaned)
            } else {
                splitLongText(cleaned, limit, chunks)
            }
        }
        return chunks
    }

    private fun splitLongText(text: String, limit: Int, out: MutableList<String>) {
        var start = 0
        while (start < text.length) {
            val remaining = text.length - start
            if (remaining <= limit) {
                out.add(text.substring(start).trim())
                break
            }
            val windowEnd = start + limit
            val sentenceBreak = findLastSentenceBreak(text, start, windowEnd)
            val splitAt = when {
                sentenceBreak > start + limit / 3 -> sentenceBreak + 1
                else -> {
                    val spaceBreak = text.lastIndexOf(' ', windowEnd)
                    if (spaceBreak > start + limit / 3) spaceBreak else windowEnd
                }
            }
            val piece = text.substring(start, splitAt).trim()
            if (piece.isNotEmpty()) {
                out.add(piece)
            }
            start = splitAt
            while (start < text.length && text[start].isWhitespace()) {
                start++
            }
        }
    }

    private fun findLastSentenceBreak(text: String, start: Int, end: Int): Int {
        for (i in (end - 1) downTo start) {
            val ch = text[i]
            if (ch == '.' || ch == '!' || ch == '?' || ch == '。') {
                return i
            }
        }
        return -1
    }
}
