package com.readawake.reader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UniversityProfileDao {

    @Query("SELECT * FROM university_profiles ORDER BY createdAt ASC, name ASC")
    fun observeAll(): Flow<List<UniversityProfileEntity>>

    @Query("SELECT * FROM university_profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UniversityProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UniversityProfileEntity)

    @Query("DELETE FROM university_profiles WHERE id = :id")
    suspend fun deleteById(id: String)
}
