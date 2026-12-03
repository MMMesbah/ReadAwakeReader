package com.readawake.reader.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.readawake.reader.data.local.BookDao
import com.readawake.reader.data.local.BookmarkDao
import com.readawake.reader.data.local.FlashcardDao
import com.readawake.reader.data.local.HighlightDao
import com.readawake.reader.data.local.PdfAnnotationDao
import com.readawake.reader.data.local.ReadAwakeDatabase
import com.readawake.reader.data.local.ReadingSessionDao
import com.readawake.reader.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class BackupExportSummary(
    val bookCount: Int,
    val bookmarkCount: Int,
    val highlightCount: Int,
    val annotationCount: Int,
    val flashcardCount: Int,
    val sessionCount: Int
)

data class BackupRestoreSummary(
    val booksAdded: Int,
    val booksUpdated: Int,
    val bookmarksRestored: Int,
    val highlightsRestored: Int,
    val annotationsRestored: Int,
    val flashcardsRestored: Int,
    val sessionsRestored: Int,
    val goals: BackupGoals
)

class BackupManager(
    private val database: ReadAwakeDatabase,
    private val bookDao: BookDao,
    private val bookmarkDao: BookmarkDao,
    private val highlightDao: HighlightDao,
    private val pdfAnnotationDao: PdfAnnotationDao,
    private val flashcardDao: FlashcardDao,
    private val readingSessionDao: ReadingSessionDao,
    private val preferencesRepository: UserPreferencesRepository
) {

    suspend fun exportBackupToUri(
        context: Context,
        uri: Uri,
        appVersionName: String
    ): Result<BackupExportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val books = bookDao.getAllBooks()
            val bookmarks = bookmarkDao.observeAllBookmarks().first()
            val highlights = highlightDao.observeAllHighlights().first()
            val annotations = pdfAnnotationDao.getAllAnnotations()
            val flashcards = flashcardDao.observeAllFlashcards().first()
            val sessions = readingSessionDao.observeAllSessions().first()
            val settings = preferencesRepository.settingsFlow.first()

            val payload = ReadAwakeBackupPayload(
                schemaVersion = BackupCodec.CURRENT_SCHEMA_VERSION,
                appVersionName = appVersionName,
                exportedAtEpochMs = System.currentTimeMillis(),
                books = books,
                bookmarks = bookmarks,
                highlights = highlights,
                pdfAnnotations = annotations,
                flashcards = flashcards,
                readingSessions = sessions,
                goals = BackupGoals(
                    dailyGoalMinutes = settings.dailyGoalMinutes,
                    weeklyGoalDays = settings.weeklyGoalDays
                )
            )
            val json = BackupCodec.encode(payload)
            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Unable to open destination file for backup.")
            outputStream.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
            }

            BackupExportSummary(
                bookCount = books.size,
                bookmarkCount = bookmarks.size,
                highlightCount = highlights.size,
                annotationCount = annotations.size,
                flashcardCount = flashcards.size,
                sessionCount = sessions.size
            )
        }
    }

    suspend fun importBackupFromUri(
        context: Context,
        uri: Uri
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Unable to read selected backup file.")
            val rawJson = inputStream.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            }

            val decoded = BackupCodec.decode(rawJson)
            if (decoded is BackupDecodeResult.Error) {
                throw IllegalArgumentException(decoded.message)
            }
            val payload = (decoded as BackupDecodeResult.Success).payload
            restorePayload(payload)
        }
    }

    suspend fun restorePayload(payload: ReadAwakeBackupPayload): BackupRestoreSummary =
        withContext(Dispatchers.IO) {
            var booksAdded = 0
            var booksUpdated = 0
            var bookmarksRestored = 0
            var highlightsRestored = 0
            var annotationsRestored = 0
            var flashcardsRestored = 0
            var sessionsRestored = 0

            database.withTransaction {
                val bookIdMap = HashMap<Long, Long>(payload.books.size)

                for (backupBook in payload.books) {
                    val existing = bookDao.getByUri(backupBook.uriString)
                    if (existing == null) {
                        val insertedId = bookDao.insert(backupBook.copy(id = 0L))
                        bookIdMap[backupBook.id] = insertedId
                        booksAdded++
                    } else {
                        bookIdMap[backupBook.id] = existing.id
                        val shouldTakeBackupProgress =
                            (backupBook.lastOpenedAt ?: 0L) > (existing.lastOpenedAt ?: 0L) ||
                                backupBook.progressPercent > existing.progressPercent
                        val merged = existing.copy(
                            isFavorite = existing.isFavorite || backupBook.isFavorite,
                            currentPage = if (shouldTakeBackupProgress) backupBook.currentPage else existing.currentPage,
                            totalPages = maxOf(existing.totalPages, backupBook.totalPages),
                            progressPercent = if (shouldTakeBackupProgress) backupBook.progressPercent else existing.progressPercent,
                            lastOpenedAt = maxNullable(existing.lastOpenedAt, backupBook.lastOpenedAt),
                            scrollIndex = if (shouldTakeBackupProgress) backupBook.scrollIndex else existing.scrollIndex,
                            scrollOffset = if (shouldTakeBackupProgress) backupBook.scrollOffset else existing.scrollOffset,
                            lastZoomScale = if (existing.lastZoomScale == 1f) backupBook.lastZoomScale else existing.lastZoomScale
                        )
                        if (merged != existing) {
                            bookDao.update(merged)
                            booksUpdated++
                        }
                    }
                }

                // Bookmarks (deduplicated per book+page+note)
                val existingBookmarks = bookmarkDao.observeAllBookmarks().first().toMutableList()
                for (bm in payload.bookmarks) {
                    val targetBookId = bookIdMap[bm.bookId] ?: continue
                    val duplicate = existingBookmarks.firstOrNull {
                        it.bookId == targetBookId && it.pageIndex == bm.pageIndex
                    }
                    if (duplicate == null) {
                        val insertedId = bookmarkDao.insert(bm.copy(id = 0L, bookId = targetBookId))
                        existingBookmarks.add(bm.copy(id = insertedId, bookId = targetBookId))
                        bookmarksRestored++
                    } else if (duplicate.note.isBlank() && bm.note.isNotBlank()) {
                        bookmarkDao.updateNote(duplicate.id, bm.note)
                        bookmarksRestored++
                    }
                }

                // Highlights (deduplicated by anchor & selected text)
                val existingHighlights = highlightDao.observeAllHighlights().first()
                    .mapTo(HashSet()) { listOf(it.bookId, it.chapterOrPageIndex, it.startOffset, it.endOffset, it.selectedText) }
                for (hl in payload.highlights) {
                    val targetBookId = bookIdMap[hl.bookId] ?: continue
                    val key = listOf(targetBookId, hl.chapterOrPageIndex, hl.startOffset, hl.endOffset, hl.selectedText)
                    if (existingHighlights.add(key)) {
                        highlightDao.insert(hl.copy(id = 0L, bookId = targetBookId))
                        highlightsRestored++
                    }
                }

                // PDF Annotations (deduplicated by page+tool+points+timestamp)
                val existingAnnotations = pdfAnnotationDao.getAllAnnotations()
                    .mapTo(HashSet()) { listOf(it.bookId, it.pageIndex, it.toolType.name, it.pointsJson, it.createdAt) }
                for (ann in payload.pdfAnnotations) {
                    val targetBookId = bookIdMap[ann.bookId] ?: continue
                    val key = listOf(targetBookId, ann.pageIndex, ann.toolType.name, ann.pointsJson, ann.createdAt)
                    if (existingAnnotations.add(key)) {
                        pdfAnnotationDao.insert(ann.copy(id = 0L, bookId = targetBookId))
                        annotationsRestored++
                    }
                }

                // Flashcards (nullable bookId mapped cleanly)
                val existingCards = flashcardDao.observeAllFlashcards().first()
                    .mapTo(HashSet()) { Triple(it.deckName, it.front, it.back) }
                for (card in payload.flashcards) {
                    val key = Triple(card.deckName, card.front, card.back)
                    if (existingCards.add(key)) {
                        val mappedBookId = card.bookId?.let { bookIdMap[it] }
                        flashcardDao.insert(card.copy(id = 0L, bookId = mappedBookId))
                        flashcardsRestored++
                    }
                }

                // Reading Sessions (deduplicated by book+day+timestamp+duration)
                val existingSessions = readingSessionDao.observeAllSessions().first()
                    .mapTo(HashSet()) { listOf(it.bookId, it.dateEpochDay, it.durationSeconds, it.timestamp) }
                for (session in payload.readingSessions) {
                    val targetBookId = bookIdMap[session.bookId] ?: continue
                    val key = listOf(targetBookId, session.dateEpochDay, session.durationSeconds, session.timestamp)
                    if (existingSessions.add(key)) {
                        readingSessionDao.insert(session.copy(id = 0L, bookId = targetBookId))
                        sessionsRestored++
                    }
                }
            }

            preferencesRepository.setDailyGoalMinutes(payload.goals.dailyGoalMinutes)
            preferencesRepository.setWeeklyGoalDays(payload.goals.weeklyGoalDays)

            BackupRestoreSummary(
                booksAdded = booksAdded,
                booksUpdated = booksUpdated,
                bookmarksRestored = bookmarksRestored,
                highlightsRestored = highlightsRestored,
                annotationsRestored = annotationsRestored,
                flashcardsRestored = flashcardsRestored,
                sessionsRestored = sessionsRestored,
                goals = payload.goals
            )
        }

    private fun maxNullable(a: Long?, b: Long?): Long? = when {
        a == null -> b
        b == null -> a
        else -> maxOf(a, b)
    }
}
