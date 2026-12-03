package com.readawake.reader

import android.app.Application
import com.readawake.reader.data.local.ReadAwakeDatabase
import com.readawake.reader.data.preferences.UserPreferencesRepository
import com.readawake.reader.data.repository.BookRepository
import com.readawake.reader.data.repository.StudyRepository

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
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(application)
}

class ReadAwakeApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
