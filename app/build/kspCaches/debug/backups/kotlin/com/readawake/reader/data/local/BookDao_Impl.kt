package com.readawake.reader.`data`.local

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Float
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
public class BookDao_Impl(
  __db: RoomDatabase,
) : BookDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfBookEntity: EntityInsertAdapter<BookEntity>

  private val __bookConverters: BookConverters = BookConverters()

  private val __updateAdapterOfBookEntity: EntityDeleteOrUpdateAdapter<BookEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfBookEntity = object : EntityInsertAdapter<BookEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `books` (`id`,`title`,`author`,`uriString`,`format`,`totalPages`,`currentPage`,`progressPercent`,`isFavorite`,`lastOpenedAt`,`addedAt`,`scrollIndex`,`scrollOffset`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: BookEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.title)
        statement.bindText(3, entity.author)
        statement.bindText(4, entity.uriString)
        val _tmp: String = __bookConverters.fromBookFormat(entity.format)
        statement.bindText(5, _tmp)
        statement.bindLong(6, entity.totalPages.toLong())
        statement.bindLong(7, entity.currentPage.toLong())
        statement.bindDouble(8, entity.progressPercent.toDouble())
        val _tmp_1: Int = if (entity.isFavorite) 1 else 0
        statement.bindLong(9, _tmp_1.toLong())
        val _tmpLastOpenedAt: Long? = entity.lastOpenedAt
        if (_tmpLastOpenedAt == null) {
          statement.bindNull(10)
        } else {
          statement.bindLong(10, _tmpLastOpenedAt)
        }
        statement.bindLong(11, entity.addedAt)
        statement.bindLong(12, entity.scrollIndex.toLong())
        statement.bindLong(13, entity.scrollOffset.toLong())
      }
    }
    this.__updateAdapterOfBookEntity = object : EntityDeleteOrUpdateAdapter<BookEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `books` SET `id` = ?,`title` = ?,`author` = ?,`uriString` = ?,`format` = ?,`totalPages` = ?,`currentPage` = ?,`progressPercent` = ?,`isFavorite` = ?,`lastOpenedAt` = ?,`addedAt` = ?,`scrollIndex` = ?,`scrollOffset` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: BookEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.title)
        statement.bindText(3, entity.author)
        statement.bindText(4, entity.uriString)
        val _tmp: String = __bookConverters.fromBookFormat(entity.format)
        statement.bindText(5, _tmp)
        statement.bindLong(6, entity.totalPages.toLong())
        statement.bindLong(7, entity.currentPage.toLong())
        statement.bindDouble(8, entity.progressPercent.toDouble())
        val _tmp_1: Int = if (entity.isFavorite) 1 else 0
        statement.bindLong(9, _tmp_1.toLong())
        val _tmpLastOpenedAt: Long? = entity.lastOpenedAt
        if (_tmpLastOpenedAt == null) {
          statement.bindNull(10)
        } else {
          statement.bindLong(10, _tmpLastOpenedAt)
        }
        statement.bindLong(11, entity.addedAt)
        statement.bindLong(12, entity.scrollIndex.toLong())
        statement.bindLong(13, entity.scrollOffset.toLong())
        statement.bindLong(14, entity.id)
      }
    }
  }

  public override suspend fun insert(book: BookEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfBookEntity.insertAndReturnId(_connection, book)
    _result
  }

  public override suspend fun update(book: BookEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfBookEntity.handle(_connection, book)
  }

  public override fun observeAllBooks(): Flow<List<BookEntity>> {
    val _sql: String = "SELECT * FROM books ORDER BY COALESCE(lastOpenedAt, addedAt) DESC, id DESC"
    return createFlow(__db, false, arrayOf("books")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfAuthor: Int = getColumnIndexOrThrow(_stmt, "author")
        val _columnIndexOfUriString: Int = getColumnIndexOrThrow(_stmt, "uriString")
        val _columnIndexOfFormat: Int = getColumnIndexOrThrow(_stmt, "format")
        val _columnIndexOfTotalPages: Int = getColumnIndexOrThrow(_stmt, "totalPages")
        val _columnIndexOfCurrentPage: Int = getColumnIndexOrThrow(_stmt, "currentPage")
        val _columnIndexOfProgressPercent: Int = getColumnIndexOrThrow(_stmt, "progressPercent")
        val _columnIndexOfIsFavorite: Int = getColumnIndexOrThrow(_stmt, "isFavorite")
        val _columnIndexOfLastOpenedAt: Int = getColumnIndexOrThrow(_stmt, "lastOpenedAt")
        val _columnIndexOfAddedAt: Int = getColumnIndexOrThrow(_stmt, "addedAt")
        val _columnIndexOfScrollIndex: Int = getColumnIndexOrThrow(_stmt, "scrollIndex")
        val _columnIndexOfScrollOffset: Int = getColumnIndexOrThrow(_stmt, "scrollOffset")
        val _result: MutableList<BookEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: BookEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpAuthor: String
          _tmpAuthor = _stmt.getText(_columnIndexOfAuthor)
          val _tmpUriString: String
          _tmpUriString = _stmt.getText(_columnIndexOfUriString)
          val _tmpFormat: BookFormat
          val _tmp: String
          _tmp = _stmt.getText(_columnIndexOfFormat)
          _tmpFormat = __bookConverters.toBookFormat(_tmp)
          val _tmpTotalPages: Int
          _tmpTotalPages = _stmt.getLong(_columnIndexOfTotalPages).toInt()
          val _tmpCurrentPage: Int
          _tmpCurrentPage = _stmt.getLong(_columnIndexOfCurrentPage).toInt()
          val _tmpProgressPercent: Float
          _tmpProgressPercent = _stmt.getDouble(_columnIndexOfProgressPercent).toFloat()
          val _tmpIsFavorite: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfIsFavorite).toInt()
          _tmpIsFavorite = _tmp_1 != 0
          val _tmpLastOpenedAt: Long?
          if (_stmt.isNull(_columnIndexOfLastOpenedAt)) {
            _tmpLastOpenedAt = null
          } else {
            _tmpLastOpenedAt = _stmt.getLong(_columnIndexOfLastOpenedAt)
          }
          val _tmpAddedAt: Long
          _tmpAddedAt = _stmt.getLong(_columnIndexOfAddedAt)
          val _tmpScrollIndex: Int
          _tmpScrollIndex = _stmt.getLong(_columnIndexOfScrollIndex).toInt()
          val _tmpScrollOffset: Int
          _tmpScrollOffset = _stmt.getLong(_columnIndexOfScrollOffset).toInt()
          _item = BookEntity(_tmpId,_tmpTitle,_tmpAuthor,_tmpUriString,_tmpFormat,_tmpTotalPages,_tmpCurrentPage,_tmpProgressPercent,_tmpIsFavorite,_tmpLastOpenedAt,_tmpAddedAt,_tmpScrollIndex,_tmpScrollOffset)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeById(id: Long): Flow<BookEntity?> {
    val _sql: String = "SELECT * FROM books WHERE id = ?"
    return createFlow(__db, false, arrayOf("books")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfAuthor: Int = getColumnIndexOrThrow(_stmt, "author")
        val _columnIndexOfUriString: Int = getColumnIndexOrThrow(_stmt, "uriString")
        val _columnIndexOfFormat: Int = getColumnIndexOrThrow(_stmt, "format")
        val _columnIndexOfTotalPages: Int = getColumnIndexOrThrow(_stmt, "totalPages")
        val _columnIndexOfCurrentPage: Int = getColumnIndexOrThrow(_stmt, "currentPage")
        val _columnIndexOfProgressPercent: Int = getColumnIndexOrThrow(_stmt, "progressPercent")
        val _columnIndexOfIsFavorite: Int = getColumnIndexOrThrow(_stmt, "isFavorite")
        val _columnIndexOfLastOpenedAt: Int = getColumnIndexOrThrow(_stmt, "lastOpenedAt")
        val _columnIndexOfAddedAt: Int = getColumnIndexOrThrow(_stmt, "addedAt")
        val _columnIndexOfScrollIndex: Int = getColumnIndexOrThrow(_stmt, "scrollIndex")
        val _columnIndexOfScrollOffset: Int = getColumnIndexOrThrow(_stmt, "scrollOffset")
        val _result: BookEntity?
        if (_stmt.step()) {
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpAuthor: String
          _tmpAuthor = _stmt.getText(_columnIndexOfAuthor)
          val _tmpUriString: String
          _tmpUriString = _stmt.getText(_columnIndexOfUriString)
          val _tmpFormat: BookFormat
          val _tmp: String
          _tmp = _stmt.getText(_columnIndexOfFormat)
          _tmpFormat = __bookConverters.toBookFormat(_tmp)
          val _tmpTotalPages: Int
          _tmpTotalPages = _stmt.getLong(_columnIndexOfTotalPages).toInt()
          val _tmpCurrentPage: Int
          _tmpCurrentPage = _stmt.getLong(_columnIndexOfCurrentPage).toInt()
          val _tmpProgressPercent: Float
          _tmpProgressPercent = _stmt.getDouble(_columnIndexOfProgressPercent).toFloat()
          val _tmpIsFavorite: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfIsFavorite).toInt()
          _tmpIsFavorite = _tmp_1 != 0
          val _tmpLastOpenedAt: Long?
          if (_stmt.isNull(_columnIndexOfLastOpenedAt)) {
            _tmpLastOpenedAt = null
          } else {
            _tmpLastOpenedAt = _stmt.getLong(_columnIndexOfLastOpenedAt)
          }
          val _tmpAddedAt: Long
          _tmpAddedAt = _stmt.getLong(_columnIndexOfAddedAt)
          val _tmpScrollIndex: Int
          _tmpScrollIndex = _stmt.getLong(_columnIndexOfScrollIndex).toInt()
          val _tmpScrollOffset: Int
          _tmpScrollOffset = _stmt.getLong(_columnIndexOfScrollOffset).toInt()
          _result = BookEntity(_tmpId,_tmpTitle,_tmpAuthor,_tmpUriString,_tmpFormat,_tmpTotalPages,_tmpCurrentPage,_tmpProgressPercent,_tmpIsFavorite,_tmpLastOpenedAt,_tmpAddedAt,_tmpScrollIndex,_tmpScrollOffset)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getById(id: Long): BookEntity? {
    val _sql: String = "SELECT * FROM books WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfAuthor: Int = getColumnIndexOrThrow(_stmt, "author")
        val _columnIndexOfUriString: Int = getColumnIndexOrThrow(_stmt, "uriString")
        val _columnIndexOfFormat: Int = getColumnIndexOrThrow(_stmt, "format")
        val _columnIndexOfTotalPages: Int = getColumnIndexOrThrow(_stmt, "totalPages")
        val _columnIndexOfCurrentPage: Int = getColumnIndexOrThrow(_stmt, "currentPage")
        val _columnIndexOfProgressPercent: Int = getColumnIndexOrThrow(_stmt, "progressPercent")
        val _columnIndexOfIsFavorite: Int = getColumnIndexOrThrow(_stmt, "isFavorite")
        val _columnIndexOfLastOpenedAt: Int = getColumnIndexOrThrow(_stmt, "lastOpenedAt")
        val _columnIndexOfAddedAt: Int = getColumnIndexOrThrow(_stmt, "addedAt")
        val _columnIndexOfScrollIndex: Int = getColumnIndexOrThrow(_stmt, "scrollIndex")
        val _columnIndexOfScrollOffset: Int = getColumnIndexOrThrow(_stmt, "scrollOffset")
        val _result: BookEntity?
        if (_stmt.step()) {
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpAuthor: String
          _tmpAuthor = _stmt.getText(_columnIndexOfAuthor)
          val _tmpUriString: String
          _tmpUriString = _stmt.getText(_columnIndexOfUriString)
          val _tmpFormat: BookFormat
          val _tmp: String
          _tmp = _stmt.getText(_columnIndexOfFormat)
          _tmpFormat = __bookConverters.toBookFormat(_tmp)
          val _tmpTotalPages: Int
          _tmpTotalPages = _stmt.getLong(_columnIndexOfTotalPages).toInt()
          val _tmpCurrentPage: Int
          _tmpCurrentPage = _stmt.getLong(_columnIndexOfCurrentPage).toInt()
          val _tmpProgressPercent: Float
          _tmpProgressPercent = _stmt.getDouble(_columnIndexOfProgressPercent).toFloat()
          val _tmpIsFavorite: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfIsFavorite).toInt()
          _tmpIsFavorite = _tmp_1 != 0
          val _tmpLastOpenedAt: Long?
          if (_stmt.isNull(_columnIndexOfLastOpenedAt)) {
            _tmpLastOpenedAt = null
          } else {
            _tmpLastOpenedAt = _stmt.getLong(_columnIndexOfLastOpenedAt)
          }
          val _tmpAddedAt: Long
          _tmpAddedAt = _stmt.getLong(_columnIndexOfAddedAt)
          val _tmpScrollIndex: Int
          _tmpScrollIndex = _stmt.getLong(_columnIndexOfScrollIndex).toInt()
          val _tmpScrollOffset: Int
          _tmpScrollOffset = _stmt.getLong(_columnIndexOfScrollOffset).toInt()
          _result = BookEntity(_tmpId,_tmpTitle,_tmpAuthor,_tmpUriString,_tmpFormat,_tmpTotalPages,_tmpCurrentPage,_tmpProgressPercent,_tmpIsFavorite,_tmpLastOpenedAt,_tmpAddedAt,_tmpScrollIndex,_tmpScrollOffset)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getByUri(uriString: String): BookEntity? {
    val _sql: String = "SELECT * FROM books WHERE uriString = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, uriString)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfAuthor: Int = getColumnIndexOrThrow(_stmt, "author")
        val _columnIndexOfUriString: Int = getColumnIndexOrThrow(_stmt, "uriString")
        val _columnIndexOfFormat: Int = getColumnIndexOrThrow(_stmt, "format")
        val _columnIndexOfTotalPages: Int = getColumnIndexOrThrow(_stmt, "totalPages")
        val _columnIndexOfCurrentPage: Int = getColumnIndexOrThrow(_stmt, "currentPage")
        val _columnIndexOfProgressPercent: Int = getColumnIndexOrThrow(_stmt, "progressPercent")
        val _columnIndexOfIsFavorite: Int = getColumnIndexOrThrow(_stmt, "isFavorite")
        val _columnIndexOfLastOpenedAt: Int = getColumnIndexOrThrow(_stmt, "lastOpenedAt")
        val _columnIndexOfAddedAt: Int = getColumnIndexOrThrow(_stmt, "addedAt")
        val _columnIndexOfScrollIndex: Int = getColumnIndexOrThrow(_stmt, "scrollIndex")
        val _columnIndexOfScrollOffset: Int = getColumnIndexOrThrow(_stmt, "scrollOffset")
        val _result: BookEntity?
        if (_stmt.step()) {
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpAuthor: String
          _tmpAuthor = _stmt.getText(_columnIndexOfAuthor)
          val _tmpUriString: String
          _tmpUriString = _stmt.getText(_columnIndexOfUriString)
          val _tmpFormat: BookFormat
          val _tmp: String
          _tmp = _stmt.getText(_columnIndexOfFormat)
          _tmpFormat = __bookConverters.toBookFormat(_tmp)
          val _tmpTotalPages: Int
          _tmpTotalPages = _stmt.getLong(_columnIndexOfTotalPages).toInt()
          val _tmpCurrentPage: Int
          _tmpCurrentPage = _stmt.getLong(_columnIndexOfCurrentPage).toInt()
          val _tmpProgressPercent: Float
          _tmpProgressPercent = _stmt.getDouble(_columnIndexOfProgressPercent).toFloat()
          val _tmpIsFavorite: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfIsFavorite).toInt()
          _tmpIsFavorite = _tmp_1 != 0
          val _tmpLastOpenedAt: Long?
          if (_stmt.isNull(_columnIndexOfLastOpenedAt)) {
            _tmpLastOpenedAt = null
          } else {
            _tmpLastOpenedAt = _stmt.getLong(_columnIndexOfLastOpenedAt)
          }
          val _tmpAddedAt: Long
          _tmpAddedAt = _stmt.getLong(_columnIndexOfAddedAt)
          val _tmpScrollIndex: Int
          _tmpScrollIndex = _stmt.getLong(_columnIndexOfScrollIndex).toInt()
          val _tmpScrollOffset: Int
          _tmpScrollOffset = _stmt.getLong(_columnIndexOfScrollOffset).toInt()
          _result = BookEntity(_tmpId,_tmpTitle,_tmpAuthor,_tmpUriString,_tmpFormat,_tmpTotalPages,_tmpCurrentPage,_tmpProgressPercent,_tmpIsFavorite,_tmpLastOpenedAt,_tmpAddedAt,_tmpScrollIndex,_tmpScrollOffset)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: Long) {
    val _sql: String = "DELETE FROM books WHERE id = ?"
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

  public override suspend fun setFavorite(id: Long, isFavorite: Boolean) {
    val _sql: String = "UPDATE books SET isFavorite = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        val _tmp: Int = if (isFavorite) 1 else 0
        _stmt.bindLong(_argIndex, _tmp.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateProgress(
    id: Long,
    currentPage: Int,
    totalPages: Int,
    progressPercent: Float,
    lastOpenedAt: Long,
    scrollIndex: Int,
    scrollOffset: Int,
  ) {
    val _sql: String = """
        |
        |        UPDATE books
        |        SET currentPage = ?,
        |            totalPages = ?,
        |            progressPercent = ?,
        |            lastOpenedAt = ?,
        |            scrollIndex = ?,
        |            scrollOffset = ?
        |        WHERE id = ?
        |        
        """.trimMargin()
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, currentPage.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, totalPages.toLong())
        _argIndex = 3
        _stmt.bindDouble(_argIndex, progressPercent.toDouble())
        _argIndex = 4
        _stmt.bindLong(_argIndex, lastOpenedAt)
        _argIndex = 5
        _stmt.bindLong(_argIndex, scrollIndex.toLong())
        _argIndex = 6
        _stmt.bindLong(_argIndex, scrollOffset.toLong())
        _argIndex = 7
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
