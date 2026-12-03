package com.readawake.reader.engine.txt

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

data class TxtParagraphItem(
    val index: Int,
    val pageIndex: Int,
    val text: String
)

data class TxtBook(
    val title: String,
    val totalPages: Int,
    val paragraphs: List<TxtParagraphItem>,
    val pageFirstParagraphIndex: Map<Int, Int>
)

object TxtDocumentParser {

    private const val TARGET_CHARS_PER_PAGE = 2200

    fun parse(inputStream: InputStream, title: String = "Untitled Document"): TxtBook {
        val rawText = readDecodedText(inputStream)
        return parseText(rawText, title)
    }

    fun parseText(rawText: String, title: String = "Untitled Document"): TxtBook {
        val normalized = rawText
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')

        val rawParagraphs = splitParagraphs(normalized)
        if (rawParagraphs.isEmpty()) {
            val emptyItem = TxtParagraphItem(index = 0, pageIndex = 0, text = "(Empty document)")
            return TxtBook(
                title = title,
                totalPages = 1,
                paragraphs = listOf(emptyItem),
                pageFirstParagraphIndex = mapOf(0 to 0)
            )
        }

        val items = mutableListOf<TxtParagraphItem>()
        val pageFirstMap = LinkedHashMap<Int, Int>()
        var currentPage = 0
        var charsInPage = 0

        rawParagraphs.forEachIndexed { idx, para ->
            if (charsInPage >= TARGET_CHARS_PER_PAGE && charsInPage > 0) {
                currentPage++
                charsInPage = 0
            }
            pageFirstMap.putIfAbsent(currentPage, idx)
            items.add(TxtParagraphItem(index = idx, pageIndex = currentPage, text = para))
            charsInPage += para.length
        }

        return TxtBook(
            title = title,
            totalPages = (currentPage + 1).coerceAtLeast(1),
            paragraphs = items,
            pageFirstParagraphIndex = pageFirstMap
        )
    }

    private fun splitParagraphs(normalized: String): List<String> {
        val hasBlankLines = Regex("\n\\s*\n").containsMatchIn(normalized)
        return if (hasBlankLines) {
            normalized.split(Regex("\n\\s*\n+"))
                .mapNotNull { chunk ->
                    val cleaned = chunk.lines()
                        .joinToString(" ") { it.trim() }
                        .replace(Regex("\\s+"), " ")
                        .trim()
                    cleaned.takeIf { it.isNotEmpty() }
                }
        } else {
            normalized.split('\n')
                .mapNotNull { line ->
                    line.trim().takeIf { it.isNotEmpty() }
                }
        }
    }

    private fun readDecodedText(inputStream: InputStream): String {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(8192)
        while (true) {
            val read = inputStream.read(chunk)
            if (read <= 0) break
            buffer.write(chunk, 0, read)
        }
        val bytes = buffer.toByteArray()
        if (bytes.isEmpty()) return ""

        val charset: Charset = when {
            bytes.size >= 3 &&
                bytes[0] == 0xEF.toByte() &&
                bytes[1] == 0xBB.toByte() &&
                bytes[2] == 0xBF.toByte() -> StandardCharsets.UTF_8
            bytes.size >= 2 &&
                bytes[0] == 0xFF.toByte() &&
                bytes[1] == 0xFE.toByte() -> StandardCharsets.UTF_16LE
            bytes.size >= 2 &&
                bytes[0] == 0xFE.toByte() &&
                bytes[1] == 0xFF.toByte() -> StandardCharsets.UTF_16BE
            else -> StandardCharsets.UTF_8
        }
        return String(bytes, charset)
    }
}
