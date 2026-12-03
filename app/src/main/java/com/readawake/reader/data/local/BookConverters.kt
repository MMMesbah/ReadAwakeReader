package com.readawake.reader.data.local

import androidx.room.TypeConverter

class BookConverters {
    @TypeConverter
    fun fromBookFormat(format: BookFormat): String = format.name

    @TypeConverter
    fun toBookFormat(value: String): BookFormat =
        BookFormat.entries.firstOrNull { it.name == value } ?: BookFormat.TXT

    @TypeConverter
    fun fromHighlightColor(color: HighlightColor): String = color.name

    @TypeConverter
    fun toHighlightColor(value: String): HighlightColor =
        HighlightColor.entries.firstOrNull { it.name == value } ?: HighlightColor.YELLOW

    @TypeConverter
    fun fromPdfAnnotationTool(tool: PdfAnnotationTool): String = tool.name

    @TypeConverter
    fun toPdfAnnotationTool(value: String): PdfAnnotationTool =
        PdfAnnotationTool.entries.firstOrNull { it.name == value } ?: PdfAnnotationTool.PEN
}
