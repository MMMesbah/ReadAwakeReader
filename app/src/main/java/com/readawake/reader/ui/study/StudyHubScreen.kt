package com.readawake.reader.ui.study

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.domain.StudyHubItem
import com.readawake.reader.domain.StudyHubTypeFilter
import com.readawake.reader.ui.theme.toBackgroundColor
import com.readawake.reader.ui.theme.toSwatchColor
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyHubScreen(
    viewModel: StudyHubViewModel,
    onNavigateBack: () -> Unit,
    onOpenBookAtLocation: (bookId: Long, pageOrChapterIndex: Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()

    var bookMenuExpanded by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<StudyHubItem?>(null) }

    val selectedBookLabel = remember(uiState.selectedBookId, uiState.availableBooks) {
        uiState.availableBooks.firstOrNull { it.id == uiState.selectedBookId }?.title ?: "All Books"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Study Hub")
                        Text(
                            text = "${uiState.items.size} of ${uiState.totalCount} items",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::toggleSortOrder) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Sort,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(uiState.sortOrder.label)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                placeholder = { Text("Search notes, highlights, books...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                            Icon(imageVector = Icons.Filled.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Type & Book Filter Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(StudyHubTypeFilter.entries) { filter ->
                    FilterChip(
                        selected = uiState.typeFilter == filter,
                        onClick = { viewModel.onTypeFilterSelected(filter) },
                        label = { Text(filter.label) }
                    )
                }

                item {
                    Box {
                        FilterChip(
                            selected = uiState.selectedBookId != null,
                            onClick = { bookMenuExpanded = true },
                            label = {
                                Text(
                                    text = selectedBookLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.ArrowDropDown,
                                    contentDescription = "Filter by book"
                                )
                            }
                        )
                        DropdownMenu(
                            expanded = bookMenuExpanded,
                            onDismissRequest = { bookMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Books") },
                                onClick = {
                                    bookMenuExpanded = false
                                    viewModel.onBookSelected(null)
                                }
                            )
                            uiState.availableBooks.forEach { book ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = book.title,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    onClick = {
                                        bookMenuExpanded = false
                                        viewModel.onBookSelected(book.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Highlight Color Filter Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HighlightColor.entries) { color ->
                    val selected = uiState.selectedColor == color
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.onColorSelected(color) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(color.toSwatchColor())
                            )
                        },
                        label = { Text(color.meaning) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (uiState.items.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesomeMotion,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (uiState.totalCount == 0) {
                                "Your Study Hub is empty"
                            } else {
                                "No matching highlights or bookmarks"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (uiState.totalCount == 0) {
                                "Bookmark pages or long-press paragraphs in EPUB/TXT books to highlight and take study notes."
                            } else {
                                "Try clearing your search or changing filters."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.items, key = { it.key }) { item ->
                        StudyHubItemCard(
                            item = item,
                            isDark = isSystemDark,
                            onClick = {
                                onOpenBookAtLocation(item.bookId, item.pageOrChapterIndex)
                            },
                            onEditNote = { editingItem = item },
                            onShare = { shareStudyItem(context, item) },
                            onDelete = { viewModel.deleteItem(item) }
                        )
                    }
                }
            }
        }
    }

    val pendingEdit = editingItem
    if (pendingEdit != null) {
        EditStudyNoteDialog(
            initialNote = pendingEdit.note,
            title = "Edit Study Note",
            onDismiss = { editingItem = null },
            onSave = { updated ->
                viewModel.updateNote(pendingEdit, updated)
                editingItem = null
            }
        )
    }
}

@Composable
private fun StudyHubItemCard(
    item: StudyHubItem,
    isDark: Boolean,
    onClick: () -> Unit,
    onEditNote: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val unit = if (item.bookFormat == BookFormat.EPUB) "Ch." else "Page"
    val dateText = remember(item.createdAt) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(item.createdAt))
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                when (item) {
                    is StudyHubItem.BookmarkItem -> {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Bookmark · $unit ${item.pageOrChapterIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    is StudyHubItem.HighlightItem -> {
                        val color = item.highlight.colorKey
                        Surface(
                            color = color.toBackgroundColor(isDark),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(color.toSwatchColor())
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "${color.meaning} · $unit ${item.pageOrChapterIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = onEditNote, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit note",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onShare, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = item.bookTitle,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            when (item) {
                is StudyHubItem.BookmarkItem -> {
                    if (item.bookmark.chapterTitle.isNotBlank()) {
                        Text(
                            text = item.bookmark.chapterTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                is StudyHubItem.HighlightItem -> {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = item.highlight.colorKey.toBackgroundColor(isDark),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "“${item.highlight.selectedText}”",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            if (item.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Note: ${item.note}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditStudyNoteDialog(
    initialNote: String,
    title: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var noteText by remember { mutableStateOf(initialNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Study note") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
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

private fun shareStudyItem(context: Context, item: StudyHubItem) {
    val unit = if (item.bookFormat == BookFormat.EPUB) "Chapter" else "Page"
    val location = "$unit ${item.pageOrChapterIndex + 1}"
    val text = buildString {
        append(item.bookTitle)
        append(" — ")
        append(location)
        when (item) {
            is StudyHubItem.BookmarkItem -> {
                if (item.bookmark.chapterTitle.isNotBlank()) {
                    append(" (")
                    append(item.bookmark.chapterTitle)
                    append(")")
                }
            }
            is StudyHubItem.HighlightItem -> {
                append("\n\n\"")
                append(item.highlight.selectedText)
                append("\"")
            }
        }
        if (item.note.isNotBlank()) {
            append("\n\nNote:\n")
            append(item.note)
        }
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${item.bookTitle} ($location)")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share Study Note"))
}
