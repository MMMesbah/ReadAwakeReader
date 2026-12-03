package com.readawake.reader.`data`.local

import androidx.room.EntityDeleteOrUpdateAdapter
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
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class FlashcardDao_Impl(
  __db: RoomDatabase,
) : FlashcardDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfFlashcardEntity: EntityInsertAdapter<FlashcardEntity>

  private val __updateAdapterOfFlashcardEntity: EntityDeleteOrUpdateAdapter<FlashcardEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfFlashcardEntity = object : EntityInsertAdapter<FlashcardEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `flashcards` (`id`,`bookId`,`deckName`,`front`,`back`,`repetitions`,`intervalDays`,`easeFactor`,`nextReviewEpochDay`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: FlashcardEntity) {
        statement.bindLong(1, entity.id)
        val _tmpBookId: Long? = entity.bookId
        if (_tmpBookId == null) {
          statement.bindNull(2)
        } else {
          statement.bindLong(2, _tmpBookId)
        }
        statement.bindText(3, entity.deckName)
        statement.bindText(4, entity.front)
        statement.bindText(5, entity.back)
        statement.bindLong(6, entity.repetitions.toLong())
        statement.bindLong(7, entity.intervalDays.toLong())
        statement.bindDouble(8, entity.easeFactor.toDouble())
        statement.bindLong(9, entity.nextReviewEpochDay)
        statement.bindLong(10, entity.createdAt)
      }
    }
    this.__updateAdapterOfFlashcardEntity = object : EntityDeleteOrUpdateAdapter<FlashcardEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `flashcards` SET `id` = ?,`bookId` = ?,`deckName` = ?,`front` = ?,`back` = ?,`repetitions` = ?,`intervalDays` = ?,`easeFactor` = ?,`nextReviewEpochDay` = ?,`createdAt` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: FlashcardEntity) {
        statement.bindLong(1, entity.id)
        val _tmpBookId: Long? = entity.bookId
        if (_tmpBookId == null) {
          statement.bindNull(2)
        } else {
          statement.bindLong(2, _tmpBookId)
        }
        statement.bindText(3, entity.deckName)
        statement.bindText(4, entity.front)
        statement.bindText(5, entity.back)
        statement.bindLong(6, entity.repetitions.toLong())
        statement.bindLong(7, entity.intervalDays.toLong())
        statement.bindDouble(8, entity.easeFactor.toDouble())
        statement.bindLong(9, entity.nextReviewEpochDay)
        statement.bindLong(10, entity.createdAt)
        statement.bindLong(11, entity.id)
      }
    }
  }

  public override suspend fun insert(flashcard: FlashcardEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfFlashcardEntity.insertAndReturnId(_connection, flashcard)
    _result
  }

  public override suspend fun update(flashcard: FlashcardEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfFlashcardEntity.handle(_connection, flashcard)
  }

  public override fun observeAllFlashcards(): Flow<List<FlashcardEntity>> {
    val _sql: String = "SELECT * FROM flashcards ORDER BY nextReviewEpochDay ASC, createdAt DESC"
    return createFlow(__db, false, arrayOf("flashcards")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookId: Int = getColumnIndexOrThrow(_stmt, "bookId")
        val _columnIndexOfDeckName: Int = getColumnIndexOrThrow(_stmt, "deckName")
        val _columnIndexOfFront: Int = getColumnIndexOrThrow(_stmt, "front")
        val _columnIndexOfBack: Int = getColumnIndexOrThrow(_stmt, "back")
        val _columnIndexOfRepetitions: Int = getColumnIndexOrThrow(_stmt, "repetitions")
        val _columnIndexOfIntervalDays: Int = getColumnIndexOrThrow(_stmt, "intervalDays")
        val _columnIndexOfEaseFactor: Int = getColumnIndexOrThrow(_stmt, "easeFactor")
        val _columnIndexOfNextReviewEpochDay: Int = getColumnIndexOrThrow(_stmt, "nextReviewEpochDay")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<FlashcardEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: FlashcardEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookId: Long?
          if (_stmt.isNull(_columnIndexOfBookId)) {
            _tmpBookId = null
          } else {
            _tmpBookId = _stmt.getLong(_columnIndexOfBookId)
          }
          val _tmpDeckName: String
          _tmpDeckName = _stmt.getText(_columnIndexOfDeckName)
          val _tmpFront: String
          _tmpFront = _stmt.getText(_columnIndexOfFront)
          val _tmpBack: String
          _tmpBack = _stmt.getText(_columnIndexOfBack)
          val _tmpRepetitions: Int
          _tmpRepetitions = _stmt.getLong(_columnIndexOfRepetitions).toInt()
          val _tmpIntervalDays: Int
          _tmpIntervalDays = _stmt.getLong(_columnIndexOfIntervalDays).toInt()
          val _tmpEaseFactor: Float
          _tmpEaseFactor = _stmt.getDouble(_columnIndexOfEaseFactor).toFloat()
          val _tmpNextReviewEpochDay: Long
          _tmpNextReviewEpochDay = _stmt.getLong(_columnIndexOfNextReviewEpochDay)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item = FlashcardEntity(_tmpId,_tmpBookId,_tmpDeckName,_tmpFront,_tmpBack,_tmpRepetitions,_tmpIntervalDays,_tmpEaseFactor,_tmpNextReviewEpochDay,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeFlashcardsForDeck(deckName: String): Flow<List<FlashcardEntity>> {
    val _sql: String = "SELECT * FROM flashcards WHERE deckName = ? ORDER BY nextReviewEpochDay ASC, createdAt DESC"
    return createFlow(__db, false, arrayOf("flashcards")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, deckName)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookId: Int = getColumnIndexOrThrow(_stmt, "bookId")
        val _columnIndexOfDeckName: Int = getColumnIndexOrThrow(_stmt, "deckName")
        val _columnIndexOfFront: Int = getColumnIndexOrThrow(_stmt, "front")
        val _columnIndexOfBack: Int = getColumnIndexOrThrow(_stmt, "back")
        val _columnIndexOfRepetitions: Int = getColumnIndexOrThrow(_stmt, "repetitions")
        val _columnIndexOfIntervalDays: Int = getColumnIndexOrThrow(_stmt, "intervalDays")
        val _columnIndexOfEaseFactor: Int = getColumnIndexOrThrow(_stmt, "easeFactor")
        val _columnIndexOfNextReviewEpochDay: Int = getColumnIndexOrThrow(_stmt, "nextReviewEpochDay")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<FlashcardEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: FlashcardEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookId: Long?
          if (_stmt.isNull(_columnIndexOfBookId)) {
            _tmpBookId = null
          } else {
            _tmpBookId = _stmt.getLong(_columnIndexOfBookId)
          }
          val _tmpDeckName: String
          _tmpDeckName = _stmt.getText(_columnIndexOfDeckName)
          val _tmpFront: String
          _tmpFront = _stmt.getText(_columnIndexOfFront)
          val _tmpBack: String
          _tmpBack = _stmt.getText(_columnIndexOfBack)
          val _tmpRepetitions: Int
          _tmpRepetitions = _stmt.getLong(_columnIndexOfRepetitions).toInt()
          val _tmpIntervalDays: Int
          _tmpIntervalDays = _stmt.getLong(_columnIndexOfIntervalDays).toInt()
          val _tmpEaseFactor: Float
          _tmpEaseFactor = _stmt.getDouble(_columnIndexOfEaseFactor).toFloat()
          val _tmpNextReviewEpochDay: Long
          _tmpNextReviewEpochDay = _stmt.getLong(_columnIndexOfNextReviewEpochDay)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item = FlashcardEntity(_tmpId,_tmpBookId,_tmpDeckName,_tmpFront,_tmpBack,_tmpRepetitions,_tmpIntervalDays,_tmpEaseFactor,_tmpNextReviewEpochDay,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeDueFlashcards(todayEpochDay: Long): Flow<List<FlashcardEntity>> {
    val _sql: String = "SELECT * FROM flashcards WHERE nextReviewEpochDay <= ? ORDER BY nextReviewEpochDay ASC, createdAt ASC"
    return createFlow(__db, false, arrayOf("flashcards")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, todayEpochDay)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookId: Int = getColumnIndexOrThrow(_stmt, "bookId")
        val _columnIndexOfDeckName: Int = getColumnIndexOrThrow(_stmt, "deckName")
        val _columnIndexOfFront: Int = getColumnIndexOrThrow(_stmt, "front")
        val _columnIndexOfBack: Int = getColumnIndexOrThrow(_stmt, "back")
        val _columnIndexOfRepetitions: Int = getColumnIndexOrThrow(_stmt, "repetitions")
        val _columnIndexOfIntervalDays: Int = getColumnIndexOrThrow(_stmt, "intervalDays")
        val _columnIndexOfEaseFactor: Int = getColumnIndexOrThrow(_stmt, "easeFactor")
        val _columnIndexOfNextReviewEpochDay: Int = getColumnIndexOrThrow(_stmt, "nextReviewEpochDay")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<FlashcardEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: FlashcardEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookId: Long?
          if (_stmt.isNull(_columnIndexOfBookId)) {
            _tmpBookId = null
          } else {
            _tmpBookId = _stmt.getLong(_columnIndexOfBookId)
          }
          val _tmpDeckName: String
          _tmpDeckName = _stmt.getText(_columnIndexOfDeckName)
          val _tmpFront: String
          _tmpFront = _stmt.getText(_columnIndexOfFront)
          val _tmpBack: String
          _tmpBack = _stmt.getText(_columnIndexOfBack)
          val _tmpRepetitions: Int
          _tmpRepetitions = _stmt.getLong(_columnIndexOfRepetitions).toInt()
          val _tmpIntervalDays: Int
          _tmpIntervalDays = _stmt.getLong(_columnIndexOfIntervalDays).toInt()
          val _tmpEaseFactor: Float
          _tmpEaseFactor = _stmt.getDouble(_columnIndexOfEaseFactor).toFloat()
          val _tmpNextReviewEpochDay: Long
          _tmpNextReviewEpochDay = _stmt.getLong(_columnIndexOfNextReviewEpochDay)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item = FlashcardEntity(_tmpId,_tmpBookId,_tmpDeckName,_tmpFront,_tmpBack,_tmpRepetitions,_tmpIntervalDays,_tmpEaseFactor,_tmpNextReviewEpochDay,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getById(id: Long): FlashcardEntity? {
    val _sql: String = "SELECT * FROM flashcards WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfBookId: Int = getColumnIndexOrThrow(_stmt, "bookId")
        val _columnIndexOfDeckName: Int = getColumnIndexOrThrow(_stmt, "deckName")
        val _columnIndexOfFront: Int = getColumnIndexOrThrow(_stmt, "front")
        val _columnIndexOfBack: Int = getColumnIndexOrThrow(_stmt, "back")
        val _columnIndexOfRepetitions: Int = getColumnIndexOrThrow(_stmt, "repetitions")
        val _columnIndexOfIntervalDays: Int = getColumnIndexOrThrow(_stmt, "intervalDays")
        val _columnIndexOfEaseFactor: Int = getColumnIndexOrThrow(_stmt, "easeFactor")
        val _columnIndexOfNextReviewEpochDay: Int = getColumnIndexOrThrow(_stmt, "nextReviewEpochDay")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: FlashcardEntity?
        if (_stmt.step()) {
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpBookId: Long?
          if (_stmt.isNull(_columnIndexOfBookId)) {
            _tmpBookId = null
          } else {
            _tmpBookId = _stmt.getLong(_columnIndexOfBookId)
          }
          val _tmpDeckName: String
          _tmpDeckName = _stmt.getText(_columnIndexOfDeckName)
          val _tmpFront: String
          _tmpFront = _stmt.getText(_columnIndexOfFront)
          val _tmpBack: String
          _tmpBack = _stmt.getText(_columnIndexOfBack)
          val _tmpRepetitions: Int
          _tmpRepetitions = _stmt.getLong(_columnIndexOfRepetitions).toInt()
          val _tmpIntervalDays: Int
          _tmpIntervalDays = _stmt.getLong(_columnIndexOfIntervalDays).toInt()
          val _tmpEaseFactor: Float
          _tmpEaseFactor = _stmt.getDouble(_columnIndexOfEaseFactor).toFloat()
          val _tmpNextReviewEpochDay: Long
          _tmpNextReviewEpochDay = _stmt.getLong(_columnIndexOfNextReviewEpochDay)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _result = FlashcardEntity(_tmpId,_tmpBookId,_tmpDeckName,_tmpFront,_tmpBack,_tmpRepetitions,_tmpIntervalDays,_tmpEaseFactor,_tmpNextReviewEpochDay,_tmpCreatedAt)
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
    val _sql: String = "DELETE FROM flashcards WHERE id = ?"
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
