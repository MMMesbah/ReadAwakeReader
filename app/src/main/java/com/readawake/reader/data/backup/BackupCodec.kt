package com.readawake.reader.data.backup

import com.readawake.reader.data.local.BookEntity
import com.readawake.reader.data.local.BookFormat
import com.readawake.reader.data.local.BookmarkEntity
import com.readawake.reader.data.local.FlashcardEntity
import com.readawake.reader.data.local.HighlightColor
import com.readawake.reader.data.local.HighlightEntity
import com.readawake.reader.data.local.PdfAnnotationEntity
import com.readawake.reader.data.local.PdfAnnotationTool
import com.readawake.reader.data.local.ReadingSessionEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupGoals(
    val dailyGoalMinutes: Int = 30,
    val weeklyGoalDays: Int = 5
)

data class ReadAwakeBackupPayload(
    val schemaVersion: Int = BackupCodec.CURRENT_SCHEMA_VERSION,
    val appVersionName: String,
    val exportedAtEpochMs: Long,
    val books: List<BookEntity>,
    val bookmarks: List<BookmarkEntity>,
    val highlights: List<HighlightEntity>,
    val pdfAnnotations: List<PdfAnnotationEntity>,
    val flashcards: List<FlashcardEntity>,
    val readingSessions: List<ReadingSessionEntity>,
    val goals: BackupGoals
)

sealed interface BackupDecodeResult {
    data class Success(val payload: ReadAwakeBackupPayload) : BackupDecodeResult
    data class Error(val message: String) : BackupDecodeResult
}

object BackupCodec {

    const val CURRENT_SCHEMA_VERSION = 1

    private val KNOWN_SECTION_KEYS = setOf(
        "books",
        "bookmarks",
        "highlights",
        "pdfAnnotations",
        "flashcards",
        "readingSessions",
        "goals"
    )

    fun encode(payload: ReadAwakeBackupPayload): String {
        val root = JSONObject().apply {
            put("schemaVersion", payload.schemaVersion)
            put("appVersionName", payload.appVersionName)
            put("exportedAtEpochMs", payload.exportedAtEpochMs)
            put("goals", JSONObject().apply {
                put("dailyGoalMinutes", payload.goals.dailyGoalMinutes.coerceIn(5, 600))
                put("weeklyGoalDays", payload.goals.weeklyGoalDays.coerceIn(1, 7))
            })
            put("books", JSONArray().apply {
                payload.books.forEach { put(encodeBook(it)) }
            })
            put("bookmarks", JSONArray().apply {
                payload.bookmarks.forEach { put(encodeBookmark(it)) }
            })
            put("highlights", JSONArray().apply {
                payload.highlights.forEach { put(encodeHighlight(it)) }
            })
            put("pdfAnnotations", JSONArray().apply {
                payload.pdfAnnotations.forEach { put(encodePdfAnnotation(it)) }
            })
            put("flashcards", JSONArray().apply {
                payload.flashcards.forEach { put(encodeFlashcard(it)) }
            })
            put("readingSessions", JSONArray().apply {
                payload.readingSessions.forEach { put(encodeSession(it)) }
            })
        }
        return root.toString(2)
    }

