package com.readawake.reader.data.local

enum class BookFormat(val label: String, val extension: String, val mimeType: String) {
    PDF("PDF", "pdf", "application/pdf"),
    EPUB("EPUB", "epub", "application/epub+zip"),
    TXT("TXT", "txt", "text/plain");

    companion object {
        fun fromMimeOrName(mimeType: String?, fileName: String?): BookFormat? {
            val normalizedMime = mimeType?.lowercase()?.substringBefore(';')?.trim()
            when (normalizedMime) {
                "application/pdf" -> return PDF
                "application/epub+zip", "application/epub" -> return EPUB
                "text/plain" -> return TXT
            }

            val ext = fileName?.substringAfterLast('.', "")?.lowercase()?.trim()
            return when (ext) {
                "pdf" -> PDF
                "epub" -> EPUB
                "txt", "text" -> TXT
                else -> null
            }
        }
    }
}
