package com.readawake.reader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY COALESCE(lastOpenedAt, addedAt) DESC, id DESC")
    fun observeAllBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books ORDER BY addedAt ASC, id ASC")
    suspend fun getAllBooks(): List<BookEntity>

    @Query("SELECT * FROM books WHERE id = :id")
    fun observeById(id: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getById(id: Long): BookEntity?

    @Query("SELECT * FROM books WHERE uriString = :uriString LIMIT 1")
    suspend fun getByUri(uriString: String): BookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(book: BookEntity): Long

    @Update
    suspend fun update(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE books SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE books SET lastZoomScale = :lastZoomScale WHERE id = :id")
    suspend fun updateZoomScale(id: Long, lastZoomScale: Float)

    @Query(
        """
        UPDATE books
        SET currentPage = :currentPage,
            totalPages = :totalPages,
            progressPercent = :progressPercent,
            lastOpenedAt = :lastOpenedAt,
            scrollIndex = :scrollIndex,
            scrollOffset = :scrollOffset
        WHERE id = :id
        """
    )
    suspend fun updateProgress(
        id: Long,
        currentPage: Int,
        totalPages: Int,
        progressPercent: Float,
        lastOpenedAt: Long,
        scrollIndex: Int,
        scrollOffset: Int
    )
}
