package com.readawake.reader.domain

class PageJumpHistory(
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES
) {
    private val entries = mutableListOf<Int>()
    private var cursor: Int = -1

    val canGoBack: Boolean
        get() = cursor > 0

    val canGoForward: Boolean
        get() = cursor in 0 until entries.lastIndex

    val currentPage: Int?
        get() = entries.getOrNull(cursor)

    val size: Int
        get() = entries.size

    fun recordJump(fromPage: Int, toPage: Int) {
        if (fromPage == toPage || fromPage < 0 || toPage < 0) return

        // Discard forward redo branch if user jumps from an earlier history step
        while (entries.size > cursor + 1) {
            entries.removeAt(entries.lastIndex)
        }

        if (entries.isEmpty()) {
            entries.add(fromPage)
        } else if (entries.last() != fromPage) {
            entries.add(fromPage)
        }

        entries.add(toPage)

        while (entries.size > maxEntries) {
            entries.removeAt(0)
        }
        cursor = entries.lastIndex
    }

    fun goBack(): Int? {
        if (!canGoBack) return null
        cursor--
        return entries[cursor]
    }

    fun goForward(): Int? {
        if (!canGoForward) return null
        cursor++
        return entries[cursor]
    }

    fun clear() {
        entries.clear()
        cursor = -1
    }

    companion object {
        const val DEFAULT_MAX_ENTRIES = 50
    }
}
