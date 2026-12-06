package com.readawake.reader.ui.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.data.local.HighlightEntity
import com.readawake.reader.domain.HighlightAnchorHelper
import com.readawake.reader.ui.theme.ReadingPalette
import com.readawake.reader.ui.theme.toBackgroundColor
import com.readawake.reader.ui.theme.toSwatchColor
import kotlin.math.roundToInt

data class HighlightCreationTarget(
    val chapterOrPageIndex: Int,
    val blockRange: IntRange,
    val blockText: String
)

@Composable
fun CreateHighlightSheetContent(
    target: HighlightCreationTarget,
    palette: ReadingPalette,
    onDismiss: () -> Unit,
    onSave: (startOffset: Int, endOffset: Int, selectedText: String, color: HighlightColor, note: String) -> Unit
) {
    val context = LocalContext.current
    val words = remember(target.blockText) {
        HighlightAnchorHelper.computeWordRanges(target.blockText)
    }
    val maxWordIndex = (words.size - 1).coerceAtLeast(0)

    var selectedColor by remember { mutableStateOf(HighlightColor.YELLOW) }
    var noteText by remember { mutableStateOf("") }
    var wordRange by remember(target.blockText) {
        mutableStateOf(0f..maxWordIndex.toFloat())
    }

    val startWordIdx = wordRange.start.roundToInt().coerceIn(0, maxWordIndex)
    val endWordIdx = wordRange.endInclusive.roundToInt().coerceIn(startWordIdx, maxWordIndex)

    val localStart = words.getOrNull(startWordIdx)?.first ?: 0
    val localEnd = words.getOrNull(endWordIdx)?.last?.plus(1) ?: target.blockText.length
    val selectedExcerpt = target.blockText.substring(
        localStart.coerceIn(0, target.blockText.length),
        localEnd.coerceIn(localStart, target.blockText.length)
    )

    val previewAnnotated = remember(target.blockText, localStart, localEnd, selectedColor, palette.isDark) {
        buildAnnotatedString {
            append(target.blockText)
            if (localStart < localEnd) {
                addStyle(
                    style = SpanStyle(
                        background = selectedColor.toBackgroundColor(palette.isDark)
                    ),
                    start = localStart,
                    end = localEnd
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Highlight & Note",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { copyTextToClipboard(context, selectedExcerpt) },
                    enabled = selectedExcerpt.isNotBlank()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy selected text",
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (words.size > 1) {
                    TextButton(onClick = { wordRange = 0f..maxWordIndex.toFloat() }) {
                        Text("Full")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            color = palette.background,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 170.dp)
        ) {
            Text(
                text = previewAnnotated,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary,
                maxLines = 8,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(12.dp)
            )
        }

        if (words.size > 1) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Adjust Highlight Span (words ${startWordIdx + 1}–${endWordIdx + 1} of ${words.size})",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
            RangeSlider(
                value = wordRange,
                onValueChange = { next -> wordRange = next },
                valueRange = 0f..maxWordIndex.toFloat()
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Highlight Color",
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))

        HighlightColorSelectorRow(
            selectedColor = selectedColor,
            palette = palette,
            onSelectColor = { selectedColor = it }
        )

        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text("Study note (optional)") },
            placeholder = { Text("Add context, key takeaway, or exam reminder...") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                enabled = selectedExcerpt.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                onClick = {
                    val (absStart, absEnd) = HighlightAnchorHelper.toChapterOffsets(
                        blockRange = target.blockRange,
                        localStart = localStart,
                        localEnd = localEnd
                    )
                    onSave(absStart, absEnd, selectedExcerpt, selectedColor, noteText.trim())
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Save")
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun EditHighlightSheetContent(
    highlight: HighlightEntity,
    palette: ReadingPalette,
    onDismiss: () -> Unit,
    onUpdate: (highlightId: Long, color: HighlightColor, note: String) -> Unit,
    onDelete: (highlightId: Long) -> Unit,
    onTurnIntoFlashcard: (HighlightEntity) -> Unit
) {
    val context = LocalContext.current
    var selectedColor by remember(highlight.id) { mutableStateOf(highlight.colorKey) }
    var noteText by remember(highlight.id) { mutableStateOf(highlight.note) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Edit Highlight",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { copyTextToClipboard(context, highlight.selectedText) }) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy highlight",
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                TextButton(onClick = { onDelete(highlight.id) }) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            color = selectedColor.toBackgroundColor(palette.isDark),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = highlight.selectedText,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Highlight Color",
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))

        HighlightColorSelectorRow(
            selectedColor = selectedColor,
            palette = palette,
            onSelectColor = { selectedColor = it }
        )

        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text("Study note") },
            placeholder = { Text("Add or update your note...") },
            minLines = 2,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        FilledTonalButton(
            onClick = { onTurnIntoFlashcard(highlight.copy(colorKey = selectedColor, note = noteText.trim())) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Outlined.Style,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Turn into Flashcard")
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = { onUpdate(highlight.id, selectedColor, noteText.trim()) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Update")
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun HighlightColorSelectorRow(
    selectedColor: HighlightColor,
    palette: ReadingPalette,
    onSelectColor: (HighlightColor) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        HighlightColor.entries.forEach { color ->
            val isSelected = selectedColor == color
            Surface(
                color = if (isSelected) color.toBackgroundColor(palette.isDark) else palette.background,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) color.toSwatchColor() else palette.divider,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectColor(color) }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(color.toSwatchColor())
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = color.meaning,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun copyTextToClipboard(context: Context, text: String) {
    if (text.isBlank()) return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("ReadAwake Highlight", text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}