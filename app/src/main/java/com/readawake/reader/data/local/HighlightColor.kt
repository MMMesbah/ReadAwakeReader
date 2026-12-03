package com.readawake.reader.data.local

enum class HighlightColor(
    val label: String,
    val meaning: String
) {
    YELLOW("Yellow", "Important"),
    GREEN("Green", "Key Concept"),
    BLUE("Blue", "Definition"),
    PINK("Pink", "Exam Prep")
}
