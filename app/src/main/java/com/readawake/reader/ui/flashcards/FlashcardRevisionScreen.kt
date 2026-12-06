package com.readawake.reader.ui.flashcards

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readawake.reader.data.local.FlashcardEntity
import com.readawake.reader.domain.LocalAdaptiveLayoutSpec
import com.readawake.reader.domain.RecallRating
import com.readawake.reader.domain.Sm2Scheduler
import java.time.LocalDate
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardRevisionScreen(
    viewModel: FlashcardsViewModel,
    deckName: String?,
    dueOnly: Boolean,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now().toEpochDay() }

    // Snapshot session queue on load so reviewing a card doesn't shift indices mid-session
    var sessionQueue by remember { mutableStateOf<List<FlashcardEntity>?>(null) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.allCards, deckName, dueOnly) {
        if (sessionQueue == null) {
            if (uiState.allCards.isNotEmpty()) {
                val filteredByDeck = if (deckName.isNullOrBlank()) {
                    uiState.allCards
                } else {
                    uiState.allCards.filter { it.deckName == deckName }
                }
                sessionQueue = if (dueOnly) {
                    filteredByDeck.filter { it.nextReviewEpochDay <= today }
                } else {
                    filteredByDeck
                }
            } else {
                // Allow initial Room Flow emission before marking queue empty
                delay(250L)
                if (sessionQueue == null && uiState.allCards.isEmpty()) {
                    sessionQueue = emptyList()
                }
            }
        }
    }

    val queue = sessionQueue.orEmpty()
    val isLoading = sessionQueue == null
    val isFinished = sessionQueue != null && currentIndex >= queue.size
    val activeCard = queue.getOrNull(currentIndex)
    val density = LocalDensity.current
    val layoutSpec = LocalAdaptiveLayoutSpec.current

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = deckName?.takeIf { it.isNotBlank() } ?: "Revision Session",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .padding(horizontal = layoutSpec.horizontalPaddingDp.dp, vertical = 16.dp)
            ) {
                if (isLoading) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (isFinished) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.widthIn(max = 340.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (queue.isEmpty()) "No cards due right now" else "Session Complete!",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (queue.isEmpty()) {
                                    "All cards in this deck are scheduled for later review."
                                } else {
                                    "You reviewed ${queue.size} ${if (queue.size == 1) "card" else "cards"}. Your SM-2 schedule is updated."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = onNavigateBack,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Back to Decks")
                            }
                        }
                    }
                } else if (activeCard != null) {
                    val progress = ((currentIndex + 1).toFloat() / queue.size.coerceAtLeast(1).toFloat())
                        .coerceIn(0f, 1f)

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeCard.deckName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Card ${currentIndex + 1} of ${queue.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Key by card id so advancing never flashes the next card's answer
                    key(activeCard.id) {
                        val rotationY by animateFloatAsState(
                            targetValue = if (isFlipped) 180f else 0f,
                            animationSpec = tween(durationMillis = 360),
                            label = "flashcard_flip"
                        )
                        val showingBack = rotationY > 90f
                        val cardContainerColor = if (showingBack) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                        val cardContentColor = if (showingBack) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }

                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = cardContainerColor,
                                contentColor = cardContentColor
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .graphicsLayer {
                                    this.rotationY = rotationY
                                    cameraDistance = 12f * density.density
                                }
                                .clickable { isFlipped = !isFlipped }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp)
                                    .graphicsLayer {
                                        if (showingBack) {
                                            this.rotationY = 180f
                                        }
                                    }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.verticalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        text = if (showingBack) "ANSWER" else "QUESTION",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = if (showingBack) activeCard.back else activeCard.front,
                                        style = MaterialTheme.typography.titleLarge,
                                        textAlign = TextAlign.Center,
                                        color = cardContentColor
                                    )
                                    Spacer(modifier = Modifier.height(24.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.Flip,
                                            contentDescription = null,
                                            tint = cardContentColor.copy(alpha = 0.65f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (showingBack) " Tap to view question" else " Tap to reveal answer",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cardContentColor.copy(alpha = 0.65f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (!isFlipped) {
                        Button(
                            onClick = { isFlipped = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                        ) {
                            Text(
                                text = "Show Answer",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(if (layoutSpec.isUltraCompactPhone) 6.dp else 10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RecallRating.entries.forEach { rating ->
                                val preview = Sm2Scheduler.schedule(
                                    repetitions = activeCard.repetitions,
                                    intervalDays = activeCard.intervalDays,
                                    easeFactor = activeCard.easeFactor,
                                    rating = rating,
                                    todayEpochDay = today
                                )
                                val intervalLabel = Sm2Scheduler.formatIntervalPreview(preview.intervalDays)
                                val containerColor = when (rating) {
                                    RecallRating.DIFFICULT -> MaterialTheme.colorScheme.error
                                    RecallRating.MEDIUM -> MaterialTheme.colorScheme.primary
                                    RecallRating.EASY -> Color(0xFF2E7D32)
                                }
                                if (rating == RecallRating.DIFFICULT) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.reviewCard(activeCard, rating)
                                            isFlipped = false
                                            currentIndex++
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 52.dp)
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = rating.label,
                                                color = containerColor,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = intervalLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            viewModel.reviewCard(activeCard, rating)
                                            isFlipped = false
                                            currentIndex++
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 52.dp)
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = rating.label,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = intervalLabel,
                                                style = MaterialTheme.typography.labelSmall,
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
            }
        }
    }
}