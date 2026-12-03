package com.readawake.reader.data.preferences

import com.readawake.reader.domain.PdfFitMode
import com.readawake.reader.domain.PdfScrollMode

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class ReadingTheme(val label: String, val shortLabel: String) {
    DAY("Day (Paper White)", "Day"),
    SEPIA("Sepia (Eye-Care Warm)", "Sepia"),
    DARK("Dark", "Dark"),
    AMOLED("AMOLED Black", "AMOLED")
}

enum class ReadingRulerStyle(val label: String) {
    FOCUS_STRIP("Focus Strip"),
    UNDERLINE_GUIDE("Underline Guide"),
    TOP_DIMMER("Top Dimmer")
}

data class ReaderSettings(
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val defaultReadingTheme: ReadingTheme = ReadingTheme.DAY,
    val keepScreenOn: Boolean = true,
    val volumeKeyPaging: Boolean = true,
    val fontSizeSp: Float = 18f,
    val lineSpacingMultiplier: Float = 1.5f,
    val justifiedAlignment: Boolean = true,
    val paragraphIndentDp: Float = 16f,
    val horizontalMarginDp: Float = 20f,
    val autoScrollSpeed: Float = 0.35f,
    val isGridLayout: Boolean = false,
    // Phase 2 settings
    val ttsSpeed: Float = 1.0f,
    val shakeToSpeakEnabled: Boolean = false,
    val readingRulerEnabled: Boolean = false,
    val readingRulerStyle: ReadingRulerStyle = ReadingRulerStyle.FOCUS_STRIP,
    val readingRulerPositionFraction: Float = 0.42f,
    val readingRulerBandHeightDp: Float = 68f,
    val readingRulerOpacity: Float = 0.45f,
    val appLockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricUnlockEnabled: Boolean = false,
    // Phase 3.1 reading goals
    val dailyGoalMinutes: Int = 30,
    val weeklyGoalDays: Int = 5,
    // Phase 3.3 PDF viewing defaults
    val pdfFitMode: PdfFitMode = PdfFitMode.FIT_WIDTH,
    val pdfScrollMode: PdfScrollMode = PdfScrollMode.CONTINUOUS,
    val rememberPdfZoom: Boolean = true
)
