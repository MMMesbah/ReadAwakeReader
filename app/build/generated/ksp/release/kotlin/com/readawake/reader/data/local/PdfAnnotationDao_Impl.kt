package com.readawake.reader.`data`.local

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Float
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class PdfAnnotationDao_Impl(
  __db: RoomDatabase,
) : PdfAnnotationDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfPdfAnnotationEntity: EntityInsertAdapter<PdfAnnotationEntity>

  private val __bookConverters: BookConverters = BookConverters()
  init {
    this.__db = __db
    this.__insertAdapterOfPdfAnnotationEntity = object : EntityInsertAdapter<PdfAnnotationEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `pdf_annotations` (`id`,`bookId`,`pageIndex`,`toolType`,`colorArgb`,`strokeWidthNormalized`,`pointsJson`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: PdfAnnotationEntity) {
        statement.bindLong(1, entity.id)
        statement.bindLong(2, entity.bookId)
        statement.bindLong(3, entity.pageIndex.toLong())
        val _tmp: String = __bookConverters.fromPdfAnnotationTool(entity.toolType)
        statement.bindText(4, _tmp)
        statement.bindLong(5, entity.colorArgb)
        statement.bindDouble(6, entity.strokeWidthNormalized.toDouble())
        statement.bindText(7, entity.pointsJson)
        statement.bindLong(8, entity.createdAt)
      }
    }
  }

  public override suspend fun insert(`annotation`: PdfAnnotationEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfPdfAnnotationEntity.insertAndReturnId(_connection, annotation)
    _result
  }

  public override fun observeAnnotationsForBook(bookId: Long): Flow<List<PdfAnnotationEntity>> {
    val _sql: String = "SELECT * FROM pdf_annotations WHERE bookId = ? ORDER BY pageIndex ASC, createdAt ASC"
    return createFlow(__db, false, arrayOf("pdf_annotations")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, bookId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookId: Int = getColumnIndexOrThrow(_stmt, "bookId")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfToolType: Int = getColumnIndexOrThrow(_stmt, "toolType")
        val _columnIndexOfColorArgb: Int = getColumnIndexOrThrow(_stmt, "colorArgb")
        val _columnIndexOfStrokeWidthNormalized: Int = getColumnIndexOrThrow(_stmt, "strokeWidthNormalized")
        val _columnIndexOfPointsJson: Int = getColumnIndexOrThrow(_stmt, "pointsJson")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<PdfAnnotationEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: PdfAnnotationEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookId: Long
          _tmpBookId = _stmt.getLong(_columnIndexOfBookId)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpToolType: PdfAnnotationTool
          val _tmp: String
          _tmp = _stmt.getText(_columnIndexOfToolType)
          _tmpToolType = __bookConverters.toPdfAnnotationTool(_tmp)
          val _tmpColorArgb: Long
          _tmpColorArgb = _stmt.getLong(_columnIndexOfColorArgb)
          val _tmpStrokeWidthNormalized: Float
          _tmpStrokeWidthNormalized = _stmt.getDouble(_columnIndexOfStrokeWidthNormalized).toFloat()
          val _tmpPointsJson: String
          _tmpPointsJson = _stmt.getText(_columnIndexOfPointsJson)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item = PdfAnnotationEntity(_tmpId,_tmpBookId,_tmpPageIndex,_tmpToolType,_tmpColorArgb,_tmpStrokeWidthNormalized,_tmpPointsJson,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAnnotationsForPage(bookId: Long, pageIndex: Int): Flow<List<PdfAnnotationEntity>> {
    val _sql: String = "SELECT * FROM pdf_annotations WHERE bookId = ? AND pageIndex = ? ORDER BY createdAt ASC"
    return createFlow(__db, false, arrayOf("pdf_annotations")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, bookId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookId: Int = getColumnIndexOrThrow(_stmt, "bookId")
        val _columnIndexOfPageIndex: Int = getColumnIndexOrThrow(_stmt, "pageIndex")
        val _columnIndexOfToolType: Int = getColumnIndexOrThrow(_stmt, "toolType")
        val _columnIndexOfColorArgb: Int = getColumnIndexOrThrow(_stmt, "colorArgb")
        val _columnIndexOfStrokeWidthNormalized: Int = getColumnIndexOrThrow(_stmt, "strokeWidthNormalized")
        val _columnIndexOfPointsJson: Int = getColumnIndexOrThrow(_stmt, "pointsJson")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<PdfAnnotationEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: PdfAnnotationEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookId: Long
          _tmpBookId = _stmt.getLong(_columnIndexOfBookId)
          val _tmpPageIndex: Int
          _tmpPageIndex = _stmt.getLong(_columnIndexOfPageIndex).toInt()
          val _tmpToolType: PdfAnnotationTool
          val _tmp: String
          _tmp = _stmt.getText(_columnIndexOfToolType)
          _tmpToolType = __bookConverters.toPdfAnnotationTool(_tmp)
          val _tmpColorArgb: Long
          _tmpColorArgb = _stmt.getLong(_columnIndexOfColorArgb)
          val _tmpStrokeWidthNormalized: Float
          _tmpStrokeWidthNormalized = _stmt.getDouble(_columnIndexOfStrokeWidthNormalized).toFloat()
          val _tmpPointsJson: String
          _tmpPointsJson = _stmt.getText(_columnIndexOfPointsJson)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item = PdfAnnotationEntity(_tmpId,_tmpBookId,_tmpPageIndex,_tmpToolType,_tmpColorArgb,_tmpStrokeWidthNormalized,_tmpPointsJson,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: Long) {
    val _sql: String = "DELETE FROM pdf_annotations WHERE id = ?"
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

  public override suspend fun deleteAllForPage(bookId: Long, pageIndex: Int) {
    val _sql: String = "DELETE FROM pdf_annotations WHERE bookId = ? AND pageIndex = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, bookId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, pageIndex.toLong())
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
