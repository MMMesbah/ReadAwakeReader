package com.readawake.reader.domain

import com.readawake.reader.data.local.BookFormat
import kotlin.math.abs

data class BookCoverStyle(
    val startArgb: Long,
    val endArgb: Long,
    val contentArgb: Long
)

object BookCoverStyleMapper {

    private val lightCoverPairs: List<Pair<Long, Long>> = listOf(
        0xFF3E5C76L to 0xFF283E52L, // Slate Indigo
        0xFF9C543EL to 0xFF753B29L, // Muted Terracotta
        0xFF4A6B56L to 0xFF324B3BL, // Forest Sage
        0xFF6B4C6BL to 0xFF4A334AL, // Dusty Plum
        0xFF3A6A6EL to 0xFF264A4DL, // Deep Teal
        0xFF8C6639L to 0xFF654723L, // Warm Ochre
        0xFF4F5579L to 0xFF343854L, // Editorial Navy
        0xFF7E524CL to 0xFF593733L  // Rosewood
    )

    private val darkCoverPairs: List<Pair<Long, Long>> = listOf(
        0xFF2D455BL to 0xFF1C2C3BL,
        0xFF7B412FL to 0xFF562B1EL,
        0xFF385342L to 0xFF23362AL,
        0xFF543B54L to 0xFF382638L,
        0xFF2B5255L to 0xFF1B3639L,
        0xFF6E4F2BL to 0xFF4A341AL,
        0xFF3C415FL to 0xFF25293EL,
        0xFF613E39L to 0xFF412824L
    )

    fun coverStyleFor(
        title: String,
        format: BookFormat,
        isDarkTheme: Boolean
    ): BookCoverStyle {
        val pool = if (isDarkTheme) darkCoverPairs else lightCoverPairs
        val seed = abs(title.trim().lowercase().hashCode() + format.ordinal * 31)
        val (start, end) = pool[seed % pool.size]
        val content = if (isDarkTheme) 0xFFF3EFE8L else 0xFFFAF8F4L
        return BookCoverStyle(
            startArgb = start,
            endArgb = end,
            contentArgb = content
        )
    }

    fun monogramForTitle(title: String): String {
        val tokens = title.trim()
            .split(Regex("\\s+"))
            .filter { token -> token.any { it.isLetterOrDigit() } }
        return when {
            tokens.isEmpty() -> "RB"
            tokens.size == 1 -> tokens[0].filter { it.isLetterOrDigit() }.take(2).uppercase().ifEmpty { "RB" }
            else -> {
                val c1 = tokens[0].firstOrNull { it.isLetterOrDigit() }
                val c2 = tokens[1].firstOrNull { it.isLetterOrDigit() }
                listOfNotNull(c1, c2).joinToString("").uppercase().ifEmpty { "RB" }
            }
        }
    }
}
