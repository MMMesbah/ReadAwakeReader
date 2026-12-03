package com.readawake.reader.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.readawake.reader.data.local.BookDao
import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.domain.ReadingProgressCalculator
import com.readawake.reader.engine.epub.EpubBook
import com.readawake.reader.engine.epub.EpubParser
import com.readawake.reader.engine.txt.TxtBook
import com.readawake.reader.engine.txt.TxtDocumentParser
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class BookRepository(
    private val context: Context,
    private val bookDao: BookDao
) {

    fun observeAllBooks(): Flow<List<BookEntity>> = bookDao.observeAllBooks()

    fun observeBookById(id: Long): Flow<BookEntity?> = bookDao.observeById(id)

    suspend fun getBookById(id: Long): BookEntity? = withContext(Dispatchers.IO) {
        bookDao.getById(id)
    }

    suspend fun setFavorite(id: Long, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        bookDao.setFavorite(id, isFavorite)
    }

    suspend fun updateZoomScale(id: Long, zoomScale: Float) = withContext(Dispatchers.IO) {
        bookDao.updateZoomScale(id, zoomScale.coerceIn(1f, 4f))
    }

    suspend fun deleteBook(book: BookEntity) = withContext(Dispatchers.IO) {
        bookDao.deleteById(book.id)
        val uri = book.uriString.toUri()
        if (uri.scheme == "file") {
            val path = uri.path
            val booksDir = File(context.filesDir, "books").absolutePath
            if (path != null && path.startsWith(booksDir)) {
                runCatching { File(path).delete() }
            }
        }
        val cachedEpub = epubCacheFileFor(book.uriString)
        if (cachedEpub.exists()) {
            runCatching { cachedEpub.delete() }
        }
    }

    suspend fun updateReadingProgress(
        bookId: Long,
        currentPage: Int,
        totalPages: Int,
        progressPercent: Float,
        scrollIndex: Int,
        scrollOffset: Int
    ) = withContext(Dispatchers.IO) {
        bookDao.updateProgress(
            id = bookId,
            currentPage = currentPage,
            totalPages = totalPages.coerceAtLeast(1),
            progressPercent = progressPercent.coerceIn(0f, 100f),
            lastOpenedAt = System.currentTimeMillis(),
            scrollIndex = scrollIndex.coerceAtLeast(0),
            scrollOffset = scrollOffset.coerceAtLeast(0)
        )
    }

    suspend fun importBook(
        uri: Uri,
        explicitMimeType: String? = null
    ): Result<BookEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val rawUriString = uri.toString()
            bookDao.getByUri(rawUriString)?.let { return@runCatching it }

            var hasPersistentPermission = false
            if (uri.scheme == "content") {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                hasPersistentPermission = context.contentResolver.persistedUriPermissions.any {
                    it.uri == uri && it.isReadPermission
                }
            }

            val displayName = resolveDisplayName(uri)
            val resolvedMime = explicitMimeType
                ?: runCatching { context.contentResolver.getType(uri) }.getOrNull()

            val format = BookFormat.fromMimeOrName(resolvedMime, displayName)
                ?: throw IllegalArgumentException(
                    "Unsupported format. Please select a PDF, EPUB, or TXT file."
                )

            val fallbackTitle = displayName
                ?.substringBeforeLast('.')
                ?.takeIf { it.isNotBlank() }
                ?: "Untitled ${format.label}"

            val finalUri: Uri = if (uri.scheme == "content" && !hasPersistentPermission) {
                copyUriToInternalBooks(uri, format.extension)
            } else {
                uri
            }
            val finalUriString = finalUri.toString()

            bookDao.getByUri(finalUriString)?.let { return@runCatching it }

            val extracted = extractMetadata(finalUri, format, fallbackTitle)
            val now = System.currentTimeMillis()
            val entity = BookEntity(
                title = extracted.title,
                author = extracted.author,
                uriString = finalUriString,
                format = format,
                totalPages = extracted.totalPages.coerceAtLeast(1),
                currentPage = 0,
                progressPercent = ReadingProgressCalculator.calculatePageProgress(
                    currentPage = 0,
                    totalPages = extracted.totalPages.coerceAtLeast(1),
                    hasOpened = false
                ),
                isFavorite = false,
                lastOpenedAt = null,
                addedAt = now,
                scrollIndex = 0,
                scrollOffset = 0
            )
            val insertedId = bookDao.insert(entity)
            entity.copy(id = insertedId)
        }
    }

    suspend fun loadEpubBook(book: BookEntity): EpubBook = withContext(Dispatchers.IO) {
        val localFile = resolveLocalEpubFile(book.uriString)
        EpubParser.parse(localFile, fallbackTitle = book.title)
    }

    suspend fun loadTxtBook(book: BookEntity): TxtBook = withContext(Dispatchers.IO) {
        openInputStream(book.uriString.toUri()).use { stream ->
            TxtDocumentParser.parse(stream, title = book.title)
        }
    }

    private data class ExtractedMetadata(
        val title: String,
        val author: String,
        val totalPages: Int
    )

    private fun extractMetadata(
        uri: Uri,
        format: BookFormat,
        fallbackTitle: String
    ): ExtractedMetadata {
        return when (format) {
            BookFormat.PDF -> {
                val pageCount = openPdfDescriptor(uri)?.use { pfd ->
                    PdfRenderer(pfd).use { renderer -> renderer.pageCount }
                } ?: 1
                ExtractedMetadata(
                    title = fallbackTitle,
                    author = "",
                    totalPages = pageCount.coerceAtLeast(1)
                )
            }
            BookFormat.EPUB -> {
                val epubFile = resolveLocalEpubFile(uri.toString())
                val summary = EpubParser.parseMetadata(epubFile, fallbackTitle)
                ExtractedMetadata(
                    title = summary.title.ifBlank { fallbackTitle },
                    author = summary.author,
                    totalPages = summary.chapterCount.coerceAtLeast(1)
                )
            }
            BookFormat.TXT -> {
                val parsed = openInputStream(uri).use { stream ->
                    TxtDocumentParser.parse(stream, title = fallbackTitle)
                }
                ExtractedMetadata(
                    title = fallbackTitle,
                    author = "",
                    totalPages = parsed.totalPages.coerceAtLeast(1)
                )
            }
        }
    }

    private fun openPdfDescriptor(uri: Uri): ParcelFileDescriptor? {
        return if (uri.scheme == "file") {
            val path = uri.path ?: return null
            ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY)
        } else {
            context.contentResolver.openFileDescriptor(uri, "r")
        }
    }

    private fun openInputStream(uri: Uri): InputStream {
        return if (uri.scheme == "file") {
            val path = uri.path ?: throw IllegalStateException("Invalid file URI")
            File(path).inputStream()
        } else {
            context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Unable to open book stream")
        }
    }

    private fun resolveLocalEpubFile(uriString: String): File {
        val uri = uriString.toUri()
        if (uri.scheme == "file") {
            val path = uri.path ?: throw IllegalStateException("Invalid EPUB file URI")
            val file = File(path)
            if (file.exists()) return file
        }
        val cacheFile = epubCacheFileFor(uriString)
        if (cacheFile.exists() && cacheFile.length() > 0L) {
            return cacheFile
        }
        cacheFile.parentFile?.mkdirs()
        openInputStream(uri).use { input ->
            cacheFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        return cacheFile
    }

    private fun epubCacheFileFor(uriString: String): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(uriString.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(24)
        return File(File(context.cacheDir, "epub_cache"), "$digest.epub")
    }

    private fun copyUriToInternalBooks(uri: Uri, extension: String): Uri {
        val booksDir = File(context.filesDir, "books").apply { mkdirs() }
        val targetFile = File(booksDir, "${UUID.randomUUID()}.$extension")
        openInputStream(uri).use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        return Uri.fromFile(targetFile)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        if (uri.scheme == "file") {
            return uri.lastPathSegment
        }
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment
    }
}
