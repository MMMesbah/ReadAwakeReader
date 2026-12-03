package com.readawake.reader.data.local

import androidx.room.TypeConverter

class BookConverters {
    @TypeConverter
    fun fromBookFormat(format: BookFormat): String = format.name

    @TypeConverter
    fun toBookFormat(value: String): BookFormat =
        BookFormat.entries.firstOrNull { it.name == value } ?: BookFormat.TXT
}
