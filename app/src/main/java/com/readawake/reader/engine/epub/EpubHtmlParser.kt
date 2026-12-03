package com.readawake.reader.engine.epub

object EpubHtmlParser {

    data class ParsedChapterContent(
        val documentTitle: String?,
        val firstHeading: String?,
        val blocks: List<EpubBlock>
    )

    private enum class BlockKind {
        PARAGRAPH,
        HEADING,
        QUOTE,
        LIST_ITEM
    }

    private data class StyleState(
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val monospace: Boolean = false
    )

    private val namedEntities = mapOf(
        "amp" to "&",
        "lt" to "<",
        "gt" to ">",
        "quot" to "\"",
        "apos" to "'",
        "nbsp" to " ",
        "mdash" to "—",
        "ndash" to "–",
        "hellip" to "…",
        "lsquo" to "‘",
        "rsquo" to "’",
        "ldquo" to "“",
        "rdquo" to "”",
        "bull" to "•",
        "middot" to "·",
        "copy" to "©",
        "reg" to "®",
        "trade" to "™",
        "laquo" to "«",
        "raquo" to "»",
        "sect" to "§",
        "para" to "¶",
        "deg" to "°",
        "times" to "×",
        "divide" to "÷"
    )

    fun parse(html: String): ParsedChapterContent {
        var documentTitle: String? = null
        var firstHeading: String? = null
        val blocks = mutableListOf<EpubBlock>()

        val currentRuns = mutableListOf<EpubInlineRun>()
        var currentBlockKind = BlockKind.PARAGRAPH
        var currentHeadingLevel = 1
        var currentListBullet = "•"

        val tagStack = ArrayDeque<String>()
        val listCounterStack = ArrayDeque<Int?>()

        var ignoredDepth = 0
        var inTitle = false
        val titleBuilder = StringBuilder()

        fun currentStyle(): StyleState {
            var bold = false
            var italic = false
            var underline = false
            var monospace = false
            for (tag in tagStack) {
                when (tag) {
                    "b", "strong" -> bold = true
                    "i", "em", "cite", "var", "dfn" -> italic = true
                    "u", "ins" -> underline = true
                    "code", "tt", "kbd", "samp", "pre" -> monospace = true
                }
            }
            return StyleState(bold, italic, underline, monospace)
        }

        fun appendText(rawText: String) {
            if (rawText.isEmpty()) return
            val decoded = decodeEntities(rawText)
            if (inTitle) {
                titleBuilder.append(decoded)
                return
            }
            if (ignoredDepth > 0) return

            val isPre = "pre" in tagStack
            val normalized = if (isPre) {
                decoded.replace("\r\n", "\n").replace('\r', '\n')
            } else {
                collapseWhitespace(decoded)
            }
            if (normalized.isEmpty()) return

            // Avoid starting a fresh block with a leading space
            val cleaned = if (currentRuns.isEmpty() && normalized.startsWith(" ")) {
                normalized.trimStart()
            } else {
                normalized
            }
            if (cleaned.isEmpty()) return

            // Avoid double space across inline tag boundary
            val lastText = currentRuns.lastOrNull()?.text
            val finalPiece = if (lastText != null && lastText.endsWith(" ") && cleaned.startsWith(" ")) {
                cleaned.trimStart()
            } else {
                cleaned
            }
            if (finalPiece.isEmpty()) return

            val style = currentStyle()
            val prev = currentRuns.lastOrNull()
            if (prev != null &&
                prev.bold == style.bold &&
                prev.italic == style.italic &&
                prev.underline == style.underline &&
                prev.monospace == style.monospace
            ) {
                currentRuns[currentRuns.lastIndex] = prev.copy(text = prev.text + finalPiece)
            } else {
                currentRuns.add(
                    EpubInlineRun(
                        text = finalPiece,
                        bold = style.bold,
                        italic = style.italic,
                        underline = style.underline,
                        monospace = style.monospace
                    )
                )
            }
        }

        fun flushBlock() {
            if (currentRuns.isEmpty()) return
            val trimmedRuns = trimRuns(currentRuns)
            currentRuns.clear()
            if (trimmedRuns.isEmpty()) return

            val block = when (currentBlockKind) {
                BlockKind.HEADING -> {
                    val headingText = trimmedRuns.joinToString("") { it.text }.trim()
                    if (firstHeading == null && headingText.isNotEmpty()) {
                        firstHeading = headingText
                    }
                    EpubBlock.Heading(currentHeadingLevel, trimmedRuns)
                }
                BlockKind.QUOTE -> EpubBlock.Quote(trimmedRuns)
                BlockKind.LIST_ITEM -> EpubBlock.ListItem(currentListBullet, trimmedRuns)
                BlockKind.PARAGRAPH -> EpubBlock.Paragraph(trimmedRuns)
            }
            blocks.add(block)
            currentBlockKind = BlockKind.PARAGRAPH
        }

        var idx = 0
        val length = html.length
        while (idx < length) {
            val lt = html.indexOf('<', idx)
            if (lt == -1) {
                appendText(html.substring(idx))
                break
            }
            if (lt > idx) {
                appendText(html.substring(idx, lt))
            }

            if (html.startsWith("<!--", lt)) {
                val commentEnd = html.indexOf("-->", lt + 4)
                idx = if (commentEnd == -1) length else commentEnd + 3
                continue
            }
            if (html.startsWith("<![CDATA[", lt)) {
                val cdataEnd = html.indexOf("]]>", lt + 9)
                if (cdataEnd == -1) {
                    appendText(html.substring(lt + 9))
                    break
                } else {
                    appendText(html.substring(lt + 9, cdataEnd))
                    idx = cdataEnd + 3
                    continue
                }
            }

            val gt = findTagEnd(html, lt + 1)
            if (gt == -1) {
                appendText(html.substring(lt))
                break
            }
            val rawTag = html.substring(lt + 1, gt).trim()
            idx = gt + 1

            if (rawTag.isEmpty() || rawTag.startsWith("!") || rawTag.startsWith("?")) {
                continue
            }

            val isClosing = rawTag.startsWith("/")
            val isSelfClosing = !isClosing && rawTag.endsWith("/")
            val tagBody = rawTag.removePrefix("/").removeSuffix("/").trim()
            val tagName = tagBody.takeWhile { !it.isWhitespace() && it != '/' }.lowercase()
            if (tagName.isEmpty()) continue

            if (isClosing) {
                when (tagName) {
                    "title" -> {
                        inTitle = false
                        val candidate = collapseWhitespace(titleBuilder.toString()).trim()
                        if (documentTitle == null && candidate.isNotEmpty()) {
                            documentTitle = candidate
                        }
                        titleBuilder.clear()
                    }
                    "head", "script", "style", "svg", "noscript" -> {
                        ignoredDepth = (ignoredDepth - 1).coerceAtLeast(0)
                    }
                    "h1", "h2", "h3", "h4", "h5", "h6",
                    "p", "div", "section", "article", "blockquote", "li", "pre", "tr" -> {
                        flushBlock()
                    }
                    "ul", "ol" -> {
                        flushBlock()
                        if (listCounterStack.isNotEmpty()) listCounterStack.removeLast()
                    }
                    "body" -> flushBlock()
                }
                removeLastMatchingTag(tagStack, tagName)
            } else {
                when (tagName) {
                    "title" -> {
                        inTitle = true
                        titleBuilder.clear()
                    }
                    "head", "script", "style", "svg", "noscript" -> {
                        if (!isSelfClosing) ignoredDepth++
                    }
                    "br" -> {
                        if (ignoredDepth == 0 && currentRuns.isNotEmpty()) {
                            val last = currentRuns.last()
                            if (!last.text.endsWith("\n")) {
                                currentRuns[currentRuns.lastIndex] = last.copy(text = last.text + "\n")
                            }
                        }
                    }
                    "hr" -> {
                        if (ignoredDepth == 0) {
                            flushBlock()
                            blocks.add(EpubBlock.Divider)
                        }
                    }
                    "h1", "h2", "h3", "h4", "h5", "h6" -> {
                        if (ignoredDepth == 0) {
                            flushBlock()
                            currentBlockKind = BlockKind.HEADING
                            currentHeadingLevel = tagName[1].digitToIntOrNull() ?: 1
                        }
                    }
                    "blockquote" -> {
                        if (ignoredDepth == 0) {
                            flushBlock()
                            currentBlockKind = BlockKind.QUOTE
                        }
                    }
                    "ul" -> {
                        if (ignoredDepth == 0) {
                            flushBlock()
                            listCounterStack.addLast(null)
                        }
                    }
                    "ol" -> {
                        if (ignoredDepth == 0) {
                            flushBlock()
                            listCounterStack.addLast(1)
                        }
                    }
                    "li" -> {
                        if (ignoredDepth == 0) {
                            flushBlock()
                            currentBlockKind = BlockKind.LIST_ITEM
                            val counter = listCounterStack.lastOrNull()
                            currentListBullet = if (counter != null) {
                                listCounterStack[listCounterStack.lastIndex] = counter + 1
                                "$counter."
                            } else {
                                "•"
                            }
                        }
                    }
                    "p", "div", "section", "article", "pre", "tr" -> {
                        if (ignoredDepth == 0) {
                            flushBlock()
                            currentBlockKind = BlockKind.PARAGRAPH
                        }
                    }
                }
                if (!isSelfClosing && tagName !in voidTags) {
                    tagStack.addLast(tagName)
                }
            }
        }

        flushBlock()
        return ParsedChapterContent(
            documentTitle = documentTitle,
            firstHeading = firstHeading,
            blocks = blocks
        )
    }

