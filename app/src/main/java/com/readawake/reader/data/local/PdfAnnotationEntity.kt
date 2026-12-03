package com.readawake.reader.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pdf_annotations",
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
        Index(value = ["bookId", "pageIndex"])
    ]
)
data class PdfAnnotationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val bookId: Long,
    val pageIndex: Int,
    val toolType: PdfAnnotationTool,
    val colorArgb: Long,
    val strokeWidthNormalized: Float,
    val pointsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)
