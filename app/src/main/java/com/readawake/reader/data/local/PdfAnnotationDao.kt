package com.readawake.reader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PdfAnnotationDao {
    @Query("SELECT * FROM pdf_annotations ORDER BY bookId ASC, pageIndex ASC, createdAt ASC")
    suspend fun getAllAnnotations(): List<PdfAnnotationEntity>

    @Query("SELECT * FROM pdf_annotations WHERE bookId = :bookId ORDER BY pageIndex ASC, createdAt ASC")
    fun observeAnnotationsForBook(bookId: Long): Flow<List<PdfAnnotationEntity>>

    @Query("SELECT * FROM pdf_annotations WHERE bookId = :bookId AND pageIndex = :pageIndex ORDER BY createdAt ASC")
    fun observeAnnotationsForPage(bookId: Long, pageIndex: Int): Flow<List<PdfAnnotationEntity>>

    @Insert
    suspend fun insert(annotation: PdfAnnotationEntity): Long

    @Query("DELETE FROM pdf_annotations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM pdf_annotations WHERE bookId = :bookId AND pageIndex = :pageIndex")
    suspend fun deleteAllForPage(bookId: Long, pageIndex: Int)
}