    fun decode(rawJson: String): BackupDecodeResult {
        if (rawJson.isBlank()) {
            return BackupDecodeResult.Error("Selected backup file is empty.")
        }

        return try {
            val root = JSONObject(rawJson.trim())
            if (!root.has("schemaVersion")) {
                return BackupDecodeResult.Error(
                    "Invalid backup file: missing schemaVersion header."
                )
            }

            val rawVersion = root.opt("schemaVersion")
            val schemaVersion = when (rawVersion) {
                is Number -> {
                    val d = rawVersion.toDouble()
                    if (d != rawVersion.toInt().toDouble()) {
                        return BackupDecodeResult.Error("Invalid backup schema version format.")
                    }
                    rawVersion.toInt()
                }
                else -> return BackupDecodeResult.Error("Invalid backup schema version format.")
            }

            if (schemaVersion <= 0) {
                return BackupDecodeResult.Error("Unsupported backup version: $schemaVersion.")
            }
            if (schemaVersion > CURRENT_SCHEMA_VERSION) {
                return BackupDecodeResult.Error(
                    "Backup schema v$schemaVersion is newer than this app supports (max v$CURRENT_SCHEMA_VERSION). Update ReadAwake Reader first."
                )
            }

            if (KNOWN_SECTION_KEYS.none { root.has(it) }) {
                return BackupDecodeResult.Error(
                    "Invalid ReadAwake backup: no library or study data sections found."
                )
            }

            val appVersionName = root.optString("appVersionName", "").trim()
            val exportedAtEpochMs = root.optLong("exportedAtEpochMs", 0L)

            val goals = parseGoals(root)
            val books = parseBooks(root)
            val bookmarks = parseBookmarks(root)
            val highlights = parseHighlights(root)
            val pdfAnnotations = parsePdfAnnotations(root)
            val flashcards = parseFlashcards(root)
            val readingSessions = parseReadingSessions(root)

            BackupDecodeResult.Success(
                ReadAwakeBackupPayload(
                    schemaVersion = schemaVersion,
                    appVersionName = appVersionName,
                    exportedAtEpochMs = exportedAtEpochMs,
                    books = books,
                    bookmarks = bookmarks,
                    highlights = highlights,
                    pdfAnnotations = pdfAnnotations,
                    flashcards = flashcards,
                    readingSessions = readingSessions,
                    goals = goals
                )
            )
        } catch (e: IllegalArgumentException) {
            BackupDecodeResult.Error(e.message ?: "Invalid data found in backup file.")
        } catch (_: Exception) {
            BackupDecodeResult.Error("Corrupt or unreadable JSON backup file.")
        }
    }

    private fun encodeBook(book: BookEntity): JSONObject = JSONObject().apply {
        put("id", book.id)
        put("title", book.title)
        put("author", book.author)
        put("uriString", book.uriString)
        put("format", book.format.name)
        put("totalPages", book.totalPages)
        put("currentPage", book.currentPage)
        put("progressPercent", book.progressPercent.toDouble())
        put("isFavorite", book.isFavorite)
        put("lastOpenedAt", book.lastOpenedAt ?: JSONObject.NULL)
        put("addedAt", book.addedAt)
        put("scrollIndex", book.scrollIndex)
        put("scrollOffset", book.scrollOffset)
        put("lastZoomScale", book.lastZoomScale.toDouble())
    }

    private fun encodeBookmark(bm: BookmarkEntity): JSONObject = JSONObject().apply {
        put("id", bm.id)
        put("bookId", bm.bookId)
        put("pageIndex", bm.pageIndex)
        put("chapterTitle", bm.chapterTitle)
        put("note", bm.note)
        put("createdAt", bm.createdAt)
    }

    private fun encodeHighlight(hl: HighlightEntity): JSONObject = JSONObject().apply {
        put("id", hl.id)
        put("bookId", hl.bookId)
        put("chapterOrPageIndex", hl.chapterOrPageIndex)
        put("startOffset", hl.startOffset)
        put("endOffset", hl.endOffset)
        put("selectedText", hl.selectedText)
        put("colorKey", hl.colorKey.name)
        put("note", hl.note)
        put("createdAt", hl.createdAt)
    }

    private fun encodePdfAnnotation(ann: PdfAnnotationEntity): JSONObject = JSONObject().apply {
        put("id", ann.id)
        put("bookId", ann.bookId)
        put("pageIndex", ann.pageIndex)
        put("toolType", ann.toolType.name)
        put("colorArgb", ann.colorArgb)
        put("strokeWidthNormalized", ann.strokeWidthNormalized.toDouble())
        put("pointsJson", ann.pointsJson)
        put("createdAt", ann.createdAt)
    }

    private fun encodeFlashcard(card: FlashcardEntity): JSONObject = JSONObject().apply {
        put("id", card.id)
        put("bookId", card.bookId ?: JSONObject.NULL)
        put("deckName", card.deckName)
        put("front", card.front)
        put("back", card.back)
        put("repetitions", card.repetitions)
        put("intervalDays", card.intervalDays)
        put("easeFactor", card.easeFactor.toDouble())
        put("nextReviewEpochDay", card.nextReviewEpochDay)
        put("createdAt", card.createdAt)
    }

