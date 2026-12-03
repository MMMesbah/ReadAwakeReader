package com.readawake.reader.`data`.local

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class HighlightDao_Impl(
  __db: RoomDatabase,
) : HighlightDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfHighlightEntity: EntityInsertAdapter<HighlightEntity>

  private val __bookConverters: BookConverters = BookConverters()

  private val __updateAdapterOfHighlightEntity: EntityDeleteOrUpdateAdapter<HighlightEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfHighlightEntity = object : EntityInsertAdapter<HighlightEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `highlights` (`id`,`bookId`,`chapterOrPageIndex`,`startOffset`,`endOffset`,`selectedText`,`colorKey`,`note`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: HighlightEntity) {
        statement.bindLong(1, entity.id)
        statement.bindLong(2, entity.bookId)
        statement.bindLong(3, entity.chapterOrPageIndex.toLong())
        statement.bindLong(4, entity.startOffset.toLong())
        statement.bindLong(5, entity.endOffset.toLong())
        statement.bindText(6, entity.selectedText)
        val _tmp: String = __bookConverters.fromHighlightColor(entity.colorKey)
        statement.bindText(7, _tmp)
        statement.bindText(8, entity.note)
        statement.bindLong(9, entity.createdAt)
      }
    }
    this.__updateAdapterOfHighlightEntity = object : EntityDeleteOrUpdateAdapter<HighlightEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `highlights` SET `id` = ?,`bookId` = ?,`chapterOrPageIndex` = ?,`startOffset` = ?,`endOffset` = ?,`selectedText` = ?,`colorKey` = ?,`note` = ?,`createdAt` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: HighlightEntity) {
        statement.bindLong(1, entity.id)
        statement.bindLong(2, entity.bookId)
        statement.bindLong(3, entity.chapterOrPageIndex.toLong())
        statement.bindLong(4, entity.startOffset.toLong())
        statement.bindLong(5, entity.endOffset.toLong())
        statement.bindText(6, entity.selectedText)
        val _tmp: String = __bookConverters.fromHighlightColor(entity.colorKey)
        statement.bindText(7, _tmp)
        statement.bindText(8, entity.note)
        statement.bindLong(9, entity.createdAt)
        statement.bindLong(10, entity.id)
      }
    }
  }

  public override suspend fun insert(highlight: HighlightEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfHighlightEntity.insertAndReturnId(_connection, highlight)
    _result
  }

  public override suspend fun update(highlight: HighlightEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfHighlightEntity.handle(_connection, highlight)
  }

  public override fun observeAllHighlights(): Flow<List<HighlightEntity>> {
    val _sql: String = "SELECT * FROM highlights ORDER BY createdAt DESC"
    return createFlow(__db, false, arrayOf("highlights")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookId: Int = getColumnIndexOrThrow(_stmt, "bookId")
        val _columnIndexOfChapterOrPageIndex: Int = getColumnIndexOrThrow(_stmt, "chapterOrPageIndex")
        val _columnIndexOfStartOffset: Int = getColumnIndexOrThrow(_stmt, "startOffset")
        val _columnIndexOfEndOffset: Int = getColumnIndexOrThrow(_stmt, "endOffset")
        val _columnIndexOfSelectedText: Int = getColumnIndexOrThrow(_stmt, "selectedText")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<HighlightEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: HighlightEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookId: Long
          _tmpBookId = _stmt.getLong(_columnIndexOfBookId)
          val _tmpChapterOrPageIndex: Int
          _tmpChapterOrPageIndex = _stmt.getLong(_columnIndexOfChapterOrPageIndex).toInt()
          val _tmpStartOffset: Int
          _tmpStartOffset = _stmt.getLong(_columnIndexOfStartOffset).toInt()
          val _tmpEndOffset: Int
          _tmpEndOffset = _stmt.getLong(_columnIndexOfEndOffset).toInt()
          val _tmpSelectedText: String
          _tmpSelectedText = _stmt.getText(_columnIndexOfSelectedText)
          val _tmpColorKey: HighlightColor
          val _tmp: String
          _tmp = _stmt.getText(_columnIndexOfColorKey)
          _tmpColorKey = __bookConverters.toHighlightColor(_tmp)
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item = HighlightEntity(_tmpId,_tmpBookId,_tmpChapterOrPageIndex,_tmpStartOffset,_tmpEndOffset,_tmpSelectedText,_tmpColorKey,_tmpNote,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeHighlightsForBook(bookId: Long): Flow<List<HighlightEntity>> {
    val _sql: String = "SELECT * FROM highlights WHERE bookId = ? ORDER BY chapterOrPageIndex ASC, startOffset ASC"
    return createFlow(__db, false, arrayOf("highlights")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, bookId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookId: Int = getColumnIndexOrThrow(_stmt, "bookId")
        val _columnIndexOfChapterOrPageIndex: Int = getColumnIndexOrThrow(_stmt, "chapterOrPageIndex")
        val _columnIndexOfStartOffset: Int = getColumnIndexOrThrow(_stmt, "startOffset")
        val _columnIndexOfEndOffset: Int = getColumnIndexOrThrow(_stmt, "endOffset")
        val _columnIndexOfSelectedText: Int = getColumnIndexOrThrow(_stmt, "selectedText")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<HighlightEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: HighlightEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookId: Long
          _tmpBookId = _stmt.getLong(_columnIndexOfBookId)
          val _tmpChapterOrPageIndex: Int
          _tmpChapterOrPageIndex = _stmt.getLong(_columnIndexOfChapterOrPageIndex).toInt()
          val _tmpStartOffset: Int
          _tmpStartOffset = _stmt.getLong(_columnIndexOfStartOffset).toInt()
          val _tmpEndOffset: Int
          _tmpEndOffset = _stmt.getLong(_columnIndexOfEndOffset).toInt()
          val _tmpSelectedText: String
          _tmpSelectedText = _stmt.getText(_columnIndexOfSelectedText)
          val _tmpColorKey: HighlightColor
          val _tmp: String
          _tmp = _stmt.getText(_columnIndexOfColorKey)
          _tmpColorKey = __bookConverters.toHighlightColor(_tmp)
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item = HighlightEntity(_tmpId,_tmpBookId,_tmpChapterOrPageIndex,_tmpStartOffset,_tmpEndOffset,_tmpSelectedText,_tmpColorKey,_tmpNote,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeHighlightsForChapter(bookId: Long, chapterOrPageIndex: Int): Flow<List<HighlightEntity>> {
    val _sql: String = "SELECT * FROM highlights WHERE bookId = ? AND chapterOrPageIndex = ? ORDER BY startOffset ASC"
    return createFlow(__db, false, arrayOf("highlights")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, bookId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, chapterOrPageIndex.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookId: Int = getColumnIndexOrThrow(_stmt, "bookId")
        val _columnIndexOfChapterOrPageIndex: Int = getColumnIndexOrThrow(_stmt, "chapterOrPageIndex")
        val _columnIndexOfStartOffset: Int = getColumnIndexOrThrow(_stmt, "startOffset")
        val _columnIndexOfEndOffset: Int = getColumnIndexOrThrow(_stmt, "endOffset")
        val _columnIndexOfSelectedText: Int = getColumnIndexOrThrow(_stmt, "selectedText")
        val _columnIndexOfColorKey: Int = getColumnIndexOrThrow(_stmt, "colorKey")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<HighlightEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: HighlightEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookId: Long
          _tmpBookId = _stmt.getLong(_columnIndexOfBookId)
          val _tmpChapterOrPageIndex: Int
          _tmpChapterOrPageIndex = _stmt.getLong(_columnIndexOfChapterOrPageIndex).toInt()
          val _tmpStartOffset: Int
          _tmpStartOffset = _stmt.getLong(_columnIndexOfStartOffset).toInt()
          val _tmpEndOffset: Int
          _tmpEndOffset = _stmt.getLong(_columnIndexOfEndOffset).toInt()
          val _tmpSelectedText: String
          _tmpSelectedText = _stmt.getText(_columnIndexOfSelectedText)
          val _tmpColorKey: HighlightColor
          val _tmp: String
          _tmp = _stmt.getText(_columnIndexOfColorKey)
          _tmpColorKey = __bookConverters.toHighlightColor(_tmp)
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item = HighlightEntity(_tmpId,_tmpBookId,_tmpChapterOrPageIndex,_tmpStartOffset,_tmpEndOffset,_tmpSelectedText,_tmpColorKey,_tmpNote,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateHighlightDetails(
    id: Long,
    colorKey: HighlightColor,
    note: String,
  ) {
    val _sql: String = "UPDATE highlights SET colorKey = ?, note = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        val _tmp: String = __bookConverters.fromHighlightColor(colorKey)
        _stmt.bindText(_argIndex, _tmp)
        _argIndex = 2
        _stmt.bindText(_argIndex, note)
        _argIndex = 3
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateNote(id: Long, note: String) {
    val _sql: String = "UPDATE highlights SET note = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, note)
        _argIndex = 2
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: Long) {
    val _sql: String = "DELETE FROM highlights WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
