package com.readawake.reader.`data`.local

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class ReadAwakeDatabase_Impl : ReadAwakeDatabase() {
  private val _bookDao: Lazy<BookDao> = lazy {
    BookDao_Impl(this)
  }

  private val _readingSessionDao: Lazy<ReadingSessionDao> = lazy {
    ReadingSessionDao_Impl(this)
  }

  private val _bookmarkDao: Lazy<BookmarkDao> = lazy {
    BookmarkDao_Impl(this)
  }

  private val _highlightDao: Lazy<HighlightDao> = lazy {
    HighlightDao_Impl(this)
  }

  private val _pdfAnnotationDao: Lazy<PdfAnnotationDao> = lazy {
    PdfAnnotationDao_Impl(this)
  }

  private val _flashcardDao: Lazy<FlashcardDao> = lazy {
    FlashcardDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(4, "c314fb9fd605b1d5d7d29fa079752ca4", "910565aad50db026cc35510fd3e7e2d4") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `books` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `author` TEXT NOT NULL, `uriString` TEXT NOT NULL, `format` TEXT NOT NULL, `totalPages` INTEGER NOT NULL, `currentPage` INTEGER NOT NULL, `progressPercent` REAL NOT NULL, `isFavorite` INTEGER NOT NULL, `lastOpenedAt` INTEGER, `addedAt` INTEGER NOT NULL, `scrollIndex` INTEGER NOT NULL, `scrollOffset` INTEGER NOT NULL)")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_books_uriString` ON `books` (`uriString`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `reading_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `durationSeconds` INTEGER NOT NULL, `pagesRead` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL, FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_reading_sessions_bookId` ON `reading_sessions` (`bookId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_reading_sessions_dateEpochDay` ON `reading_sessions` (`dateEpochDay`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `bookmarks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER NOT NULL, `pageIndex` INTEGER NOT NULL, `chapterTitle` TEXT NOT NULL, `note` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_bookmarks_bookId` ON `bookmarks` (`bookId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_bookmarks_bookId_pageIndex` ON `bookmarks` (`bookId`, `pageIndex`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `highlights` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER NOT NULL, `chapterOrPageIndex` INTEGER NOT NULL, `startOffset` INTEGER NOT NULL, `endOffset` INTEGER NOT NULL, `selectedText` TEXT NOT NULL, `colorKey` TEXT NOT NULL, `note` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_highlights_bookId` ON `highlights` (`bookId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_highlights_bookId_chapterOrPageIndex` ON `highlights` (`bookId`, `chapterOrPageIndex`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `pdf_annotations` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER NOT NULL, `pageIndex` INTEGER NOT NULL, `toolType` TEXT NOT NULL, `colorArgb` INTEGER NOT NULL, `strokeWidthNormalized` REAL NOT NULL, `pointsJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_pdf_annotations_bookId` ON `pdf_annotations` (`bookId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_pdf_annotations_bookId_pageIndex` ON `pdf_annotations` (`bookId`, `pageIndex`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `flashcards` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER, `deckName` TEXT NOT NULL, `front` TEXT NOT NULL, `back` TEXT NOT NULL, `repetitions` INTEGER NOT NULL, `intervalDays` INTEGER NOT NULL, `easeFactor` REAL NOT NULL, `nextReviewEpochDay` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_flashcards_bookId` ON `flashcards` (`bookId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_flashcards_deckName` ON `flashcards` (`deckName`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_flashcards_nextReviewEpochDay` ON `flashcards` (`nextReviewEpochDay`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'c314fb9fd605b1d5d7d29fa079752ca4')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `books`")
        connection.execSQL("DROP TABLE IF EXISTS `reading_sessions`")
        connection.execSQL("DROP TABLE IF EXISTS `bookmarks`")
        connection.execSQL("DROP TABLE IF EXISTS `highlights`")
        connection.execSQL("DROP TABLE IF EXISTS `pdf_annotations`")
        connection.execSQL("DROP TABLE IF EXISTS `flashcards`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        connection.execSQL("PRAGMA foreign_keys = ON")
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection): RoomOpenDelegate.ValidationResult {
        val _columnsBooks: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsBooks.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("title", TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("author", TableInfo.Column("author", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("uriString", TableInfo.Column("uriString", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("format", TableInfo.Column("format", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("totalPages", TableInfo.Column("totalPages", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("currentPage", TableInfo.Column("currentPage", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("progressPercent", TableInfo.Column("progressPercent", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("isFavorite", TableInfo.Column("isFavorite", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("lastOpenedAt", TableInfo.Column("lastOpenedAt", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("addedAt", TableInfo.Column("addedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("scrollIndex", TableInfo.Column("scrollIndex", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBooks.put("scrollOffset", TableInfo.Column("scrollOffset", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysBooks: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesBooks: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesBooks.add(TableInfo.Index("index_books_uriString", true, listOf("uriString"), listOf("ASC")))
        val _infoBooks: TableInfo = TableInfo("books", _columnsBooks, _foreignKeysBooks, _indicesBooks)
        val _existingBooks: TableInfo = read(connection, "books")
        if (!_infoBooks.equals(_existingBooks)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |books(com.readawake.reader.data.local.BookEntity).
              | Expected:
              |""".trimMargin() + _infoBooks + """
              |
              | Found:
              |""".trimMargin() + _existingBooks)
        }
        val _columnsReadingSessions: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsReadingSessions.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReadingSessions.put("bookId", TableInfo.Column("bookId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReadingSessions.put("dateEpochDay", TableInfo.Column("dateEpochDay", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReadingSessions.put("durationSeconds", TableInfo.Column("durationSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReadingSessions.put("pagesRead", TableInfo.Column("pagesRead", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReadingSessions.put("timestamp", TableInfo.Column("timestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysReadingSessions: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysReadingSessions.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION", listOf("bookId"), listOf("id")))
        val _indicesReadingSessions: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesReadingSessions.add(TableInfo.Index("index_reading_sessions_bookId", false, listOf("bookId"), listOf("ASC")))
        _indicesReadingSessions.add(TableInfo.Index("index_reading_sessions_dateEpochDay", false, listOf("dateEpochDay"), listOf("ASC")))
        val _infoReadingSessions: TableInfo = TableInfo("reading_sessions", _columnsReadingSessions, _foreignKeysReadingSessions, _indicesReadingSessions)
        val _existingReadingSessions: TableInfo = read(connection, "reading_sessions")
        if (!_infoReadingSessions.equals(_existingReadingSessions)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |reading_sessions(com.readawake.reader.data.local.ReadingSessionEntity).
              | Expected:
              |""".trimMargin() + _infoReadingSessions + """
              |
              | Found:
              |""".trimMargin() + _existingReadingSessions)
        }
        val _columnsBookmarks: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsBookmarks.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBookmarks.put("bookId", TableInfo.Column("bookId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBookmarks.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBookmarks.put("chapterTitle", TableInfo.Column("chapterTitle", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBookmarks.put("note", TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBookmarks.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysBookmarks: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysBookmarks.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION", listOf("bookId"), listOf("id")))
        val _indicesBookmarks: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesBookmarks.add(TableInfo.Index("index_bookmarks_bookId", false, listOf("bookId"), listOf("ASC")))
        _indicesBookmarks.add(TableInfo.Index("index_bookmarks_bookId_pageIndex", false, listOf("bookId", "pageIndex"), listOf("ASC", "ASC")))
        val _infoBookmarks: TableInfo = TableInfo("bookmarks", _columnsBookmarks, _foreignKeysBookmarks, _indicesBookmarks)
        val _existingBookmarks: TableInfo = read(connection, "bookmarks")
        if (!_infoBookmarks.equals(_existingBookmarks)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |bookmarks(com.readawake.reader.data.local.BookmarkEntity).
              | Expected:
              |""".trimMargin() + _infoBookmarks + """
              |
              | Found:
              |""".trimMargin() + _existingBookmarks)
        }
        val _columnsHighlights: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsHighlights.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("bookId", TableInfo.Column("bookId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("chapterOrPageIndex", TableInfo.Column("chapterOrPageIndex", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("startOffset", TableInfo.Column("startOffset", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("endOffset", TableInfo.Column("endOffset", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("selectedText", TableInfo.Column("selectedText", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("colorKey", TableInfo.Column("colorKey", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("note", TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHighlights.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysHighlights: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysHighlights.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION", listOf("bookId"), listOf("id")))
        val _indicesHighlights: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesHighlights.add(TableInfo.Index("index_highlights_bookId", false, listOf("bookId"), listOf("ASC")))
        _indicesHighlights.add(TableInfo.Index("index_highlights_bookId_chapterOrPageIndex", false, listOf("bookId", "chapterOrPageIndex"), listOf("ASC", "ASC")))
        val _infoHighlights: TableInfo = TableInfo("highlights", _columnsHighlights, _foreignKeysHighlights, _indicesHighlights)
        val _existingHighlights: TableInfo = read(connection, "highlights")
        if (!_infoHighlights.equals(_existingHighlights)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |highlights(com.readawake.reader.data.local.HighlightEntity).
              | Expected:
              |""".trimMargin() + _infoHighlights + """
              |
              | Found:
              |""".trimMargin() + _existingHighlights)
        }
        val _columnsPdfAnnotations: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsPdfAnnotations.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPdfAnnotations.put("bookId", TableInfo.Column("bookId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPdfAnnotations.put("pageIndex", TableInfo.Column("pageIndex", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPdfAnnotations.put("toolType", TableInfo.Column("toolType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPdfAnnotations.put("colorArgb", TableInfo.Column("colorArgb", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPdfAnnotations.put("strokeWidthNormalized", TableInfo.Column("strokeWidthNormalized", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPdfAnnotations.put("pointsJson", TableInfo.Column("pointsJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPdfAnnotations.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysPdfAnnotations: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysPdfAnnotations.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION", listOf("bookId"), listOf("id")))
        val _indicesPdfAnnotations: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesPdfAnnotations.add(TableInfo.Index("index_pdf_annotations_bookId", false, listOf("bookId"), listOf("ASC")))
        _indicesPdfAnnotations.add(TableInfo.Index("index_pdf_annotations_bookId_pageIndex", false, listOf("bookId", "pageIndex"), listOf("ASC", "ASC")))
        val _infoPdfAnnotations: TableInfo = TableInfo("pdf_annotations", _columnsPdfAnnotations, _foreignKeysPdfAnnotations, _indicesPdfAnnotations)
        val _existingPdfAnnotations: TableInfo = read(connection, "pdf_annotations")
        if (!_infoPdfAnnotations.equals(_existingPdfAnnotations)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |pdf_annotations(com.readawake.reader.data.local.PdfAnnotationEntity).
              | Expected:
              |""".trimMargin() + _infoPdfAnnotations + """
              |
              | Found:
              |""".trimMargin() + _existingPdfAnnotations)
        }
        val _columnsFlashcards: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsFlashcards.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsFlashcards.put("bookId", TableInfo.Column("bookId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsFlashcards.put("deckName", TableInfo.Column("deckName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsFlashcards.put("front", TableInfo.Column("front", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsFlashcards.put("back", TableInfo.Column("back", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsFlashcards.put("repetitions", TableInfo.Column("repetitions", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsFlashcards.put("intervalDays", TableInfo.Column("intervalDays", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsFlashcards.put("easeFactor", TableInfo.Column("easeFactor", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsFlashcards.put("nextReviewEpochDay", TableInfo.Column("nextReviewEpochDay", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsFlashcards.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysFlashcards: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysFlashcards.add(TableInfo.ForeignKey("books", "CASCADE", "NO ACTION", listOf("bookId"), listOf("id")))
        val _indicesFlashcards: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesFlashcards.add(TableInfo.Index("index_flashcards_bookId", false, listOf("bookId"), listOf("ASC")))
        _indicesFlashcards.add(TableInfo.Index("index_flashcards_deckName", false, listOf("deckName"), listOf("ASC")))
        _indicesFlashcards.add(TableInfo.Index("index_flashcards_nextReviewEpochDay", false, listOf("nextReviewEpochDay"), listOf("ASC")))
        val _infoFlashcards: TableInfo = TableInfo("flashcards", _columnsFlashcards, _foreignKeysFlashcards, _indicesFlashcards)
        val _existingFlashcards: TableInfo = read(connection, "flashcards")
        if (!_infoFlashcards.equals(_existingFlashcards)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |flashcards(com.readawake.reader.data.local.FlashcardEntity).
              | Expected:
              |""".trimMargin() + _infoFlashcards + """
              |
              | Found:
              |""".trimMargin() + _existingFlashcards)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "books", "reading_sessions", "bookmarks", "highlights", "pdf_annotations", "flashcards")
  }

  public override fun clearAllTables() {
    super.performClear(true, "books", "reading_sessions", "bookmarks", "highlights", "pdf_annotations", "flashcards")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(BookDao::class, BookDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(ReadingSessionDao::class, ReadingSessionDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(BookmarkDao::class, BookmarkDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(HighlightDao::class, HighlightDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(PdfAnnotationDao::class, PdfAnnotationDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(FlashcardDao::class, FlashcardDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>): List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun bookDao(): BookDao = _bookDao.value

  public override fun readingSessionDao(): ReadingSessionDao = _readingSessionDao.value

  public override fun bookmarkDao(): BookmarkDao = _bookmarkDao.value

  public override fun highlightDao(): HighlightDao = _highlightDao.value

  public override fun pdfAnnotationDao(): PdfAnnotationDao = _pdfAnnotationDao.value

  public override fun flashcardDao(): FlashcardDao = _flashcardDao.value
}
