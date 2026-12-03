package com.readawake.reader.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "highlights",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bookId"]),
        Index(value = ["bookId", "chapterOrPageIndex"])
    ]
)
data class HighlightEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val bookId: Long,
    val chapterOrPageIndex: Int,
    val startOffset: Int,
    val endOffset: Int,
    val selectedText: String,
    val colorKey: HighlightColor = HighlightColor.YELLOW,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
