package com.readawake.reader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HighlightDao {
    @Query("SELECT * FROM highlights ORDER BY createdAt DESC")
    fun observeAllHighlights(): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights WHERE bookId = :bookId ORDER BY chapterOrPageIndex ASC, startOffset ASC")
    fun observeHighlightsForBook(bookId: Long): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights WHERE bookId = :bookId AND chapterOrPageIndex = :chapterOrPageIndex ORDER BY startOffset ASC")
    fun observeHighlightsForChapter(bookId: Long, chapterOrPageIndex: Int): Flow<List<HighlightEntity>>

    @Insert
    suspend fun insert(highlight: HighlightEntity): Long

    @Update
    suspend fun update(highlight: HighlightEntity)

    @Query("UPDATE highlights SET colorKey = :colorKey, note = :note WHERE id = :id")
    suspend fun updateHighlightDetails(id: Long, colorKey: HighlightColor, note: String)

    @Query("UPDATE highlights SET note = :note WHERE id = :id")
    suspend fun updateNote(id: Long, note: String)

    @Query("DELETE FROM highlights WHERE id = :id")
    suspend fun deleteById(id: Long)
}
