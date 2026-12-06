package com.readawake.reader.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.readawake.reader.data.preferences.ReadingRulerStyle
import com.readawake.reader.ui.theme.ReadingPalette
import kotlin.math.roundToInt

@Composable
fun ReadingRulerOverlay(
    style: ReadingRulerStyle,
    positionFraction: Float,
    bandHeightDp: Float,
    opacity: Float,
    palette: ReadingPalette,
    showQuickControls: Boolean,
    onPositionFractionChange: (Float) -> Unit,
    onPositionDragFinished: (Float) -> Unit,
    onToggleQuickControls: () -> Unit,
    onStyleChange: (ReadingRulerStyle) -> Unit,
    onBandHeightChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onDisableRuler: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var containerHeightPx by remember { mutableIntStateOf(1600) }
    var liveFraction by remember(positionFraction) {
        mutableFloatStateOf(positionFraction.coerceIn(0.10f, 0.90f))
    }

    val bandHeightPx = with(density) { bandHeightDp.dp.toPx() }
    val halfBandPx = bandHeightPx / 2f
    val handleSizePx = with(density) { 40.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerHeightPx = it.height.coerceAtLeast(1) }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val h = size.height
            val w = size.width
            val centerY = (liveFraction * h).coerceIn(0f, h)
            val scrimColor = Color.Black.copy(alpha = opacity.coerceIn(0.15f, 0.80f))

            when (style) {
                ReadingRulerStyle.FOCUS_STRIP -> {
                    val topEdge = (centerY - halfBandPx).coerceAtLeast(0f)
                    val bottomEdge = (centerY + halfBandPx).coerceAtMost(h)
                    if (topEdge > 0f) {
                        drawRect(
                            color = scrimColor,
                            topLeft = Offset.Zero,
                            size = Size(w, topEdge)
                        )
                    }
                    if (bottomEdge < h) {
                        drawRect(
                            color = scrimColor,
                            topLeft = Offset(0f, bottomEdge),
                            size = Size(w, h - bottomEdge)
                        )
                    }
                    val guideColor = palette.accent.copy(alpha = 0.7f)
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, topEdge),
                        end = Offset(w, topEdge),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, bottomEdge),
                        end = Offset(w, bottomEdge),
                        strokeWidth = 2.dp.toPx()
                    )
                }
                ReadingRulerStyle.UNDERLINE_GUIDE -> {
                    val lineAlpha = (opacity + 0.35f).coerceIn(0.45f, 1.0f)
                    drawLine(
                        color = palette.accent.copy(alpha = lineAlpha),
                        start = Offset(0f, centerY),
                        end = Offset(w, centerY),
                        strokeWidth = 3.5.dp.toPx()
                    )
                }
                ReadingRulerStyle.TOP_DIMMER -> {
                    if (centerY > 0f) {
                        drawRect(
                            color = scrimColor,
                            topLeft = Offset.Zero,
                            size = Size(w, centerY)
                        )
                    }
                    drawLine(
                        color = palette.accent.copy(alpha = 0.75f),
                        start = Offset(0f, centerY),
                        end = Offset(w, centerY),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
        }

        // Draggable Ruler Handle on the right edge (scroll gestures pass everywhere else)
        val handleY = ((liveFraction * containerHeightPx) - handleSizePx / 2f)
            .roundToInt()
            .coerceIn(0, (containerHeightPx - handleSizePx.roundToInt()).coerceAtLeast(0))

        Surface(
            color = palette.surface.copy(alpha = 0.92f),
            contentColor = palette.accent,
            shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(0, handleY) }
                .pointerInput(containerHeightPx) {
                    detectVerticalDragGestures(
                        onDragEnd = { onPositionDragFinished(liveFraction) },
                        onDragCancel = { onPositionDragFinished(liveFraction) }
                    ) { change, dragAmount ->
                        change.consume()
                        val delta = dragAmount / containerHeightPx.coerceAtLeast(1)
                        val next = (liveFraction + delta).coerceIn(0.10f, 0.90f)
                        liveFraction = next
                        onPositionFractionChange(next)
                    }
                }
                .clickable { onToggleQuickControls() }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DragHandle,
                    contentDescription = "Drag reading ruler",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Ruler options",
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (showQuickControls) {
            Surface(
                color = palette.surface.copy(alpha = 0.97f),
                contentColor = palette.textPrimary,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(top = 68.dp, start = 16.dp, end = 16.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Reading Ruler",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    liveFraction = 0.50f
                                    onPositionFractionChange(0.50f)
                                    onPositionDragFinished(0.50f)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CenterFocusWeak,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Center")
                            }
                            IconButton(
                                onClick = onToggleQuickControls,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Hide ruler controls",
                                    tint = palette.accent
                                )
                            }
                            IconButton(
                                onClick = onDisableRuler,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Turn off reading ruler",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ReadingRulerStyle.entries.forEach { entry ->
                            FilterChip(
                                selected = style == entry,
                                onClick = { onStyleChange(entry) },
                                label = {
                                    Text(
                                        text = when (entry) {
                                            ReadingRulerStyle.FOCUS_STRIP -> "Focus"
                                            ReadingRulerStyle.UNDERLINE_GUIDE -> "Underline"
                                            ReadingRulerStyle.TOP_DIMMER -> "Dim Top"
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (style == ReadingRulerStyle.FOCUS_STRIP) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Band Height", style = MaterialTheme.typography.labelMedium)
                            Text(
                                "${bandHeightDp.roundToInt()} dp",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent
                            )
                        }
                        Slider(
                            value = bandHeightDp.coerceIn(32f, 180f),
                            onValueChange = onBandHeightChange,
                            valueRange = 32f..180f
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (style == ReadingRulerStyle.UNDERLINE_GUIDE) "Line Visibility" else "Dim Opacity",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "${(opacity * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent
                        )
                    }
                    Slider(
                        value = opacity.coerceIn(0.15f, 0.80f),
                        onValueChange = onOpacityChange,
                        valueRange = 0.15f..0.80f
                    )
                }
            }
        }
    }
}