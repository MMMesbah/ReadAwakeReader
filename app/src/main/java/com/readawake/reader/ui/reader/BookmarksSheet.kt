package com.readawake.reader.ui.reader

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.ui.theme.ReadingPalette
import java.text.DateFormat
import java.util.Date

@Composable
fun BookmarksSheetContent(
    bookTitle: String,
    isEpub: Boolean,
    currentPage: Int,
    currentChapterTitle: String,
    bookmarks: List<BookmarkEntity>,
    palette: ReadingPalette,
    onJumpToBookmark: (BookmarkEntity) -> Unit,
    onSaveNoteForPage: (pageIndex: Int, chapterTitle: String, note: String) -> Unit,
    onUpdateBookmarkNote: (bookmarkId: Long, note: String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onTurnIntoFlashcard: (BookmarkEntity) -> Unit
) {
    val context = LocalContext.current
    var editingBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }
    var bookmarkPendingDelete by remember { mutableStateOf<BookmarkEntity?>(null) }
    var addingNoteForCurrentPage by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Bookmarks & Notes",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            FilledTonalButton(
                onClick = {
                    val existing = bookmarks.firstOrNull { it.pageIndex == currentPage }
                    if (existing != null) {
                        editingBookmark = existing
                    } else {
                        addingNoteForCurrentPage = true
                    }
                },
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Note")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = palette.divider)

        if (bookmarks.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 36.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.Bookmarks,
                        contentDescription = null,
                        tint = palette.textSecondary.copy(alpha = 0.7f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No bookmarks yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap the bookmark icon in the top bar or \"Add Note\" above to save study notes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                items(bookmarks, key = { it.id }) { bookmark ->
                    BookmarkItemCard(
                        bookmark = bookmark,
                        isEpub = isEpub,
                        palette = palette,
                        onClick = { onJumpToBookmark(bookmark) },
                        onEdit = { editingBookmark = bookmark },
                        onShare = {
                            shareBookmark(
                                context = context,
                                bookTitle = bookTitle,
                                isEpub = isEpub,
                                bookmark = bookmark
                            )
                        },
                        onTurnIntoFlashcard = { onTurnIntoFlashcard(bookmark) },
                        onDelete = { bookmarkPendingDelete = bookmark }
                    )
                }
            }
        }
    }

    val pendingEdit = editingBookmark
    if (pendingEdit != null) {
        StudyNoteDialog(
            title = "Edit Study Note",
            initialNote = pendingEdit.note,
            locationLabel = formatBookmarkLocation(isEpub, pendingEdit.pageIndex, pendingEdit.chapterTitle),
            onDismiss = { editingBookmark = null },
            onSave = { updatedNote ->
                onUpdateBookmarkNote(pendingEdit.id, updatedNote.trim())
                editingBookmark = null
            }
        )
    }

    if (addingNoteForCurrentPage) {
        StudyNoteDialog(
            title = "Bookmark & Study Note",
            initialNote = "",
            locationLabel = formatBookmarkLocation(isEpub, currentPage, currentChapterTitle),
            onDismiss = { addingNoteForCurrentPage = false },
            onSave = { noteText ->
                onSaveNoteForPage(currentPage, currentChapterTitle, noteText.trim())
                addingNoteForCurrentPage = false
            }
        )
    }

    val pendingDelete = bookmarkPendingDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { bookmarkPendingDelete = null },
            title = { Text("Delete Bookmark") },
            text = {
                Text("Remove bookmark for ${formatBookmarkLocation(isEpub, pendingDelete.pageIndex, pendingDelete.chapterTitle)}?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBookmark(pendingDelete.id)
                        bookmarkPendingDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { bookmarkPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BookmarkItemCard(
    bookmark: BookmarkEntity,
    isEpub: Boolean,
    palette: ReadingPalette,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onTurnIntoFlashcard: () -> Unit,
    onDelete: () -> Unit
) {
    val unit = if (isEpub) "Ch." else "Page"
    val dateLabel = remember(bookmark.createdAt) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(bookmark.createdAt))
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = palette.background),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = palette.accent.copy(alpha = 0.16f),
                    contentColor = palette.accent,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "$unit ${bookmark.pageIndex + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (bookmark.chapterTitle.isNotBlank()) {
                        Text(
                            text = bookmark.chapterTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }

            if (bookmark.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = bookmark.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = palette.divider.copy(alpha = 0.5f))

            Row(
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit note",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onTurnIntoFlashcard, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Style,
                        contentDescription = "Turn into flashcard",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share bookmark",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete bookmark",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyNoteDialog(
    title: String,
    initialNote: String,
    locationLabel: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var noteText by remember { mutableStateOf(initialNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(
                    text = locationLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Study note") },
                    placeholder = { Text("Write a summary, quote, or reminder...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(noteText) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun formatBookmarkLocation(isEpub: Boolean, pageIndex: Int, chapterTitle: String): String {
    val unit = if (isEpub) "Chapter" else "Page"
    return if (chapterTitle.isNotBlank() && !chapterTitle.equals("$unit ${pageIndex + 1}", ignoreCase = true)) {
        "$unit ${pageIndex + 1} · $chapterTitle"
    } else {
        "$unit ${pageIndex + 1}"
    }
}

private fun shareBookmark(
    context: Context,
    bookTitle: String,
    isEpub: Boolean,
    bookmark: BookmarkEntity
) {
    val location = formatBookmarkLocation(isEpub, bookmark.pageIndex, bookmark.chapterTitle)
    val shareText = buildString {
        append(bookTitle)
        append("\n")
        append(location)
        if (bookmark.note.isNotBlank()) {
            append("\n\nNote:\n")
            append(bookmark.note)
        }
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "$bookTitle — $location")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share Bookmark"))
}