package com.readawake.reader.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.data.preferences.ReadingTheme

val LightPrimary = Color(0xFF2B4C7E)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD8E4F7)
val LightOnPrimaryContainer = Color(0xFF0E2342)
val LightSecondary = Color(0xFFA85C2A)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFF9E3CE)
val LightOnSecondaryContainer = Color(0xFF381B05)
val LightBackground = Color(0xFFF7F5EF)
val LightOnBackground = Color(0xFF1C1B19)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF1C1B19)
val LightSurfaceVariant = Color(0xFFECE8DD)
val LightOnSurfaceVariant = Color(0xFF56514A)
val LightSurfaceContainerLow = Color(0xFFFBF9F4)
val LightSurfaceContainer = Color(0xFFF1EDE3)
val LightSurfaceContainerHigh = Color(0xFFE9E4D8)
val LightOutline = Color(0xFF847E74)

val DarkPrimary = Color(0xFFA8C5F0)
val DarkOnPrimary = Color(0xFF0F2D54)
val DarkPrimaryContainer = Color(0xFF1F385B)
val DarkOnPrimaryContainer = Color(0xFFD8E4F7)
val DarkSecondary = Color(0xFFE7B374)
val DarkOnSecondary = Color(0xFF422707)
val DarkSecondaryContainer = Color(0xFF523819)
val DarkOnSecondaryContainer = Color(0xFFF9E3CE)
val DarkBackground = Color(0xFF101216)
val DarkOnBackground = Color(0xFFECEAE4)
val DarkSurface = Color(0xFF181B21)
val DarkOnSurface = Color(0xFFECEAE4)
val DarkSurfaceVariant = Color(0xFF232730)
val DarkOnSurfaceVariant = Color(0xFFB5B2AA)
val DarkSurfaceContainerLow = Color(0xFF15181D)
val DarkSurfaceContainer = Color(0xFF1C2027)
val DarkSurfaceContainerHigh = Color(0xFF252A33)
val DarkOutline = Color(0xFF5A5F6B)

data class ReadingPalette(
    val theme: ReadingTheme,
    val background: Color,
    val surface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val divider: Color,
    val isDark: Boolean
)

fun ReadingTheme.toPalette(): ReadingPalette = when (this) {
    ReadingTheme.DAY -> ReadingPalette(
        theme = this,
        background = Color(0xFFFAF9F6),
        surface = Color(0xFFF0EDE5),
        textPrimary = Color(0xFF1C1B1F),
        textSecondary = Color(0xFF5D5954),
        accent = Color(0xFF234B6E),
        divider = Color(0xFFDCD6CA),
        isDark = false
    )
    ReadingTheme.SEPIA -> ReadingPalette(
        theme = this,
        background = Color(0xFFF4ECD8),
        surface = Color(0xFFE7DBC0),
        textPrimary = Color(0xFF3E2F20),
        textSecondary = Color(0xFF6C5842),
        accent = Color(0xFF8A5226),
        divider = Color(0xFFD4C4A1),
        isDark = false
    )
    ReadingTheme.DARK -> ReadingPalette(
        theme = this,
        background = Color(0xFF18181C),
        surface = Color(0xFF24252B),
        textPrimary = Color(0xFFDCDCE0),
        textSecondary = Color(0xFF9898A2),
        accent = Color(0xFF9EC5EA),
        divider = Color(0xFF353740),
        isDark = true
    )
    ReadingTheme.AMOLED -> ReadingPalette(
        theme = this,
        background = Color(0xFF000000),
        surface = Color(0xFF111114),
        textPrimary = Color(0xFFE2E2E6),
        textSecondary = Color(0xFF8C8C96),
        accent = Color(0xFF9EC5EA),
        divider = Color(0xFF26262C),
        isDark = true
    )
}

fun pdfColorFilterFor(theme: ReadingTheme): ColorFilter? = when (theme) {
    ReadingTheme.DAY -> null
    ReadingTheme.SEPIA -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.957f, 0f, 0f, 0f, 0f,
                0f, 0.925f, 0f, 0f, 0f,
                0f, 0f, 0.847f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    ReadingTheme.DARK -> {
        val s = 0.7686f
        val offset = 220f
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    s * 0.402f, s * -1.174f, s * -0.228f, 0f, offset,
                    s * -0.598f, s * -0.174f, s * -0.228f, 0f, offset,
                    s * -0.598f, s * -1.174f, s * 0.772f, 0f, offset,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    ReadingTheme.AMOLED -> {
        val s = 0.902f
        val offset = 230f
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    s * 0.402f, s * -1.174f, s * -0.228f, 0f, offset,
                    s * -0.598f, s * -0.174f, s * -0.228f, 0f, offset,
                    s * -0.598f, s * -1.174f, s * 0.772f, 0f, offset,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
}

fun HighlightColor.toBackgroundColor(isDark: Boolean): Color = when (this) {
    HighlightColor.YELLOW -> if (isDark) Color(0xFF7D6900).copy(alpha = 0.56f) else Color(0xFFFFF176).copy(alpha = 0.78f)
    HighlightColor.GREEN -> if (isDark) Color(0xFF1E5E24).copy(alpha = 0.56f) else Color(0xFFC8E6C9).copy(alpha = 0.82f)
    HighlightColor.BLUE -> if (isDark) Color(0xFF114B8C).copy(alpha = 0.56f) else Color(0xFFBBDEFB).copy(alpha = 0.82f)
    HighlightColor.PINK -> if (isDark) Color(0xFF88124B).copy(alpha = 0.56f) else Color(0xFFF8BBD0).copy(alpha = 0.82f)
}

fun HighlightColor.toSwatchColor(): Color = when (this) {
    HighlightColor.YELLOW -> Color(0xFFFBC02D)
    HighlightColor.GREEN -> Color(0xFF43A047)
    HighlightColor.BLUE -> Color(0xFF1E88E5)
    HighlightColor.PINK -> Color(0xFFE91E63)
}
