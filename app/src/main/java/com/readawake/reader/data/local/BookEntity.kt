package com.readawake.reader.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "books",
    indices = [Index(value = ["uriString"], unique = true)]
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val author: String,
    val uriString: String,
    val format: BookFormat,
    val totalPages: Int,
    val currentPage: Int = 0,
    val progressPercent: Float = 0f,
    val isFavorite: Boolean = false,
    val lastOpenedAt: Long? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val scrollIndex: Int = 0,
    val scrollOffset: Int = 0,
    @ColumnInfo(defaultValue = "1.0")
    val lastZoomScale: Float = 1.0f
)
