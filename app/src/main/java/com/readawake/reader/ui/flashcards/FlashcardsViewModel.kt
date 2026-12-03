package com.readawake.reader.ui.flashcards

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.FlashcardEntity
import com.readawake.reader.data.repository.BookRepository
import com.readawake.reader.data.repository.StudyRepository
import com.readawake.reader.domain.RecallRating
import com.readawake.reader.domain.StudyExportFormatter
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FlashcardDeckSummary(
    val deckName: String,
    val totalCount: Int,
    val dueCount: Int,
    val cards: List<FlashcardEntity>
)

data class FlashcardsUiState(
    val allCards: List<FlashcardEntity> = emptyList(),
    val decks: List<FlashcardDeckSummary> = emptyList(),
    val totalDueCount: Int = 0,
    val suggestedDecks: List<String> = emptyList()
)

class FlashcardsViewModel(
    bookRepository: BookRepository,
    private val studyRepository: StudyRepository
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val uiState: StateFlow<FlashcardsUiState> = combine(
        studyRepository.observeAllFlashcards(),
        bookRepository.observeAllBooks()
    ) { cards: List<FlashcardEntity>, books: List<BookEntity> ->
        val today = LocalDate.now().toEpochDay()
        val grouped = cards.groupBy { it.deckName }
        val decks = grouped.entries.map { (name, deckCards) ->
            FlashcardDeckSummary(
                deckName = name,
                totalCount = deckCards.size,
                dueCount = deckCards.count { it.nextReviewEpochDay <= today },
                cards = deckCards
            )
        }.sortedWith(
            compareByDescending<FlashcardDeckSummary> { it.dueCount }
                .thenBy { it.deckName.lowercase() }
        )

        val suggested = (grouped.keys + books.map { it.title })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

        FlashcardsUiState(
            allCards = cards,
            decks = decks,
            totalDueCount = cards.count { it.nextReviewEpochDay <= today },
            suggestedDecks = suggested
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FlashcardsUiState()
    )

    fun createCard(deckName: String, front: String, back: String) {
        if (front.isBlank() || back.isBlank()) return
        viewModelScope.launch {
            studyRepository.createFlashcard(
                deckName = deckName,
                front = front,
                back = back
            )
            _messages.emit("Flashcard saved")
        }
    }

    fun updateCard(card: FlashcardEntity, deckName: String, front: String, back: String) {
        if (front.isBlank() || back.isBlank()) return
        viewModelScope.launch {
            studyRepository.updateFlashcardContent(card, deckName, front, back)
            _messages.emit("Flashcard updated")
        }
    }

    fun deleteCard(cardId: Long) {
        viewModelScope.launch {
            studyRepository.deleteFlashcard(cardId)
            _messages.emit("Flashcard deleted")
        }
    }

    fun reviewCard(card: FlashcardEntity, rating: RecallRating) {
        viewModelScope.launch {
            studyRepository.reviewFlashcard(card, rating)
        }
    }

    fun exportCsvToUri(context: Context, uri: Uri, cardsToExport: List<FlashcardEntity>) {
        viewModelScope.launch {
            runCatching {
                val csv = StudyExportFormatter.formatFlashcardsCsv(cardsToExport)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csv.toByteArray(StandardCharsets.UTF_8))
                    } ?: throw IllegalStateException("Unable to write to selected file")
                }
            }.onSuccess {
                _messages.emit("Exported ${cardsToExport.size} flashcards to CSV")
            }.onFailure { err ->
                _messages.emit(err.message ?: "Failed to export CSV")
            }
        }
    }

    class Factory(
        private val bookRepository: BookRepository,
        private val studyRepository: StudyRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FlashcardsViewModel(bookRepository, studyRepository) as T
        }
    }
}
