package com.readawake.reader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingSessionDao {
    @Query("SELECT * FROM reading_sessions ORDER BY timestamp DESC")
    fun observeAllSessions(): Flow<List<ReadingSessionEntity>>

    @Query("SELECT * FROM reading_sessions ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentSessions(limit: Int): Flow<List<ReadingSessionEntity>>

    @Insert
    suspend fun insert(session: ReadingSessionEntity): Long
}
