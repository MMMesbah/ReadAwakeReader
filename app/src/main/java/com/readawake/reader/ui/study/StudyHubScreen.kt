package com.readawake.reader.ui.study

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PersonOutline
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
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readawake.reader.R
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.domain.AppWindowSizeClass
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.LocalAdaptiveLayoutSpec
import com.readawake.reader.domain.StudentProfile
import com.readawake.reader.domain.StudyHubItem
import com.readawake.reader.domain.StudyHubTypeFilter
import com.readawake.reader.domain.SuCatalog
import com.readawake.reader.ui.flashcards.FlashcardEditorDialog
import com.readawake.reader.ui.theme.toBackgroundColor
import com.readawake.reader.ui.theme.toSwatchColor
import java.text.DateFormat
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyHubScreen(
    viewModel: StudyHubViewModel,
    onOpenBookAtLocation: (bookId: Long, pageOrChapterIndex: Int) -> Unit,
    onOpenCoverStudio: (coverId: Long?, duplicate: Boolean) -> Unit = { _, _ -> },
    onNavigateBack: (() -> Unit)? = null,
    onOpenFlashcards: (() -> Unit)? = null,
    onOpenStatistics: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val layoutSpec = LocalAdaptiveLayoutSpec.current
    val horizontalPad = layoutSpec.horizontalPaddingDp.dp

    var bookMenuExpanded by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<StudyHubItem?>(null) }
    var flashcardSourceItem by remember { mutableStateOf<StudyHubItem?>(null) }
    var coverPendingDelete by remember { mutableStateOf<CoverPageData?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }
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

    fun triggerExportDialog() {
        if (uiState.totalCount <= 0) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Bookmark pages or highlight text first to export a study sheet.")
            }
            return
        }
        pendingExportScope = if (uiState.items.isNotEmpty()) {
            StudyExportScope.CURRENT_VIEW
        } else {
            StudyExportScope.ALL_BOOKS
        }
        showExportDialog = true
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
                            text = "${uiState.items.size} of ${uiState.totalCount} saved notes",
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
                        onClick = ::triggerExportDialog,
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
        val constrainedModifier = if (layoutSpec.windowSizeClass == AppWindowSizeClass.EXPANDED) {
            Modifier.widthIn(max = 880.dp).fillMaxWidth()
        } else {
            Modifier.fillMaxWidth()
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = 8.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. Personalized Academic Hero Card
            item(key = "hero_study_header") {
                Box(modifier = constrainedModifier) {
                    StudyHubHeroHeaderCard(
                        profile = uiState.studentProfile,
                        dueFlashcards = uiState.dueFlashcardsCount,
                        todayMinutes = uiState.todayReadingMinutes,
                        streakDays = uiState.currentStreakDays,
                        savedCoversCount = uiState.coverHistory.size,
                        onOpenProfileEditor = { showProfileDialog = true }
                    )
                }
            }

            // 2. Academic Utilities — Flagship SU Cover Page Studio Card
            item(key = "header_academic_utilities") {
                BentoSectionHeader(
                    title = "Academic Utilities",
                    actionText = "${uiState.coverHistory.size} saved",
                    modifier = constrainedModifier.padding(top = 4.dp)
                )
            }

            item(key = "su_cover_studio_card") {
                Box(modifier = constrainedModifier) {
                    FeaturedSuStudioCard(
                        covers = uiState.coverHistory,
                        onNewCover = { onOpenCoverStudio(null, false) },
                        onEditCover = { cover -> onOpenCoverStudio(cover.id, false) },
                        onDuplicateCover = { cover -> onOpenCoverStudio(cover.id, true) },
                        onDeleteCover = { cover -> coverPendingDelete = cover }
                    )
                }
            }

            // 3. Bento Quick Tools Grid
            item(key = "header_quick_tools") {
                BentoSectionHeader(
                    title = "Quick Tools",
                    actionText = "Dashboard",
                    modifier = constrainedModifier.padding(top = 4.dp)
                )
            }

            item(key = "bento_quick_tools_grid") {
                Box(modifier = constrainedModifier) {
                    BentoQuickToolsGrid(
                        uiState = uiState,
                        windowSizeClass = layoutSpec.windowSizeClass,
                        onOpenFlashcards = onOpenFlashcards ?: {},
                        onOpenStatistics = onOpenStatistics ?: {},
                        onJumpToNotes = {
                            coroutineScope.launch {
                                listState.animateScrollToItem(index = 5)
                            }
                        },
                        onOpenExport = ::triggerExportDialog
                    )
                }
            }

            // 4. Recent Activity — Search, Filters & Unified Bookmarks/Highlights Feed
            item(key = "header_recent_activity") {
                BentoSectionHeader(
                    title = "Recent Activity",
                    actionText = "${uiState.items.size} items",
                    modifier = constrainedModifier.padding(top = 6.dp)
                )
            }

            item(key = "activity_search_and_filters") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = constrainedModifier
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
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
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

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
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
                }
            }

            if (uiState.items.isEmpty()) {
                item(key = "study_hub_empty_state") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = constrainedModifier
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
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (uiState.totalCount == 0) {
                                    "No Highlights or Bookmarks Yet"
                                } else {
                                    "No matching highlights or bookmarks"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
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

    if (showProfileDialog) {
        QuickStudentProfileDialog(
            initialProfile = uiState.studentProfile,
            onDismiss = { showProfileDialog = false },
            onSave = { updated ->
                viewModel.saveQuickStudentProfile(updated)
                showProfileDialog = false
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
private fun BentoSectionHeader(
    title: String,
    actionText: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = actionText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun StudyHubHeroHeaderCard(
    profile: StudentProfile,
    dueFlashcards: Int,
    todayMinutes: Int,
    streakDays: Int,
    savedCoversCount: Int,
    onOpenProfileEditor: () -> Unit
) {
    val startColor = MaterialTheme.colorScheme.primaryContainer
    val endColor = MaterialTheme.colorScheme.tertiaryContainer
    val decorTint = MaterialTheme.colorScheme.onPrimaryContainer

    val hasIdentity = profile.hasIdentity()
    val firstName = profile.studentName.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
    val greeting = when {
        firstName.isNotBlank() -> "Welcome back, $firstName"
        hasIdentity -> "Welcome back"
        else -> "Your Study Hub"
    }
    val deptCode = SuCatalog.findDepartment(profile.departmentCode)?.code
        ?: profile.departmentCode.ifBlank { SuCatalog.DEFAULT_DEPARTMENT_CODE }
    val currentSem = SuCatalog.defaultSemesterFor(deptCode)

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(startColor, endColor)))
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = decorTint.copy(alpha = 0.06f),
                    radius = size.height * 0.65f,
                    center = Offset(size.width * 0.92f, size.height * 0.16f)
                )
                drawCircle(
                    color = decorTint.copy(alpha = 0.05f),
                    radius = size.height * 0.42f,
                    center = Offset(size.width * 0.12f, size.height * 0.95f)
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (hasIdentity) {
                            Surface(
                                onClick = onOpenProfileEditor,
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.68f)
                            ) {
                                Text(
                                    text = "$deptCode · $currentSem",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (!hasIdentity) {
                            Surface(
                                onClick = onOpenProfileEditor,
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PersonOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Set SU Profile",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                        } else if (profile.studentId.isNotBlank()) {
                            Text(
                                text = "ID: ${profile.studentId} · ${profile.campus}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (hasIdentity) {
                        IconButton(
                            onClick = onOpenProfileEditor,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit SU Profile",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Glanceable Metric Pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HeroStatPill(
                        icon = Icons.Outlined.Style,
                        label = "$dueFlashcards due cards"
                    )
                    HeroStatPill(
                        icon = Icons.Outlined.LocalFireDepartment,
                        label = "${todayMinutes}m · ${streakDays}d streak"
                    )
                    HeroStatPill(
                        icon = Icons.Outlined.Description,
                        label = "$savedCoversCount SU covers"
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatPill(
    icon: ImageVector,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FeaturedSuStudioCard(
    covers: List<CoverPageData>,
    onNewCover: () -> Unit,
    onEditCover: (CoverPageData) -> Unit,
    onDuplicateCover: (CoverPageData) -> Unit,
    onDeleteCover: (CoverPageData) -> Unit
) {
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.22f)
                        )
                    )
                )
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Surface(
                            color = Color.White,
                            shape = CircleShape,
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(46.dp)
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
                        Column {
                            Text(
                                text = "SU Cover Page Studio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "5 A4 Templates · Campus Photo · PDF Merge",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = onNewCover,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Cover", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (covers.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(covers.take(10), key = { it.id }) { cover ->
                            val title = listOfNotNull(
                                cover.courseCode.trim().takeIf { it.isNotBlank() },
                                cover.resolvedDocumentTypeTitle
                            ).joinToString(" · ")
                            val topic = cover.topicTitle.trim().ifBlank { cover.courseTitle.trim() }
                                .ifBlank { "${cover.departmentCode} · ${cover.semester}" }

                            Surface(
                                onClick = { onEditCover(cover) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.width(236.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(64.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(cover.effectiveAccentPreset.colorArgb))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = cover.templateId.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = cover.submissionDate.format(dateFormatter),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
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
                                        Row(
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            IconButton(
                                                onClick = { onEditCover(cover) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = "Edit cover",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDuplicateCover(cover) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ContentCopy,
                                                    contentDescription = "Duplicate cover",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteCover(cover) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Delete cover",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "One-tap A4 cover pages for all 15 Sonargaon University departments · Auto-fills your Student Profile",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class BentoToolModel(
    val title: String,
    val metric: String,
    val subtitle: String,
    val actionCue: String,
    val icon: ImageVector,
    val tintContainer: Color,
    val tintContent: Color,
    val onClick: () -> Unit
)

@Composable
private fun BentoQuickToolsGrid(
    uiState: StudyHubUiState,
    windowSizeClass: AppWindowSizeClass,
    onOpenFlashcards: () -> Unit,
    onOpenStatistics: () -> Unit,
    onJumpToNotes: () -> Unit,
    onOpenExport: () -> Unit
) {
    val tools = listOf(
        BentoToolModel(
            title = "Flashcards",
            metric = "${uiState.dueFlashcardsCount} due",
            subtitle = "${uiState.totalFlashcardsCount} SM-2 cards",
            actionCue = "Review decks →",
            icon = Icons.Outlined.Style,
            tintContainer = MaterialTheme.colorScheme.primaryContainer,
            tintContent = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = onOpenFlashcards
        ),
        BentoToolModel(
            title = "Reading Stats",
            metric = "${uiState.todayReadingMinutes}/${uiState.dailyGoalMinutes}m",
            subtitle = "${uiState.currentStreakDays}-day streak",
            actionCue = "Goals & chart →",
            icon = Icons.Outlined.BarChart,
            tintContainer = MaterialTheme.colorScheme.tertiaryContainer,
            tintContent = MaterialTheme.colorScheme.onTertiaryContainer,
            onClick = onOpenStatistics
        ),
        BentoToolModel(
            title = "Notes & Marks",
            metric = "${uiState.totalCount}",
            subtitle = "${uiState.highlightsCount} marks · ${uiState.bookmarksCount} pins",
            actionCue = "Browse feed ↓",
            icon = Icons.Outlined.AutoAwesomeMotion,
            tintContainer = MaterialTheme.colorScheme.secondaryContainer,
            tintContent = MaterialTheme.colorScheme.onSecondaryContainer,
            onClick = onJumpToNotes
        ),
        BentoToolModel(
            title = "Study Export",
            metric = "PDF / MD",
            subtitle = "Printable notes",
            actionCue = "Export sheet →",
            icon = Icons.Outlined.Download,
            tintContainer = MaterialTheme.colorScheme.primaryContainer,
            tintContent = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = onOpenExport
        )
    )

    when (windowSizeClass) {
        AppWindowSizeClass.EXPANDED -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                tools.forEach { tool ->
                    BentoToolTile(tool = tool, modifier = Modifier.weight(1f))
                }
            }
        }
        AppWindowSizeClass.MEDIUM -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    tools.take(3).forEach { tool ->
                        BentoToolTile(tool = tool, modifier = Modifier.weight(1f))
                    }
                }
                BentoToolWideTile(tool = tools[3], modifier = Modifier.fillMaxWidth())
            }
        }
        AppWindowSizeClass.COMPACT -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BentoToolTile(tool = tools[0], modifier = Modifier.weight(1f))
                    BentoToolTile(tool = tools[1], modifier = Modifier.weight(1f))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BentoToolTile(tool = tools[2], modifier = Modifier.weight(1f))
                    BentoToolTile(tool = tools[3], modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BentoToolTile(
    tool: BentoToolModel,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = tool.onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tool.tintContainer)
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = null,
                    tint = tool.tintContent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Text(
                text = tool.metric,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Column {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tool.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = tool.actionCue,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BentoToolWideTile(
    tool: BentoToolModel,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = tool.onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tool.tintContainer)
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = null,
                    tint = tool.tintContent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${tool.title} · ${tool.metric}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tool.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = tool.actionCue,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickStudentProfileDialog(
    initialProfile: StudentProfile,
    onDismiss: () -> Unit,
    onSave: (StudentProfile) -> Unit
) {
    var name by remember { mutableStateOf(initialProfile.studentName) }
    var studentId by remember { mutableStateOf(initialProfile.studentId) }
    var departmentCode by remember {
        mutableStateOf(initialProfile.departmentCode.ifBlank { SuCatalog.DEFAULT_DEPARTMENT_CODE })
    }
    var batch by remember { mutableStateOf(initialProfile.batch) }
    var section by remember { mutableStateOf(initialProfile.section) }
    var campus by remember {
        mutableStateOf(initialProfile.campus.ifBlank { SuCatalog.CAMPUSES.first() })
    }
    var deptExpanded by remember { mutableStateOf(false) }
    var campusExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("SU Student Profile") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = studentId,
                    onValueChange = { studentId = it },
                    label = { Text("Student ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = deptExpanded,
                    onExpandedChange = { deptExpanded = !deptExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = departmentCode,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Department") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded)
                        },
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = deptExpanded,
                        onDismissRequest = { deptExpanded = false }
                    ) {
                        SuCatalog.DEPARTMENTS.forEach { dept ->
                            DropdownMenuItem(
                                text = { Text("${dept.code} — ${dept.name}") },
                                onClick = {
                                    departmentCode = dept.code
                                    deptExpanded = false
                                }
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = batch,
                        onValueChange = { batch = it },
                        label = { Text("Batch") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = section,
                        onValueChange = { section = it },
                        label = { Text("Section") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                ExposedDropdownMenuBox(
                    expanded = campusExpanded,
                    onExpandedChange = { campusExpanded = !campusExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = campus,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Campus") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = campusExpanded)
                        },
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = campusExpanded,
                        onDismissRequest = { campusExpanded = false }
                    ) {
                        SuCatalog.CAMPUSES.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c) },
                                onClick = {
                                    campus = c
                                    campusExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        initialProfile.copy(
                            studentName = name.trim(),
                            studentId = studentId.trim(),
                            departmentCode = departmentCode,
                            batch = batch.trim(),
                            section = section.trim(),
                            campus = campus
                        )
                    )
                }
            ) {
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
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                        shape = RoundedCornerShape(10.dp),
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
                        text = "All study notes ($allCount items)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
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
                            .padding(vertical = 4.dp)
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
