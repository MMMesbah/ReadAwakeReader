package com.readawake.reader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CoverPageDao {

    @Query("SELECT * FROM cover_pages ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CoverPageEntity>>

    @Query("SELECT * FROM cover_pages WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CoverPageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CoverPageEntity): Long

    @Query("DELETE FROM cover_pages WHERE id = :id")
    suspend fun deleteById(id: Long)
}
