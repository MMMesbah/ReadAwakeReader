package com.readawake.reader.data.repository

import com.readawake.reader.data.local.CoverPageDao
import com.readawake.reader.data.local.CoverPageEntity
import com.readawake.reader.domain.CoverPageData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class CoverPageRepository(
    private val coverPageDao: CoverPageDao
) {
    fun observeHistory(): Flow<List<CoverPageData>> =
        coverPageDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }

    suspend fun getById(id: Long): CoverPageData? = withContext(Dispatchers.IO) {
        coverPageDao.getById(id)?.toDomain()
    }

    suspend fun saveOrUpdate(data: CoverPageData): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val normalized = if (data.id <= 0L) {
            data.copy(createdAt = now)
        } else {
            data
        }
        coverPageDao.upsert(CoverPageEntity.fromDomain(normalized, updatedAt = now))
    }

    suspend fun deleteById(id: Long) = withContext(Dispatchers.IO) {
        coverPageDao.deleteById(id)
    }
}
