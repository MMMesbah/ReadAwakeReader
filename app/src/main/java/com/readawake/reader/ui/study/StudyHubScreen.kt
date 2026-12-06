package com.readawake.reader.ui.study

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readawake.reader.R
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.LocalAdaptiveLayoutSpec
import com.readawake.reader.domain.StudyHubItem
import com.readawake.reader.domain.StudyHubTypeFilter
import com.readawake.reader.ui.flashcards.FlashcardEditorDialog
import com.readawake.reader.ui.theme.toBackgroundColor
import com.readawake.reader.ui.theme.toSwatchColor
import java.text.DateFormat
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyHubScreen(
    viewModel: StudyHubViewModel,
    onOpenBookAtLocation: (bookId: Long, pageOrChapterIndex: Int) -> Unit,
    onOpenCoverStudio: (coverId: Long?, duplicate: Boolean) -> Unit = { _, _ -> },
    onNavigateBack: (() -> Unit)? = null,
    onOpenFlashcards: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()
    val snackbarHostState = remember { SnackbarHostState() }
    val layoutSpec = LocalAdaptiveLayoutSpec.current
    val horizontalPad = layoutSpec.horizontalPaddingDp.dp

    var bookMenuExpanded by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<StudyHubItem?>(null) }
    var flashcardSourceItem by remember { mutableStateOf<StudyHubItem?>(null) }
    var coverPendingDelete by remember { mutableStateOf<CoverPageData?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingExportFormat by remember { mutableStateOf(StudyExportFormat.MARKDOWN) }
    var pendingExportScope by remember { mutableStateOf(StudyExportScope.CURRENT_VIEW) }

    val markdownExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(StudyExportFormat.MARKDOWN.mimeType)
    ) { uri ->
        if (uri != null) {
            viewModel.exportStudySheetToUri(
                contentResolver = context.contentResolver,
                uri = uri,
                format = StudyExportFormat.MARKDOWN,
                scope = pendingExportScope
            )
        }
    }
    val plainTextExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(StudyExportFormat.PLAIN_TEXT.mimeType)
    ) { uri ->
        if (uri != null) {
            viewModel.exportStudySheetToUri(
                contentResolver = context.contentResolver,
                uri = uri,
                format = StudyExportFormat.PLAIN_TEXT,
                scope = pendingExportScope
            )
        }
    }
    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(StudyExportFormat.PDF.mimeType)
    ) { uri ->
        if (uri != null) {
            viewModel.exportStudySheetToUri(
                contentResolver = context.contentResolver,
                uri = uri,
                format = StudyExportFormat.PDF,
                scope = pendingExportScope
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val selectedBookLabel = remember(uiState.selectedBookId, uiState.availableBooks) {
        uiState.availableBooks.firstOrNull { it.id == uiState.selectedBookId }?.title ?: "All Books"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Study Hub",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.items.size} of ${uiState.totalCount} items",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    if (onOpenFlashcards != null) {
                        IconButton(onClick = onOpenFlashcards) {
                            Icon(
                                imageVector = Icons.Outlined.Style,
                                contentDescription = "Flashcards"
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            pendingExportScope = if (uiState.items.isNotEmpty()) {
                                StudyExportScope.CURRENT_VIEW
                            } else {
                                StudyExportScope.ALL_BOOKS
                            }
                            showExportDialog = true
                        },
                        enabled = uiState.totalCount > 0
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = "Export Study Sheet"
                        )
                    }
                    TextButton(onClick = viewModel::toggleSortOrder) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Sort,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = uiState.sortOrder.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (onOpenSettings != null) {
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        val constrainedModifier = if (layoutSpec.maxFormContentWidthDp < Int.MAX_VALUE) {
            Modifier.widthIn(max = layoutSpec.maxFormContentWidthDp.dp).fillMaxWidth()
        } else {
            Modifier.fillMaxWidth()
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "Search notes, highlights, books...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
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
                shape = RoundedCornerShape(16.dp),
                modifier = constrainedModifier
                    .padding(horizontal = horizontalPad, vertical = 6.dp)
            )

            // Type & Book Filter Row
            FlowRow(
                modifier = constrainedModifier
                    .padding(horizontal = horizontalPad, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudyHubTypeFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = uiState.typeFilter == filter,
                        onClick = { viewModel.onTypeFilterSelected(filter) },
                        label = {
                            Text(
                                text = filter.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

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

            // Highlight Color Filter Row
            FlowRow(
                modifier = constrainedModifier
                    .padding(horizontal = horizontalPad, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HighlightColor.entries.forEach { color ->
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
                        label = {
                            Text(
                                text = color.meaning,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = 8.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "su_cover_studio_card") {
                    Box(modifier = constrainedModifier) {
                        SuCoverStudioCard(
                            covers = uiState.coverHistory,
                            onNewCover = { onOpenCoverStudio(null, false) },
                            onEditCover = { cover -> onOpenCoverStudio(cover.id, false) },
                            onDuplicateCover = { cover -> onOpenCoverStudio(cover.id, true) },
                            onDeleteCover = { cover -> coverPendingDelete = cover }
                        )
                    }
                }

                if (uiState.items.isEmpty()) {
                    item(key = "study_hub_empty_state") {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = constrainedModifier.padding(top = 6.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesomeMotion,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(52.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (uiState.totalCount == 0) {
                                        "No Highlights or Bookmarks Yet"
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
                    }
                } else {
                    items(uiState.items, key = { it.key }) { item ->
                        Box(modifier = constrainedModifier) {
                            StudyHubItemCard(
                                item = item,
                                isDark = isSystemDark,
                                onClick = {
                                    onOpenBookAtLocation(item.bookId, item.pageOrChapterIndex)
                                },
                                onTurnIntoFlashcard = { flashcardSourceItem = item },
                                onEditNote = { editingItem = item },
                                onShare = { shareStudyItem(context, item) },
                                onDelete = { viewModel.deleteItem(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    val pendingDeleteCover = coverPendingDelete
    if (pendingDeleteCover != null) {
        val coverName = listOfNotNull(
            pendingDeleteCover.courseCode.takeIf { it.isNotBlank() },
            pendingDeleteCover.resolvedDocumentTypeTitle
        ).joinToString(" · ")
        AlertDialog(
            onDismissRequest = { coverPendingDelete = null },
            title = { Text("Delete Cover Page?") },
            text = { Text("Remove \"$coverName\" from Cover Page History?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCoverPage(pendingDeleteCover.id)
                        coverPendingDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { coverPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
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

    val pendingCardSource = flashcardSourceItem
    if (pendingCardSource != null) {
        val unitLabel = if (pendingCardSource.bookFormat == BookFormat.EPUB) "Chapter" else "Page"
        val locLabel = "$unitLabel ${pendingCardSource.pageOrChapterIndex + 1}"
        val initialFront = when (pendingCardSource) {
            is StudyHubItem.HighlightItem -> pendingCardSource.highlight.selectedText.trim()
            is StudyHubItem.BookmarkItem -> {
                val heading = pendingCardSource.bookmark.chapterTitle.ifBlank { pendingCardSource.bookTitle }
                if (pendingCardSource.note.isNotBlank()) {
                    "$heading ($locLabel)"
                } else {
                    "Key concept: $heading ($locLabel)"
                }
            }
        }
        val initialBack = pendingCardSource.note.trim()
        val decks = (listOf(pendingCardSource.bookTitle) + uiState.availableDecks).distinct()

        FlashcardEditorDialog(
            title = "Turn into Flashcard",
            initialDeck = pendingCardSource.bookTitle,
            initialFront = initialFront,
            initialBack = initialBack,
            suggestedDecks = decks,
            onDismiss = { flashcardSourceItem = null },
            onSave = { deckName, front, back ->
                viewModel.turnIntoFlashcard(
                    bookId = pendingCardSource.bookId,
                    deckName = deckName,
                    front = front,
                    back = back
                )
                flashcardSourceItem = null
            }
        )
    }

    if (showExportDialog) {
        StudyExportDialog(
            filteredCount = uiState.items.size,
            allCount = uiState.allItems.size,
            selectedFormat = pendingExportFormat,
            selectedScope = pendingExportScope,
            onSelectFormat = { pendingExportFormat = it },
            onSelectScope = { pendingExportScope = it },
            onDismiss = { showExportDialog = false },
            onConfirmExport = {
                showExportDialog = false
                val baseName = if (pendingExportScope == StudyExportScope.CURRENT_VIEW && uiState.selectedBookId != null) {
                    selectedBookLabel
                } else {
                    "ReadAwake_Study_Notes"
                }
                val safeName = baseName
                    .replace(Regex("[^A-Za-z0-9._-]+"), "_")
                    .trim('_')
                    .ifEmpty { "ReadAwake_Study_Notes" }
                val fileName = "${safeName}.${pendingExportFormat.extension}"
                when (pendingExportFormat) {
                    StudyExportFormat.MARKDOWN -> markdownExportLauncher.launch(fileName)
                    StudyExportFormat.PLAIN_TEXT -> plainTextExportLauncher.launch(fileName)
                    StudyExportFormat.PDF -> pdfExportLauncher.launch(fileName)
                }
            }
        )
    }
}

@Composable
private fun StudyHubItemCard(
    item: StudyHubItem,
    isDark: Boolean,
    onClick: () -> Unit,
    onTurnIntoFlashcard: () -> Unit,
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
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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

                IconButton(onClick = onTurnIntoFlashcard, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Style,
                        contentDescription = "Turn into Flashcard",
                        modifier = Modifier.size(18.dp)
                    )
                }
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

@Composable
private fun StudyExportDialog(
    filteredCount: Int,
    allCount: Int,
    selectedFormat: StudyExportFormat,
    selectedScope: StudyExportScope,
    onSelectFormat: (StudyExportFormat) -> Unit,
    onSelectScope: (StudyExportScope) -> Unit,
    onDismiss: () -> Unit,
    onConfirmExport: () -> Unit
) {
    val activeCount = if (selectedScope == StudyExportScope.CURRENT_VIEW) filteredCount else allCount
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Study Sheet") },
        text = {
            Column {
                Text(
                    text = "Scope",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = filteredCount > 0) {
                            onSelectScope(StudyExportScope.CURRENT_VIEW)
                        }
                        .padding(vertical = 2.dp)
                ) {
                    RadioButton(
                        selected = selectedScope == StudyExportScope.CURRENT_VIEW,
                        enabled = filteredCount > 0,
                        onClick = { onSelectScope(StudyExportScope.CURRENT_VIEW) }
                    )
                    Text(
                        text = "Current view ($filteredCount items)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (filteredCount > 0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectScope(StudyExportScope.ALL_BOOKS) }
                        .padding(vertical = 2.dp)
                ) {
                    RadioButton(
                        selected = selectedScope == StudyExportScope.ALL_BOOKS,
                        onClick = { onSelectScope(StudyExportScope.ALL_BOOKS) }
                    )
                    Text(
                        text = "All books & notes ($allCount items)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Format",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))

                StudyExportFormat.entries.forEach { format ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectFormat(format) }
                            .padding(vertical = 2.dp)
                    ) {
                        RadioButton(
                            selected = selectedFormat == format,
                            onClick = { onSelectFormat(format) }
                        )
                        Column {
                            Text(
                                text = format.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = format.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmExport,
                enabled = activeCount > 0
            ) {
                Text("Save File")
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

@Composable
private fun SuCoverStudioCard(
    covers: List<CoverPageData>,
    onNewCover: () -> Unit,
    onEditCover: (CoverPageData) -> Unit,
    onDuplicateCover: (CoverPageData) -> Unit,
    onDeleteCover: (CoverPageData) -> Unit
) {
    var historyExpanded by remember { mutableStateOf(covers.size in 1..2) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = Color.White,
                    shape = CircleShape,
                    shadowElevation = 1.dp,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(5.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.su_logo),
                            contentDescription = "Sonargaon University Logo",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SU Cover Page Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Sonargaon University · A4 Print & Merge",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(onClick = onNewCover) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Cover Page", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (covers.isNotEmpty()) {
                    FilledTonalButton(onClick = { historyExpanded = !historyExpanded }) {
                        Text(
                            text = "Saved Covers (${covers.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (historyExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = historyExpanded && covers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    covers.take(8).forEach { cover ->
                        val title = listOfNotNull(
                            cover.courseCode.trim().takeIf { it.isNotBlank() },
                            cover.resolvedDocumentTypeTitle
                        ).joinToString(" · ")
                        val topic = cover.topicTitle.trim().ifBlank { cover.courseTitle.trim() }
                            .ifBlank { "${cover.departmentCode} · ${cover.semester}" }
                        val meta = "${cover.templateId.label} · ${cover.submissionDate.format(dateFormatter)}"

                        Surface(
                            onClick = { onEditCover(cover) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(cover.effectiveAccentPreset.colorArgb))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = topic,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onEditCover(cover) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Re-open / Edit",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDuplicateCover(cover) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "Duplicate & Edit",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteCover(cover) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete cover",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
