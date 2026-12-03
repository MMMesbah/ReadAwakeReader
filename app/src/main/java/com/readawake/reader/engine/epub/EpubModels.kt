package com.readawake.reader.engine.epub

data class EpubBook(
    val title: String,
    val author: String,
    val chapters: List<EpubChapter>,
    val tableOfContents: List<EpubTocItem>
)

data class EpubMetadataSummary(
    val title: String,
    val author: String,
    val chapterCount: Int
)

data class EpubChapter(
    val index: Int,
    val id: String,
    val href: String,
    val title: String,
    val blocks: List<EpubBlock>
)

data class EpubTocItem(
    val title: String,
    val href: String,
    val chapterIndex: Int,
    val depth: Int = 0
)

sealed interface EpubBlock {
    data class Heading(val level: Int, val runs: List<EpubInlineRun>) : EpubBlock
    data class Paragraph(val runs: List<EpubInlineRun>) : EpubBlock
    data class Quote(val runs: List<EpubInlineRun>) : EpubBlock
    data class ListItem(val bullet: String, val runs: List<EpubInlineRun>) : EpubBlock
    data object Divider : EpubBlock
}

data class EpubInlineRun(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val monospace: Boolean = false
)