    private fun encodeSession(session: ReadingSessionEntity): JSONObject = JSONObject().apply {
        put("id", session.id)
        put("bookId", session.bookId)
        put("dateEpochDay", session.dateEpochDay)
        put("durationSeconds", session.durationSeconds)
        put("pagesRead", session.pagesRead)
        put("timestamp", session.timestamp)
    }

    private fun parseGoals(root: JSONObject): BackupGoals {
        if (!root.has("goals") || root.isNull("goals")) return BackupGoals()
        val obj = root.optJSONObject("goals")
            ?: throw IllegalArgumentException("Invalid goals section in backup.")
        val daily = obj.optInt("dailyGoalMinutes", 30).coerceIn(5, 600)
        val weekly = obj.optInt("weeklyGoalDays", 5).coerceIn(1, 7)
        return BackupGoals(dailyGoalMinutes = daily, weeklyGoalDays = weekly)
    }

    private fun parseBooks(root: JSONObject): List<BookEntity> {
        val arr = requireOptionalArray(root, "books") ?: return emptyList()
        return List(arr.length()) { index ->
            val obj = arr.optJSONObject(index)
                ?: throw IllegalArgumentException("Invalid book entry at index $index.")
            val title = obj.optString("title", "").trim()
            val uriString = obj.optString("uriString", "").trim()
            if (title.isEmpty() || uriString.isEmpty()) {
                throw IllegalArgumentException("Book entry at index $index is missing title or URI.")
            }
            val formatName = obj.optString("format", "")
            val format = BookFormat.entries.firstOrNull { it.name == formatName }
                ?: throw IllegalArgumentException("Unsupported book format '$formatName'.")
            val totalPages = obj.optInt("totalPages", 1).coerceAtLeast(1)
            val currentPage = obj.optInt("currentPage", 0).coerceIn(0, (totalPages - 1).coerceAtLeast(0))
            val lastOpenedAt = if (obj.has("lastOpenedAt") && !obj.isNull("lastOpenedAt")) {
                obj.getLong("lastOpenedAt")
            } else {
                null
            }
            BookEntity(
                id = obj.optLong("id", 0L),
                title = title,
                author = obj.optString("author", ""),
                uriString = uriString,
                format = format,
                totalPages = totalPages,
                currentPage = currentPage,
                progressPercent = obj.optDouble("progressPercent", 0.0).toFloat().coerceIn(0f, 100f),
                isFavorite = obj.optBoolean("isFavorite", false),
                lastOpenedAt = lastOpenedAt,
                addedAt = obj.optLong("addedAt", System.currentTimeMillis()),
                scrollIndex = obj.optInt("scrollIndex", 0).coerceAtLeast(0),
                scrollOffset = obj.optInt("scrollOffset", 0).coerceAtLeast(0),
                lastZoomScale = obj.optDouble("lastZoomScale", 1.0).toFloat().coerceIn(1f, 4f)
            )
        }
    }

