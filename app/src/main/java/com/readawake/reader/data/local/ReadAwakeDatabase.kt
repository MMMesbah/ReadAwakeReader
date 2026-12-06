package com.readawake.reader.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BookEntity::class,
        ReadingSessionEntity::class,
        BookmarkEntity::class,
        HighlightEntity::class,
        PdfAnnotationEntity::class,
        FlashcardEntity::class,
        CoverPageEntity::class,
        UniversityProfileEntity::class
    ],
    version = 9,
    exportSchema = false
)
@TypeConverters(BookConverters::class)
abstract class ReadAwakeDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun readingSessionDao(): ReadingSessionDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun highlightDao(): HighlightDao
    abstract fun pdfAnnotationDao(): PdfAnnotationDao
    abstract fun flashcardDao(): FlashcardDao
    abstract fun coverPageDao(): CoverPageDao
    abstract fun universityProfileDao(): UniversityProfileDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reading_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookId` INTEGER NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `pagesRead` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_reading_sessions_bookId` ON `reading_sessions` (`bookId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_reading_sessions_dateEpochDay` ON `reading_sessions` (`dateEpochDay`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bookmarks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookId` INTEGER NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `chapterTitle` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_bookmarks_bookId` ON `bookmarks` (`bookId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_bookmarks_bookId_pageIndex` ON `bookmarks` (`bookId`, `pageIndex`)"
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `highlights` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookId` INTEGER NOT NULL,
                        `chapterOrPageIndex` INTEGER NOT NULL,
                        `startOffset` INTEGER NOT NULL,
                        `endOffset` INTEGER NOT NULL,
                        `selectedText` TEXT NOT NULL,
                        `colorKey` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_highlights_bookId` ON `highlights` (`bookId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_highlights_bookId_chapterOrPageIndex` ON `highlights` (`bookId`, `chapterOrPageIndex`)"
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pdf_annotations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookId` INTEGER NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `toolType` TEXT NOT NULL,
                        `colorArgb` INTEGER NOT NULL,
                        `strokeWidthNormalized` REAL NOT NULL,
                        `pointsJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_pdf_annotations_bookId` ON `pdf_annotations` (`bookId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_pdf_annotations_bookId_pageIndex` ON `pdf_annotations` (`bookId`, `pageIndex`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `flashcards` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bookId` INTEGER,
                        `deckName` TEXT NOT NULL,
                        `front` TEXT NOT NULL,
                        `back` TEXT NOT NULL,
                        `repetitions` INTEGER NOT NULL,
                        `intervalDays` INTEGER NOT NULL,
                        `easeFactor` REAL NOT NULL,
                        `nextReviewEpochDay` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_flashcards_bookId` ON `flashcards` (`bookId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_flashcards_deckName` ON `flashcards` (`deckName`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_flashcards_nextReviewEpochDay` ON `flashcards` (`nextReviewEpochDay`)"
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `books` ADD COLUMN `lastZoomScale` REAL NOT NULL DEFAULT 1.0"
                )
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cover_pages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `documentType` TEXT NOT NULL,
                        `customDocumentType` TEXT NOT NULL,
                        `assignmentNo` TEXT NOT NULL,
                        `courseCode` TEXT NOT NULL,
                        `courseTitle` TEXT NOT NULL,
                        `topicTitle` TEXT NOT NULL,
                        `departmentCode` TEXT NOT NULL,
                        `semester` TEXT NOT NULL,
                        `submissionDateEpochDay` INTEGER NOT NULL,
                        `teacherName` TEXT NOT NULL,
                        `teacherDesignation` TEXT NOT NULL,
                        `teacherDepartment` TEXT NOT NULL,
                        `isGroupAssignment` INTEGER NOT NULL,
                        `studentsJson` TEXT NOT NULL,
                        `campus` TEXT NOT NULL,
                        `templateId` TEXT NOT NULL,
                        `accentColorId` TEXT NOT NULL,
                        `useBannerHeader` INTEGER NOT NULL,
                        `showLogo` INTEGER NOT NULL,
                        `showCampusFooter` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cover_pages_updatedAt` ON `cover_pages` (`updatedAt`)"
                )
            }
        }

        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `cover_pages` ADD COLUMN `campusPhotoPath` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE `cover_pages` ADD COLUMN `showWatermark` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `cover_pages` ADD COLUMN `showSignatureBlock` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `cover_pages` ADD COLUMN `campusPhotoPreset` TEXT NOT NULL DEFAULT 'AUTO_BY_CAMPUS'"
                )
                db.execSQL(
                    "UPDATE `cover_pages` SET `campusPhotoPreset` = 'CUSTOM_GALLERY' WHERE `campusPhotoPath` != ''"
                )
            }
        }

        val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `university_profiles` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `shortCode` TEXT NOT NULL,
                        `tagline` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `semesterSystem` TEXT NOT NULL,
                        `primaryColorArgb` INTEGER NOT NULL,
                        `secondaryColorArgb` INTEGER NOT NULL,
                        `crestLogoPath` TEXT,
                        `bannerLogoPath` TEXT,
                        `campusPhotoPath` TEXT,
                        `customDepartmentsJson` TEXT NOT NULL,
                        `isOfficialPreset` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "ALTER TABLE `cover_pages` ADD COLUMN `universityProfileId` TEXT NOT NULL DEFAULT 'su_official'"
                )
            }
        }

        @Volatile
        private var instance: ReadAwakeDatabase? = null

        fun getInstance(context: Context): ReadAwakeDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReadAwakeDatabase::class.java,
                    "readawake_reader.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
