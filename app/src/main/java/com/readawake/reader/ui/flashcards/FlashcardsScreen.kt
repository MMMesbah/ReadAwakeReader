package com.readawake.reader.ui.flashcards

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readawake.reader.data.local.FlashcardEntity
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardsScreen(
    viewModel: FlashcardsViewModel,
    onStartReview: (deckName: String?, dueOnly: Boolean) -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedDeckFilter by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<FlashcardEntity?>(null) }
    var pendingCsvCards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsvToUri(context, uri, pendingCsvCards)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val activeDeckCards = remember(uiState.allCards, uiState.decks, selectedDeckFilter) {
        if (selectedDeckFilter == null) {
            uiState.allCards
        } else {
            uiState.decks.firstOrNull { it.deckName == selectedDeckFilter }?.cards.orEmpty()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = selectedDeckFilter ?: "Flashcards",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiState.allCards.size} cards · ${uiState.totalDueCount} due today",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (selectedDeckFilter != null || onNavigateBack != null) {
                        IconButton(
                            onClick = {
                                if (selectedDeckFilter != null) {
                                    selectedDeckFilter = null
                                } else {
                                    onNavigateBack?.invoke()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    if (activeDeckCards.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                pendingCsvCards = activeDeckCards
                                val safeName = (selectedDeckFilter ?: "ReadAwake_Flashcards")
                                    .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                                csvExportLauncher.launch("$safeName.csv")
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FileDownload,
                                contentDescription = "Export CSV"
                            )
                        }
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
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                shape = RoundedCornerShape(18.dp),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("New Card") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (uiState.allCards.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.Style,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No flashcards yet",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tap \"+ New Card\" or turn any Highlight or Study Note into a flashcard to review with SM-2 spaced repetition.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (selectedDeckFilter == null) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.totalDueCount > 0) {
                                        "${uiState.totalDueCount} cards due today"
                                    } else {
                                        "All caught up today!"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${uiState.decks.size} ${if (uiState.decks.size == 1) "deck" else "decks"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            if (uiState.totalDueCount > 0) {
                                Button(onClick = { onStartReview(null, true) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Review Due")
                                }
                            } else {
                                FilledTonalButton(onClick = { onStartReview(null, false) }) {
                                    Text("Practice All")
                                }
                            }
                        }
                    }
                }

                items(uiState.decks, key = { it.deckName }) { deck ->
                    DeckSummaryCard(
                        deck = deck,
                        onOpenDeck = { selectedDeckFilter = deck.deckName },
                        onReviewDeck = {
                            onStartReview(deck.deckName, deck.dueCount > 0)
                        },
                        onExportDeck = {
                            pendingCsvCards = deck.cards
                            val safeName = deck.deckName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                            csvExportLauncher.launch("${safeName}_flashcards.csv")
                        }
                    )
                }
            }
        } else {
            // Inside a selected deck: show cards and allow editing/deleting/reviewing
            val today = LocalDate.now().toEpochDay()
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                item {
                    val dueInDeck = activeDeckCards.count { it.nextReviewEpochDay <= today }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onStartReview(selectedDeckFilter, dueInDeck > 0) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (dueInDeck > 0) "Review Due ($dueInDeck)" else "Practice Deck")
                        }
                    }
                }

                items(activeDeckCards, key = { it.id }) { card ->
                    FlashcardRowCard(
                        card = card,
                        todayEpochDay = today,
                        onEdit = { editingCard = card },
                        onDelete = { viewModel.deleteCard(card.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        FlashcardEditorDialog(
            title = "New Flashcard",
            initialDeck = selectedDeckFilter ?: uiState.suggestedDecks.firstOrNull().orEmpty(),
            initialFront = "",
            initialBack = "",
            suggestedDecks = uiState.suggestedDecks,
            onDismiss = { showCreateDialog = false },
            onSave = { deck, front, back ->
                viewModel.createCard(deck, front, back)
                showCreateDialog = false
            }
        )
    }

    val pendingEdit = editingCard
    if (pendingEdit != null) {
        FlashcardEditorDialog(
            title = "Edit Flashcard",
            initialDeck = pendingEdit.deckName,
            initialFront = pendingEdit.front,
            initialBack = pendingEdit.back,
            suggestedDecks = uiState.suggestedDecks,
            onDismiss = { editingCard = null },
            onSave = { deck, front, back ->
                viewModel.updateCard(pendingEdit, deck, front, back)
                editingCard = null
            }
        )
    }
}

@Composable
private fun DeckSummaryCard(
    deck: FlashcardDeckSummary,
    onOpenDeck: () -> Unit,
    onReviewDeck: () -> Unit,
    onExportDeck: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDeck)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = deck.deckName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${deck.totalCount} ${if (deck.totalCount == 1) "card" else "cards"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (deck.dueCount > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "${deck.dueCount} due today",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onOpenDeck) {
                    Text("View Cards")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onExportDeck, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = "Export deck CSV",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    FilledTonalButton(onClick = onReviewDeck) {
                        Text(if (deck.dueCount > 0) "Study Due" else "Practice")
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardRowCard(
    card: FlashcardEntity,
    todayEpochDay: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDue = card.nextReviewEpochDay <= todayEpochDay
    val dueLabel = if (isDue) {
        "Due today"
    } else {
        "Next: ${LocalDate.ofEpochDay(card.nextReviewEpochDay)}"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.front,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = card.back,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit card", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete card", modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = dueLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (isDue) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun FlashcardEditorDialog(
    title: String,
    initialDeck: String,
    initialFront: String,
    initialBack: String,
    suggestedDecks: List<String>,
    onDismiss: () -> Unit,
    onSave: (deckName: String, front: String, back: String) -> Unit
) {
    var deckName by remember { mutableStateOf(initialDeck) }
    var frontText by remember { mutableStateOf(initialFront) }
    var backText by remember { mutableStateOf(initialBack) }

    val canSave = frontText.isNotBlank() && backText.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = deckName,
                    onValueChange = { deckName = it },
                    label = { Text("Deck / Subject") },
                    placeholder = { Text("e.g. Biology or Book Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (suggestedDecks.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(suggestedDecks.take(6)) { suggestion ->
                            FilterChip(
                                selected = deckName == suggestion,
                                onClick = { deckName = suggestion },
                                label = {
                                    Text(
                                        text = suggestion,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = frontText,
                    onValueChange = { frontText = it },
                    label = { Text("Front (Question / Prompt)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = backText,
                    onValueChange = { backText = it },
                    label = { Text("Back (Answer / Excerpt)") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = { onSave(deckName, frontText, backText) }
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
