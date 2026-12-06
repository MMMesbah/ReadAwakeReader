package com.readawake.reader.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.data.local.HighlightEntity
import com.readawake.reader.ui.theme.ReadingPalette
import com.readawake.reader.ui.theme.toBackgroundColor
import com.readawake.reader.ui.theme.toSwatchColor
import kotlinx.coroutines.delay

private enum class WorkspaceTabFilter(val label: String) {
    ALL("All"),
    BOOKMARKS("Notes"),
    HIGHLIGHTS("Highlights")
}

private sealed class WorkspaceNoteEntry {
    abstract val key: String
    abstract val pageIndex: Int

    data class BookmarkEntry(val bookmark: BookmarkEntity) : WorkspaceNoteEntry() {
        override val key: String = "ws_bm_${bookmark.id}"
        override val pageIndex: Int = bookmark.pageIndex
    }

    data class HighlightEntry(val highlight: HighlightEntity) : WorkspaceNoteEntry() {
        override val key: String = "ws_hl_${highlight.id}"
        override val pageIndex: Int = highlight.chapterOrPageIndex
    }
}

@Composable
fun StudyWorkspacePanel(
    isSidePane: Boolean,
    isExpandedPortrait: Boolean,
    onToggleExpandPortrait: () -> Unit,
    onClose: () -> Unit,
    isEpub: Boolean,
    currentPage: Int,
    currentLocationLabel: String,
    bookmarks: List<BookmarkEntity>,
    highlights: List<HighlightEntity>,
    palette: ReadingPalette,
    onSaveNoteForCurrentPage: (String) -> Unit,
    onUpdateBookmarkNote: (bookmarkId: Long, note: String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onJumpToLocation: (Int) -> Unit,
    onEditHighlight: (HighlightEntity) -> Unit,
    onDeleteHighlight: (Long) -> Unit,
    onTurnBookmarkToFlashcard: (BookmarkEntity) -> Unit,
    onTurnHighlightToFlashcard: (HighlightEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val unit = if (isEpub) "Ch." else "Page"
    val currentBookmark = remember(bookmarks, currentPage) {
        bookmarks.firstOrNull { it.pageIndex == currentPage }
    }
    var draftNote by remember(currentPage, currentBookmark?.id, currentBookmark?.note) {
        mutableStateOf(currentBookmark?.note.orEmpty())
    }
    var justSaved by remember { mutableStateOf(false) }
    var filterTab by remember { mutableStateOf(WorkspaceTabFilter.ALL) }
    var editingBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }
    var entryPendingDelete by remember { mutableStateOf<WorkspaceNoteEntry?>(null) }

    LaunchedEffect(justSaved) {
        if (justSaved) {
            delay(1_400L)
            justSaved = false
        }
    }

    val entries = remember(bookmarks, highlights, filterTab) {
        val raw = buildList {
            if (filterTab == WorkspaceTabFilter.ALL || filterTab == WorkspaceTabFilter.BOOKMARKS) {
                bookmarks.forEach { add(WorkspaceNoteEntry.BookmarkEntry(it)) }
            }
            if (filterTab == WorkspaceTabFilter.ALL || filterTab == WorkspaceTabFilter.HIGHLIGHTS) {
                highlights.forEach { add(WorkspaceNoteEntry.HighlightEntry(it)) }
            }
        }
        raw.sortedBy { it.pageIndex }
    }

    Surface(
        color = palette.surface,
        contentColor = palette.textPrimary,
        tonalElevation = 2.dp,
        shadowElevation = if (isSidePane) 2.dp else 10.dp,
        shape = if (isSidePane) {
            RoundedCornerShape(0.dp)
        } else {
            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        },
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Study Notes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = currentLocationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isSidePane) {
                    IconButton(onClick = onToggleExpandPortrait, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (isExpandedPortrait) {
                                Icons.Outlined.ExpandMore
                            } else {
                                Icons.Outlined.ExpandLess
                            },
                            contentDescription = if (isExpandedPortrait) {
                                "Shrink study notes panel"
                            } else {
                                "Expand study notes panel"
                            },
                            tint = palette.textPrimary
                        )
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Study Notes",
                        tint = palette.textSecondary
                    )
                }
            }

            HorizontalDivider(color = palette.divider)

            // Quick Current-Page Note Composer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                OutlinedTextField(
                    value = draftNote,
                    onValueChange = {
                        draftNote = it
                        justSaved = false
                    },
                    label = { Text("Note for $unit ${currentPage + 1}") },
                    placeholder = { Text("Jot down key takeaways for this page...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val hasChanges = draftNote.trim() != (currentBookmark?.note?.trim().orEmpty())
                    Text(
                        text = when {
                            justSaved -> "Saved to $unit ${currentPage + 1}"
                            currentBookmark != null -> "Bookmarked"
                            else -> "Saves bookmark + note"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (justSaved) palette.accent else palette.textSecondary
                    )
                    FilledTonalButton(
                        onClick = {
                            onSaveNoteForCurrentPage(draftNote.trim())
                            justSaved = true
                        },
                        enabled = (draftNote.isNotBlank() || currentBookmark != null) && hasChanges,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        if (justSaved) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(if (currentBookmark != null) "Update Note" else "Save Note")
                    }
                }
            }

            // Filter Pills (FlowRow prevents clipping on narrow split panes)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                WorkspaceTabFilter.entries.forEach { tab ->
                    val count = when (tab) {
                        WorkspaceTabFilter.ALL -> bookmarks.size + highlights.size
                        WorkspaceTabFilter.BOOKMARKS -> bookmarks.size
                        WorkspaceTabFilter.HIGHLIGHTS -> highlights.size
                    }
                    FilterChip(
                        selected = filterTab == tab,
                        onClick = { filterTab = tab },
                        label = {
                            Text(
                                text = "${tab.label} ($count)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Book Notes & Highlights List
            if (entries.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(20.dp)
                ) {
                    Text(
                        text = if (isEpub) {
                            "No notes or highlights yet. Save a note above or long-press any paragraph to highlight."
                        } else {
                            "No notes yet for this book. Save a note above to anchor it to Page ${currentPage + 1}."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(entries, key = { it.key }) { entry ->
                        val isActivePage = entry.pageIndex == currentPage
                        when (entry) {
                            is WorkspaceNoteEntry.BookmarkEntry -> {
                                WorkspaceBookmarkCard(
                                    bookmark = entry.bookmark,
                                    unit = unit,
                                    isCurrentPage = isActivePage,
                                    palette = palette,
                                    onClick = { onJumpToLocation(entry.bookmark.pageIndex) },
                                    onEdit = { editingBookmark = entry.bookmark },
                                    onFlashcard = { onTurnBookmarkToFlashcard(entry.bookmark) },
                                    onDelete = { entryPendingDelete = entry }
                                )
                            }
                            is WorkspaceNoteEntry.HighlightEntry -> {
                                WorkspaceHighlightCard(
                                    highlight = entry.highlight,
                                    unit = unit,
                                    isCurrentPage = isActivePage,
                                    palette = palette,
                                    onClick = { onJumpToLocation(entry.highlight.chapterOrPageIndex) },
                                    onEdit = { onEditHighlight(entry.highlight) },
                                    onFlashcard = { onTurnHighlightToFlashcard(entry.highlight) },
                                    onDelete = { entryPendingDelete = entry }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingBmEdit = editingBookmark
    if (pendingBmEdit != null) {
        var noteDraft by remember(pendingBmEdit) { mutableStateOf(pendingBmEdit.note) }
        AlertDialog(
            onDismissRequest = { editingBookmark = null },
            title = { Text("Edit $unit ${pendingBmEdit.pageIndex + 1} Note") },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("Study note") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateBookmarkNote(pendingBmEdit.id, noteDraft.trim())
                        editingBookmark = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingBookmark = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    val pendingDelete = entryPendingDelete
    if (pendingDelete != null) {
        val label = when (pendingDelete) {
            is WorkspaceNoteEntry.BookmarkEntry -> "this bookmark & note"
            is WorkspaceNoteEntry.HighlightEntry -> "this highlight"
        }
        AlertDialog(
            onDismissRequest = { entryPendingDelete = null },
            title = { Text("Delete Item") },
            text = { Text("Are you sure you want to delete $label?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (pendingDelete) {
                            is WorkspaceNoteEntry.BookmarkEntry -> onDeleteBookmark(pendingDelete.bookmark.id)
                            is WorkspaceNoteEntry.HighlightEntry -> onDeleteHighlight(pendingDelete.highlight.id)
                        }
                        entryPendingDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { entryPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun WorkspaceBookmarkCard(
    bookmark: BookmarkEntity,
    unit: String,
    isCurrentPage: Boolean,
    palette: ReadingPalette,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onFlashcard: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = palette.background),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isCurrentPage) {
                    Modifier.border(1.5.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Bookmark,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "$unit ${bookmark.pageIndex + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
                if (bookmark.chapterTitle.isNotBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = bookmark.chapterTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit note",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onFlashcard, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Style,
                        contentDescription = "Turn into flashcard",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete note",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (bookmark.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = bookmark.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary
                )
            }
        }
    }
}

@Composable
private fun WorkspaceHighlightCard(
    highlight: HighlightEntity,
    unit: String,
    isCurrentPage: Boolean,
    palette: ReadingPalette,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onFlashcard: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = palette.background),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isCurrentPage) {
                    Modifier.border(1.5.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(highlight.colorKey.toSwatchColor())
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${highlight.colorKey.meaning} · $unit ${highlight.chapterOrPageIndex + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit highlight",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onFlashcard, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Style,
                        contentDescription = "Turn into flashcard",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete highlight",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = highlight.colorKey.toBackgroundColor(palette.isDark),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "“${highlight.selectedText}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(8.dp)
                )
            }
            if (highlight.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Note: ${highlight.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}