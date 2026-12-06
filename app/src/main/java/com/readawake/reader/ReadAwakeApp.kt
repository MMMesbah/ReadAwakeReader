package com.readawake.reader

import android.app.Application
import com.readawake.reader.data.backup.BackupManager
import com.readawake.reader.data.local.ReadAwakeDatabase
import com.readawake.reader.data.preferences.UserPreferencesRepository
import com.readawake.reader.data.repository.BookRepository
import com.readawake.reader.data.repository.CoverPageRepository
import com.readawake.reader.data.repository.StudyRepository
import com.readawake.reader.data.repository.UniversityProfileRepository
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class AppContainer(application: Application) {
    private val database: ReadAwakeDatabase = ReadAwakeDatabase.getInstance(application)
    val bookRepository: BookRepository = BookRepository(
        context = application,
        bookDao = database.bookDao()
    )
    val studyRepository: StudyRepository = StudyRepository(
        bookmarkDao = database.bookmarkDao(),
        readingSessionDao = database.readingSessionDao(),
        highlightDao = database.highlightDao(),
        pdfAnnotationDao = database.pdfAnnotationDao(),
        flashcardDao = database.flashcardDao()
    )
    val coverPageRepository: CoverPageRepository = CoverPageRepository(
        coverPageDao = database.coverPageDao()
    )
    val universityProfileRepository: UniversityProfileRepository = UniversityProfileRepository(
        context = application,
        dao = database.universityProfileDao()
    )
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(application)
    val backupManager: BackupManager = BackupManager(
        database = database,
        bookDao = database.bookDao(),
        bookmarkDao = database.bookmarkDao(),
        highlightDao = database.highlightDao(),
        pdfAnnotationDao = database.pdfAnnotationDao(),
        flashcardDao = database.flashcardDao(),
        readingSessionDao = database.readingSessionDao(),
        preferencesRepository = preferencesRepository
    )
}

class ReadAwakeApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        container = AppContainer(this)
    }
}
