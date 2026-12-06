package com.readawake.reader.ui.bookshelf

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.domain.BookCoverStyle
import com.readawake.reader.domain.BookCoverStyleMapper
import com.readawake.reader.domain.BookshelfFilter
import com.readawake.reader.domain.LocalAdaptiveLayoutSpec
import com.readawake.reader.domain.ReadingProgressCalculator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookshelfScreen(
    viewModel: BookshelfViewModel,
    onOpenBook: (Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var bookPendingDelete by remember { mutableStateOf<BookEntity?>(null) }
    var isSearchVisible by remember { mutableStateOf(false) }

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val layoutSpec = LocalAdaptiveLayoutSpec.current
    val horizontalPad = layoutSpec.horizontalPaddingDp.dp
    val gridSpacing = if (layoutSpec.isUltraCompactPhone) 10.dp else 12.dp

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBook(uri)
        }
    }

    val launchImportPicker: () -> Unit = {
        openDocumentLauncher.launch(
            arrayOf(
                "application/pdf",
                "application/epub+zip",
                "text/plain"
            )
        )
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is BookshelfEvent.ImportSucceeded -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Imported \"${event.book.title}\"",
                        actionLabel = "Read",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onOpenBook(event.book.id)
                    }
                }
                is BookshelfEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    val heroBook = uiState.continueReadingBook
    val showContinueHero = heroBook != null &&
        uiState.searchQuery.isBlank() &&
        uiState.selectedFilter != BookshelfFilter.FAVORITES

    val displayedBooks = remember(uiState.books, heroBook, showContinueHero) {
        if (showContinueHero && heroBook != null && uiState.books.size > 1) {
            uiState.books.filterNot { it.id == heroBook.id }
        } else {
            uiState.books
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "ReadAwake",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState.totalLibraryCount > 0) {
                            Text(
                                text = "${uiState.totalLibraryCount} ${if (uiState.totalLibraryCount == 1) "book" else "books"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    if (uiState.totalLibraryCount > 0) {
                        IconButton(
                            onClick = {
                                if (isSearchVisible) {
                                    viewModel.onSearchQueryChange("")
                                    isSearchVisible = false
                                } else {
                                    isSearchVisible = true
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isSearchVisible) Icons.Filled.Clear else Icons.Filled.Search,
                                contentDescription = if (isSearchVisible) "Close search" else "Search books"
                            )
                        }
                        IconButton(onClick = { viewModel.toggleLayoutMode() }) {
                            Icon(
                                imageVector = if (uiState.isGridLayout) {
                                    Icons.AutoMirrored.Outlined.ViewList
                                } else {
                                    Icons.Outlined.GridView
                                },
                                contentDescription = if (uiState.isGridLayout) {
                                    "Switch to list layout"
                                } else {
                                    "Switch to grid layout"
                                }
                            )
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (uiState.totalLibraryCount > 0) {
                ExtendedFloatingActionButton(
                    onClick = launchImportPicker,
                    shape = RoundedCornerShape(18.dp),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(
                            text = "Import",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isImporting) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            AnimatedVisibility(visible = isSearchVisible || uiState.searchQuery.isNotEmpty()) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad, vertical = 6.dp),
                    placeholder = {
                        Text(
                            text = "Search by title or author",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            if (uiState.totalLibraryCount > 0) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BookshelfFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.selectedFilter == filter,
                            onClick = { viewModel.onFilterSelected(filter) },
                            label = {
                                Text(
                                    text = filter.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            if (uiState.books.isEmpty()) {
                BookshelfEmptyState(
                    hasLibraryBooks = uiState.totalLibraryCount > 0,
                    selectedFilter = uiState.selectedFilter,
                    hasSearchQuery = uiState.searchQuery.isNotBlank(),
                    onImportBook = launchImportPicker,
                    onResetFilters = {
                        viewModel.onSearchQueryChange("")
                        viewModel.onFilterSelected(BookshelfFilter.entries.first())
                        isSearchVisible = false
                    }
                )
            } else if (uiState.isGridLayout) {
                val gridColumns = if (layoutSpec.useAdaptiveBookshelfGrid) {
                    GridCells.Adaptive(minSize = 165.dp)
                } else {
                    GridCells.Fixed(layoutSpec.bookshelfGridColumns)
                }
                LazyVerticalGrid(
                    columns = gridColumns,
                    contentPadding = PaddingValues(
                        start = horizontalPad,
                        end = horizontalPad,
                        top = 4.dp,
                        bottom = 96.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                    verticalArrangement = Arrangement.spacedBy(gridSpacing),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (showContinueHero && heroBook != null) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "continue_hero") {
                            ContinueReadingHeroCard(
                                book = heroBook,
                                isDark = isDarkTheme,
                                isUltraCompact = layoutSpec.isUltraCompactPhone,
                                onResume = { onOpenBook(heroBook.id) }
                            )
                        }
                        if (displayedBooks.isNotEmpty() && uiState.books.size > 1) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "section_library") {
                                Text(
                                    text = "Your Library",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }

                    items(displayedBooks, key = { it.id }) { book ->
                        BookGridCard(
                            book = book,
                            isDark = isDarkTheme,
                            onClick = { onOpenBook(book.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(book) },
                            onRequestDelete = { bookPendingDelete = book }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = horizontalPad,
                        end = horizontalPad,
                        top = 4.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(gridSpacing),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (showContinueHero && heroBook != null) {
                        item(key = "continue_hero") {
                            Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth()) {
                                ContinueReadingHeroCard(
                                    book = heroBook,
                                    isDark = isDarkTheme,
                                    isUltraCompact = layoutSpec.isUltraCompactPhone,
                                    onResume = { onOpenBook(heroBook.id) }
                                )
                            }
                        }
                        if (displayedBooks.isNotEmpty() && uiState.books.size > 1) {
                            item(key = "section_library") {
                                Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth()) {
                                    Text(
                                        text = "Your Library",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    items(displayedBooks, key = { it.id }) { book ->
                        Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth()) {
                            BookListCard(
                                book = book,
                                isDark = isDarkTheme,
                                onClick = { onOpenBook(book.id) },
                                onToggleFavorite = { viewModel.toggleFavorite(book) },
                                onRequestDelete = { bookPendingDelete = book }
                            )
                        }
                    }
                }
            }
        }
    }

    val pendingDelete = bookPendingDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { bookPendingDelete = null },
            title = { Text("Remove Book") },
            text = {
                Text("Remove \"${pendingDelete.title}\" from your ReadAwake Reader library? Your original file will stay safe on your device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteBook(pendingDelete)
                        bookPendingDelete = null
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { bookPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ContinueReadingHeroCard(
    book: BookEntity,
    isDark: Boolean,
    isUltraCompact: Boolean,
    onResume: () -> Unit
) {
    val coverStyle = remember(book.title, book.format, isDark) {
        BookCoverStyleMapper.coverStyleFor(book.title, book.format, isDark)
    }
    val progressFraction = (book.progressPercent / 100f).coerceIn(0f, 1f)
    val unitLabel = if (book.format == BookFormat.EPUB) "Ch." else "Page"
    val currentDisplay = (book.currentPage + 1).coerceIn(1, book.totalPages.coerceAtLeast(1))
    val cardPad = if (isUltraCompact) 12.dp else 16.dp
    val coverWidth = if (isUltraCompact) 54.dp else 64.dp
    val coverHeight = if (isUltraCompact) 76.dp else 92.dp

    Card(
        onClick = onResume,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.38f)
                        )
                    )
                )
                .padding(cardPad)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                BookCoverArt(
                    title = book.title,
                    format = book.format,
                    coverStyle = coverStyle,
                    modifier = Modifier.size(width = coverWidth, height = coverHeight)
                )

                Spacer(modifier = Modifier.width(if (isUltraCompact) 10.dp else 14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CONTINUE READING",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        FormatBadge(format = book.format, isDark = isDark)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "$unitLabel $currentDisplay / ${book.totalPages} · ${
                                ReadingProgressCalculator.formatPercent(book.progressPercent)
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Button(
                            onClick = onResume,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Resume",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookCoverArt(
    title: String,
    format: BookFormat,
    coverStyle: BookCoverStyle,
    modifier: Modifier = Modifier
) {
    val monogram = remember(title) { BookCoverStyleMapper.monogramForTitle(title) }
    val contentColor = Color(coverStyle.contentArgb)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(coverStyle.startArgb), Color(coverStyle.endArgb))
                )
            )
            .padding(8.dp)
    ) {
        Text(
            text = monogram,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = contentColor.copy(alpha = 0.92f),
            modifier = Modifier.align(Alignment.Center)
        )
        Text(
            text = format.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor.copy(alpha = 0.78f),
            modifier = Modifier.align(Alignment.BottomStart)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookListCard(
    book: BookEntity,
    isDark: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val coverStyle = remember(book.title, book.format, isDark) {
        BookCoverStyleMapper.coverStyleFor(book.title, book.format, isDark)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = { menuExpanded = true }
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            BookCoverArt(
                title = book.title,
                format = book.format,
                coverStyle = coverStyle,
                modifier = Modifier.size(width = 58.dp, height = 84.dp)
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (book.author.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = book.author,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(32.dp)
                    ) {
                        FavoriteStarIcon(isFavorite = book.isFavorite)
                    }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = "Book options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BookOverflowMenu(
                            expanded = menuExpanded,
                            onDismiss = { menuExpanded = false },
                            onDelete = {
                                menuExpanded = false
                                onRequestDelete()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                BookProgressFooter(book = book)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookGridCard(
    book: BookEntity,
    isDark: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val coverStyle = remember(book.title, book.format, isDark) {
        BookCoverStyleMapper.coverStyleFor(book.title, book.format, isDark)
    }
    val monogram = remember(book.title) { BookCoverStyleMapper.monogramForTitle(book.title) }
    val coverContentColor = Color(coverStyle.contentArgb)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = { menuExpanded = true }
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(coverStyle.startArgb), Color(coverStyle.endArgb))
                        )
                    )
                    .padding(10.dp)
            ) {
                Text(
                    text = monogram,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = coverContentColor.copy(alpha = 0.28f),
                    modifier = Modifier.align(Alignment.Center)
                )

                Surface(
                    color = Color.Black.copy(alpha = 0.28f),
                    contentColor = coverContentColor,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.BottomStart)
                ) {
                    Text(
                        text = book.format.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Surface(
                        onClick = onToggleFavorite,
                        color = Color.Black.copy(alpha = 0.24f),
                        shape = CircleShape,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (book.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = if (book.isFavorite) "Remove favorite" else "Favorite",
                                tint = if (book.isFavorite) Color(0xFFFFD54F) else coverContentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Box {
                        Surface(
                            onClick = { menuExpanded = true },
                            color = Color.Black.copy(alpha = 0.24f),
                            shape = CircleShape,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "Book options",
                                    tint = coverContentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        BookOverflowMenu(
                            expanded = menuExpanded,
                            onDismiss = { menuExpanded = false },
                            onDelete = {
                                menuExpanded = false
                                onRequestDelete()
                            }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = book.author.ifBlank { "${book.format.label} document" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                BookProgressFooter(book = book)
            }
        }
    }
}

@Composable
private fun BookProgressFooter(book: BookEntity) {
    val progressFraction = (book.progressPercent / 100f).coerceIn(0f, 1f)
    val unitLabel = if (book.format == BookFormat.EPUB) "Ch." else "Pg."
    val currentDisplay = (book.currentPage + 1).coerceIn(1, book.totalPages.coerceAtLeast(1))
    val positionText = if (book.lastOpenedAt == null && book.progressPercent <= 0f) {
        "${book.totalPages} ${if (book.format == BookFormat.EPUB) "ch." else "pg."} · New"
    } else {
        "$unitLabel $currentDisplay / ${book.totalPages}"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = { progressFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = positionText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            )
            Text(
                text = ReadingProgressCalculator.formatPercent(book.progressPercent),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FormatBadge(format: BookFormat, isDark: Boolean) {
    val (bgColor, fgColor) = when (format) {
        BookFormat.PDF -> if (isDark) {
            Color(0xFF4A1C1A) to Color(0xFFFFB4AB)
        } else {
            Color(0xFFFDECEA) to Color(0xFFB3261E)
        }
        BookFormat.EPUB -> if (isDark) {
            Color(0xFF153452) to Color(0xFF9ECAFF)
        } else {
            Color(0xFFE3F2FD) to Color(0xFF1565C0)
        }
        BookFormat.TXT -> if (isDark) {
            Color(0xFF183A20) to Color(0xFFA5D6A7)
        } else {
            Color(0xFFE8F5E9) to Color(0xFF2E7D32)
        }
    }
    Surface(
        color = bgColor,
        contentColor = fgColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = format.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun FavoriteStarIcon(isFavorite: Boolean) {
    Icon(
        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
        tint = if (isFavorite) Color(0xFFE2A018) else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun BookOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = { Text("Remove from Library") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = null
                )
            },
            onClick = onDelete
        )
    }
}

@Composable
private fun BookshelfEmptyState(
    hasLibraryBooks: Boolean,
    selectedFilter: BookshelfFilter,
    hasSearchQuery: Boolean,
    onImportBook: () -> Unit,
    onResetFilters: () -> Unit
) {
    val (title, subtitle) = when {
        !hasLibraryBooks -> "Your bookshelf is empty" to
            "Import a PDF, EPUB, or TXT book from your device to start reading."
        hasSearchQuery -> "No matching books" to
            "Try searching with a different title or author."
        selectedFilter == BookshelfFilter.RECENT -> "No recent books yet" to
            "Books you open will appear here for quick resuming."
        selectedFilter == BookshelfFilter.FAVORITES -> "No favorite books yet" to
            "Tap the star icon on any book to save it to Favorites."
        else -> "No books found" to ""
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            if (!hasLibraryBooks) {
                Button(
                    onClick = onImportBook,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import Your First Book")
                }
            } else {
                FilledTonalButton(
                    onClick = onResetFilters,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Show All Books")
                }
            }
        }
    }
}