    private fun parseBookmarks(root: JSONObject): List<BookmarkEntity> {
        val arr = requireOptionalArray(root, "bookmarks") ?: return emptyList()
        return List(arr.length()) { index ->
            val obj = arr.optJSONObject(index)
                ?: throw IllegalArgumentException("Invalid bookmark entry at index $index.")
            BookmarkEntity(
                id = obj.optLong("id", 0L),
                bookId = obj.getLong("bookId"),
                pageIndex = obj.optInt("pageIndex", 0).coerceAtLeast(0),
                chapterTitle = obj.optString("chapterTitle", ""),
                note = obj.optString("note", ""),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }

    private fun parseHighlights(root: JSONObject): List<HighlightEntity> {
        val arr = requireOptionalArray(root, "highlights") ?: return emptyList()
        return List(arr.length()) { index ->
            val obj = arr.optJSONObject(index)
                ?: throw IllegalArgumentException("Invalid highlight entry at index $index.")
            val selectedText = obj.optString("selectedText", "")
            if (selectedText.isBlank()) {
                throw IllegalArgumentException("Highlight entry at index $index has blank text.")
            }
            val colorName = obj.optString("colorKey", HighlightColor.YELLOW.name)
            val color = HighlightColor.entries.firstOrNull { it.name == colorName }
                ?: HighlightColor.YELLOW
            val start = obj.optInt("startOffset", 0).coerceAtLeast(0)
            val end = obj.optInt("endOffset", start + 1).coerceAtLeast(start)
            HighlightEntity(
                id = obj.optLong("id", 0L),
                bookId = obj.getLong("bookId"),
                chapterOrPageIndex = obj.optInt("chapterOrPageIndex", 0).coerceAtLeast(0),
                startOffset = start,
                endOffset = end,
                selectedText = selectedText,
                colorKey = color,
                note = obj.optString("note", ""),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }

    private fun parsePdfAnnotations(root: JSONObject): List<PdfAnnotationEntity> {
        val arr = requireOptionalArray(root, "pdfAnnotations") ?: return emptyList()
        return List(arr.length()) { index ->
            val obj = arr.optJSONObject(index)
                ?: throw IllegalArgumentException("Invalid PDF annotation at index $index.")
            val toolName = obj.optString("toolType", "")
            val toolType = PdfAnnotationTool.entries.firstOrNull { it.name == toolName }
                ?: throw IllegalArgumentException("Invalid PDF annotation tool '$toolName'.")
            PdfAnnotationEntity(
                id = obj.optLong("id", 0L),
                bookId = obj.getLong("bookId"),
                pageIndex = obj.optInt("pageIndex", 0).coerceAtLeast(0),
                toolType = toolType,
                colorArgb = obj.getLong("colorArgb"),
                strokeWidthNormalized = obj.optDouble("strokeWidthNormalized", 0.006).toFloat()
                    .coerceIn(0.001f, 0.05f),
                pointsJson = obj.optString("pointsJson", "[]"),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }

    private fun parseFlashcards(root: JSONObject): List<FlashcardEntity> {
        val arr = requireOptionalArray(root, "flashcards") ?: return emptyList()
        return List(arr.length()) { index ->
            val obj = arr.optJSONObject(index)
                ?: throw IllegalArgumentException("Invalid flashcard at index $index.")
            val front = obj.optString("front", "").trim()
            val back = obj.optString("back", "").trim()
            if (front.isEmpty() || back.isEmpty()) {
                throw IllegalArgumentException("Flashcard at index $index is missing front or back.")
            }
            val bookId = if (obj.has("bookId") && !obj.isNull("bookId")) {
                obj.getLong("bookId")
            } else {
                null
            }
            FlashcardEntity(
                id = obj.optLong("id", 0L),
                bookId = bookId,
                deckName = obj.optString("deckName", "General Study").ifBlank { "General Study" },
                front = front,
                back = back,
                repetitions = obj.optInt("repetitions", 0).coerceAtLeast(0),
                intervalDays = obj.optInt("intervalDays", 0).coerceAtLeast(0),
                easeFactor = obj.optDouble("easeFactor", 2.5).toFloat().coerceAtLeast(1.3f),
                nextReviewEpochDay = obj.getLong("nextReviewEpochDay"),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }

    private fun parseReadingSessions(root: JSONObject): List<ReadingSessionEntity> {
        val arr = requireOptionalArray(root, "readingSessions") ?: return emptyList()
        return List(arr.length()) { index ->
            val obj = arr.optJSONObject(index)
                ?: throw IllegalArgumentException("Invalid reading session at index $index.")
            ReadingSessionEntity(
                id = obj.optLong("id", 0L),
                bookId = obj.getLong("bookId"),
                dateEpochDay = obj.getLong("dateEpochDay"),
                durationSeconds = obj.optLong("durationSeconds", 0L).coerceAtLeast(0L),
                pagesRead = obj.optInt("pagesRead", 0).coerceAtLeast(0),
                timestamp = obj.optLong("timestamp", System.currentTimeMillis())
            )
        }
    }

    private fun requireOptionalArray(root: JSONObject, key: String): JSONArray? {
        if (!root.has(key) || root.isNull(key)) return null
        return root.optJSONArray(key)
            ?: throw IllegalArgumentException("Section '$key' must be a JSON array.")
    }
}
