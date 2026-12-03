package com.readawake.reader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcards ORDER BY nextReviewEpochDay ASC, createdAt DESC")
    fun observeAllFlashcards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE deckName = :deckName ORDER BY nextReviewEpochDay ASC, createdAt DESC")
    fun observeFlashcardsForDeck(deckName: String): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE nextReviewEpochDay <= :todayEpochDay ORDER BY nextReviewEpochDay ASC, createdAt ASC")
    fun observeDueFlashcards(todayEpochDay: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE id = :id")
    suspend fun getById(id: Long): FlashcardEntity?

    @Insert
    suspend fun insert(flashcard: FlashcardEntity): Long

    @Update
    suspend fun update(flashcard: FlashcardEntity)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteById(id: Long)
}