    private val voidTags = setOf(
        "area", "base", "br", "col", "embed", "hr", "img", "image",
        "input", "link", "meta", "param", "source", "track", "wbr"
    )

    private fun removeLastMatchingTag(stack: ArrayDeque<String>, tagName: String) {
        val index = stack.lastIndexOf(tagName)
        if (index >= 0) {
            while (stack.size > index) {
                stack.removeLast()
            }
        }
    }

    private fun findTagEnd(html: String, start: Int): Int {
        var inSingleQuote = false
        var inDoubleQuote = false
        for (i in start until html.length) {
            val ch = html[i]
            when {
                ch == '\'' && !inDoubleQuote -> inSingleQuote = !inSingleQuote
                ch == '"' && !inSingleQuote -> inDoubleQuote = !inDoubleQuote
                ch == '>' && !inSingleQuote && !inDoubleQuote -> return i
            }
        }
        return -1
    }

    private fun trimRuns(runs: List<EpubInlineRun>): List<EpubInlineRun> {
        val mutable = runs.toMutableList()
        while (mutable.isNotEmpty()) {
            val trimmed = mutable.first().text.trimStart()
            if (trimmed.isEmpty()) {
                mutable.removeAt(0)
            } else {
                mutable[0] = mutable[0].copy(text = trimmed)
                break
            }
        }
        while (mutable.isNotEmpty()) {
            val lastIdx = mutable.lastIndex
            val trimmed = mutable[lastIdx].text.trimEnd()
            if (trimmed.isEmpty()) {
                mutable.removeAt(lastIdx)
            } else {
                mutable[lastIdx] = mutable[lastIdx].copy(text = trimmed)
                break
            }
        }
        return mutable
    }

