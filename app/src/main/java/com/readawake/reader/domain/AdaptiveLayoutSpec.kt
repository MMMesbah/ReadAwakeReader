package com.readawake.reader.domain

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppWindowSizeClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

data class AdaptiveLayoutSpec(
    val widthDp: Float,
    val windowSizeClass: AppWindowSizeClass,
    val isUltraCompactPhone: Boolean,
    val useNavigationRail: Boolean,
    val horizontalPaddingDp: Int,
    val bookshelfGridColumns: Int,
    val useAdaptiveBookshelfGrid: Boolean,
    val statsKpiColumns: Int,
    val flashcardDeckColumns: Int,
    val isSplitStudyWorkspaceSupported: Boolean,
    val isDualPagePdfSupported: Boolean,
    val maxFormContentWidthDp: Int,
    val readerMaxLineWidthDp: Int
) {
    companion object {
        const val MEDIUM_BREAKPOINT_DP = 600f
        const val EXPANDED_BREAKPOINT_DP = 840f
        const val ULTRA_COMPACT_PHONE_DP = 340f
        const val TABLET_LINE_MEASURE_DP = 760
        const val EXPANDED_MAX_CONTENT_DP = 800

        fun fromWidthDp(widthDp: Float): AdaptiveLayoutSpec {
            val safeWidth = widthDp.coerceAtLeast(240f)
            val sizeClass = when {
                safeWidth >= EXPANDED_BREAKPOINT_DP -> AppWindowSizeClass.EXPANDED
                safeWidth >= MEDIUM_BREAKPOINT_DP -> AppWindowSizeClass.MEDIUM
                else -> AppWindowSizeClass.COMPACT
            }
            val ultraCompact = safeWidth <= ULTRA_COMPACT_PHONE_DP
            val useRail = sizeClass != AppWindowSizeClass.COMPACT

            val paddingDp = when (sizeClass) {
                AppWindowSizeClass.COMPACT -> if (ultraCompact) 12 else 16
                AppWindowSizeClass.MEDIUM -> 20
                AppWindowSizeClass.EXPANDED -> 24
            }

            val bookshelfCols = when (sizeClass) {
                AppWindowSizeClass.COMPACT -> 2
                AppWindowSizeClass.MEDIUM -> 3
                AppWindowSizeClass.EXPANDED -> (safeWidth / 165f).toInt().coerceIn(4, 5)
            }

            val statsCols = when (sizeClass) {
                AppWindowSizeClass.COMPACT -> 2
                AppWindowSizeClass.MEDIUM -> 2
                AppWindowSizeClass.EXPANDED -> 4
            }

            val deckCols = when (sizeClass) {
                AppWindowSizeClass.COMPACT -> 1
                AppWindowSizeClass.MEDIUM -> 2
                AppWindowSizeClass.EXPANDED -> 2
            }

            val maxFormWidth = when (sizeClass) {
                AppWindowSizeClass.COMPACT -> Int.MAX_VALUE
                AppWindowSizeClass.MEDIUM -> Int.MAX_VALUE
                AppWindowSizeClass.EXPANDED -> EXPANDED_MAX_CONTENT_DP
            }

            val readerMeasure = when (sizeClass) {
                AppWindowSizeClass.COMPACT -> Int.MAX_VALUE
                AppWindowSizeClass.MEDIUM -> TABLET_LINE_MEASURE_DP
                AppWindowSizeClass.EXPANDED -> TABLET_LINE_MEASURE_DP
            }

            return AdaptiveLayoutSpec(
                widthDp = safeWidth,
                windowSizeClass = sizeClass,
                isUltraCompactPhone = ultraCompact,
                useNavigationRail = useRail,
                horizontalPaddingDp = paddingDp,
                bookshelfGridColumns = bookshelfCols,
                useAdaptiveBookshelfGrid = sizeClass == AppWindowSizeClass.EXPANDED,
                statsKpiColumns = statsCols,
                flashcardDeckColumns = deckCols,
                isSplitStudyWorkspaceSupported = sizeClass != AppWindowSizeClass.COMPACT,
                isDualPagePdfSupported = sizeClass == AppWindowSizeClass.EXPANDED,
                maxFormContentWidthDp = maxFormWidth,
                readerMaxLineWidthDp = readerMeasure
            )
        }
    }
}

val LocalAdaptiveLayoutSpec = staticCompositionLocalOf {
    AdaptiveLayoutSpec.fromWidthDp(412f)
}
