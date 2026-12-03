package com.readawake.reader.`data`.local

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
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class ReadingSessionDao_Impl(
  __db: RoomDatabase,
) : ReadingSessionDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfReadingSessionEntity: EntityInsertAdapter<ReadingSessionEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfReadingSessionEntity = object : EntityInsertAdapter<ReadingSessionEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `reading_sessions` (`id`,`bookId`,`dateEpochDay`,`durationSeconds`,`pagesRead`,`timestamp`) VALUES (nullif(?, 0),?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ReadingSessionEntity) {
        statement.bindLong(1, entity.id)
        statement.bindLong(2, entity.bookId)
        statement.bindLong(3, entity.dateEpochDay)
        statement.bindLong(4, entity.durationSeconds)
        statement.bindLong(5, entity.pagesRead.toLong())
        statement.bindLong(6, entity.timestamp)
      }
    }
  }

  public override suspend fun insert(session: ReadingSessionEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfReadingSessionEntity.insertAndReturnId(_connection, session)
    _result
  }

  public override fun observeAllSessions(): Flow<List<ReadingSessionEntity>> {
    val _sql: String = "SELECT * FROM reading_sessions ORDER BY timestamp DESC"
    return createFlow(__db, false, arrayOf("reading_sessions")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookId: Int = getColumnIndexOrThrow(_stmt, "bookId")
        val _columnIndexOfDateEpochDay: Int = getColumnIndexOrThrow(_stmt, "dateEpochDay")
        val _columnIndexOfDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "durationSeconds")
        val _columnIndexOfPagesRead: Int = getColumnIndexOrThrow(_stmt, "pagesRead")
        val _columnIndexOfTimestamp: Int = getColumnIndexOrThrow(_stmt, "timestamp")
        val _result: MutableList<ReadingSessionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ReadingSessionEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookId: Long
          _tmpBookId = _stmt.getLong(_columnIndexOfBookId)
          val _tmpDateEpochDay: Long
          _tmpDateEpochDay = _stmt.getLong(_columnIndexOfDateEpochDay)
          val _tmpDurationSeconds: Long
          _tmpDurationSeconds = _stmt.getLong(_columnIndexOfDurationSeconds)
          val _tmpPagesRead: Int
          _tmpPagesRead = _stmt.getLong(_columnIndexOfPagesRead).toInt()
          val _tmpTimestamp: Long
          _tmpTimestamp = _stmt.getLong(_columnIndexOfTimestamp)
          _item = ReadingSessionEntity(_tmpId,_tmpBookId,_tmpDateEpochDay,_tmpDurationSeconds,_tmpPagesRead,_tmpTimestamp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeRecentSessions(limit: Int): Flow<List<ReadingSessionEntity>> {
    val _sql: String = "SELECT * FROM reading_sessions ORDER BY timestamp DESC LIMIT ?"
    return createFlow(__db, false, arrayOf("reading_sessions")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, limit.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookId: Int = getColumnIndexOrThrow(_stmt, "bookId")
        val _columnIndexOfDateEpochDay: Int = getColumnIndexOrThrow(_stmt, "dateEpochDay")
        val _columnIndexOfDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "durationSeconds")
        val _columnIndexOfPagesRead: Int = getColumnIndexOrThrow(_stmt, "pagesRead")
        val _columnIndexOfTimestamp: Int = getColumnIndexOrThrow(_stmt, "timestamp")
        val _result: MutableList<ReadingSessionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ReadingSessionEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookId: Long
          _tmpBookId = _stmt.getLong(_columnIndexOfBookId)
          val _tmpDateEpochDay: Long
          _tmpDateEpochDay = _stmt.getLong(_columnIndexOfDateEpochDay)
          val _tmpDurationSeconds: Long
          _tmpDurationSeconds = _stmt.getLong(_columnIndexOfDurationSeconds)
          val _tmpPagesRead: Int
          _tmpPagesRead = _stmt.getLong(_columnIndexOfPagesRead).toInt()
          val _tmpTimestamp: Long
          _tmpTimestamp = _stmt.getLong(_columnIndexOfTimestamp)
          _item = ReadingSessionEntity(_tmpId,_tmpBookId,_tmpDateEpochDay,_tmpDurationSeconds,_tmpPagesRead,_tmpTimestamp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