    private fun collapseWhitespace(text: String): String {
        val sb = StringBuilder(text.length)
        var lastWasSpace = false
        for (ch in text) {
            if (ch.isWhitespace()) {
                if (!lastWasSpace) {
                    sb.append(' ')
                    lastWasSpace = true
                }
            } else {
                sb.append(ch)
                lastWasSpace = false
            }
        }
        return sb.toString()
    }

    fun decodeEntities(input: String): String {
        if (!input.contains('&')) return input
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch == '&') {
                val semi = input.indexOf(';', i + 1)
                if (semi != -1 && semi - i <= 12) {
                    val entity = input.substring(i + 1, semi)
                    val decoded = resolveEntity(entity)
                    if (decoded != null) {
                        sb.append(decoded)
                        i = semi + 1
                        continue
                    }
                }
            }
            sb.append(ch)
            i++
        }
        return sb.toString()
    }

    private fun resolveEntity(entity: String): String? {
        namedEntities[entity.lowercase()]?.let { return it }
        if (entity.startsWith("#x", ignoreCase = true)) {
            val code = entity.substring(2).toIntOrNull(16) ?: return null
            return codePointToString(code)
        }
        if (entity.startsWith("#")) {
            val code = entity.substring(1).toIntOrNull() ?: return null
            return codePointToString(code)
        }
        return null
    }

    private fun codePointToString(codePoint: Int): String? {
        if (!Character.isValidCodePoint(codePoint)) return null
        return String(Character.toChars(codePoint))
    }
}
