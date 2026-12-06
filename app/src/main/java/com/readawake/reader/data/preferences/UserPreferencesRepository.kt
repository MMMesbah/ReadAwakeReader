package com.readawake.reader.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.readawake.reader.domain.CoverPageCodec
import com.readawake.reader.domain.PdfFitMode
import com.readawake.reader.domain.PdfScrollMode
import com.readawake.reader.domain.StudentProfile
import com.readawake.reader.domain.UniversityProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.readerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "readawake_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val DEFAULT_READING_THEME = stringPreferencesKey("default_reading_theme")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val VOLUME_KEY_PAGING = booleanPreferencesKey("volume_key_paging")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_SPACING = floatPreferencesKey("line_spacing_multiplier")
        val JUSTIFIED_ALIGNMENT = booleanPreferencesKey("justified_alignment")
        val PARAGRAPH_INDENT_DP = floatPreferencesKey("paragraph_indent_dp")
        val HORIZONTAL_MARGIN_DP = floatPreferencesKey("horizontal_margin_dp")
        val AUTO_SCROLL_SPEED = floatPreferencesKey("auto_scroll_speed")
        val IS_GRID_LAYOUT = booleanPreferencesKey("is_grid_layout")

        // Phase 2 keys
        val TTS_SPEED = floatPreferencesKey("tts_speed")
        val SHAKE_TO_SPEAK = booleanPreferencesKey("shake_to_speak_enabled")
        val RULER_ENABLED = booleanPreferencesKey("reading_ruler_enabled")
        val RULER_STYLE = stringPreferencesKey("reading_ruler_style")
        val RULER_POSITION = floatPreferencesKey("reading_ruler_position_fraction")
        val RULER_HEIGHT_DP = floatPreferencesKey("reading_ruler_band_height_dp")
        val RULER_OPACITY = floatPreferencesKey("reading_ruler_opacity")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_UNLOCK = booleanPreferencesKey("biometric_unlock_enabled")

        // Phase 3.1 keys
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val WEEKLY_GOAL_DAYS = intPreferencesKey("weekly_goal_days")

        // Phase 3.3 PDF keys
        val PDF_FIT_MODE = stringPreferencesKey("pdf_fit_mode")
        val PDF_SCROLL_MODE = stringPreferencesKey("pdf_scroll_mode")
        val REMEMBER_PDF_ZOOM = booleanPreferencesKey("remember_pdf_zoom")

        // SU Cover Page Studio student profile
        val SU_STUDENT_PROFILE_JSON = stringPreferencesKey("su_student_profile_json")

        // Multi-University Cover Studio active university profile
        val ACTIVE_UNIVERSITY_PROFILE_ID = stringPreferencesKey("active_university_profile_id")
    }

    val settingsFlow: Flow<ReaderSettings> = context.readerDataStore.data.map { prefs ->
        ReaderSettings(
            appThemeMode = prefs[Keys.APP_THEME_MODE]?.let { name ->
                AppThemeMode.entries.firstOrNull { it.name == name }
            } ?: AppThemeMode.SYSTEM,
            defaultReadingTheme = prefs[Keys.DEFAULT_READING_THEME]?.let { name ->
                ReadingTheme.entries.firstOrNull { it.name == name }
            } ?: ReadingTheme.DAY,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            volumeKeyPaging = prefs[Keys.VOLUME_KEY_PAGING] ?: true,
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 18f).coerceIn(12f, 32f),
            lineSpacingMultiplier = (prefs[Keys.LINE_SPACING] ?: 1.5f).coerceIn(1.1f, 2.2f),
            justifiedAlignment = prefs[Keys.JUSTIFIED_ALIGNMENT] ?: true,
            paragraphIndentDp = (prefs[Keys.PARAGRAPH_INDENT_DP] ?: 16f).coerceIn(0f, 36f),
            horizontalMarginDp = (prefs[Keys.HORIZONTAL_MARGIN_DP] ?: 20f).coerceIn(8f, 40f),
            autoScrollSpeed = (prefs[Keys.AUTO_SCROLL_SPEED] ?: 0.35f).coerceIn(0.05f, 1.0f),
            isGridLayout = prefs[Keys.IS_GRID_LAYOUT] ?: false,
            ttsSpeed = (prefs[Keys.TTS_SPEED] ?: 1.0f).coerceIn(0.75f, 2.0f),
            shakeToSpeakEnabled = prefs[Keys.SHAKE_TO_SPEAK] ?: false,
            readingRulerEnabled = prefs[Keys.RULER_ENABLED] ?: false,
            readingRulerStyle = prefs[Keys.RULER_STYLE]?.let { name ->
                ReadingRulerStyle.entries.firstOrNull { it.name == name }
            } ?: ReadingRulerStyle.FOCUS_STRIP,
            readingRulerPositionFraction = (prefs[Keys.RULER_POSITION] ?: 0.42f).coerceIn(0.10f, 0.90f),
            readingRulerBandHeightDp = (prefs[Keys.RULER_HEIGHT_DP] ?: 68f).coerceIn(32f, 180f),
            readingRulerOpacity = (prefs[Keys.RULER_OPACITY] ?: 0.45f).coerceIn(0.15f, 0.80f),
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH].orEmpty(),
            pinSalt = prefs[Keys.PIN_SALT].orEmpty(),
            biometricUnlockEnabled = prefs[Keys.BIOMETRIC_UNLOCK] ?: false,
            dailyGoalMinutes = (prefs[Keys.DAILY_GOAL_MINUTES] ?: 30).coerceIn(5, 600),
            weeklyGoalDays = (prefs[Keys.WEEKLY_GOAL_DAYS] ?: 5).coerceIn(1, 7),
            pdfFitMode = prefs[Keys.PDF_FIT_MODE]?.let { name ->
                PdfFitMode.entries.firstOrNull { it.name == name }
            } ?: PdfFitMode.FIT_WIDTH,
            pdfScrollMode = prefs[Keys.PDF_SCROLL_MODE]?.let { name ->
                PdfScrollMode.entries.firstOrNull { it.name == name }
            } ?: PdfScrollMode.CONTINUOUS,
            rememberPdfZoom = prefs[Keys.REMEMBER_PDF_ZOOM] ?: true
        )
    }

    suspend fun setAppThemeMode(mode: AppThemeMode) {
        context.readerDataStore.edit { it[Keys.APP_THEME_MODE] = mode.name }
    }

    suspend fun setDefaultReadingTheme(theme: ReadingTheme) {
        context.readerDataStore.edit { it[Keys.DEFAULT_READING_THEME] = theme.name }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.readerDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setVolumeKeyPaging(enabled: Boolean) {
        context.readerDataStore.edit { it[Keys.VOLUME_KEY_PAGING] = enabled }
    }

    suspend fun setFontSizeSp(sizeSp: Float) {
        context.readerDataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(12f, 32f) }
    }

    suspend fun setLineSpacingMultiplier(multiplier: Float) {
        context.readerDataStore.edit { it[Keys.LINE_SPACING] = multiplier.coerceIn(1.1f, 2.2f) }
    }

    suspend fun setJustifiedAlignment(justified: Boolean) {
        context.readerDataStore.edit { it[Keys.JUSTIFIED_ALIGNMENT] = justified }
    }

    suspend fun setParagraphIndentDp(indentDp: Float) {
        context.readerDataStore.edit { it[Keys.PARAGRAPH_INDENT_DP] = indentDp.coerceIn(0f, 36f) }
    }

    suspend fun setHorizontalMarginDp(marginDp: Float) {
        context.readerDataStore.edit { it[Keys.HORIZONTAL_MARGIN_DP] = marginDp.coerceIn(8f, 40f) }
    }

    suspend fun setAutoScrollSpeed(speed: Float) {
        context.readerDataStore.edit { it[Keys.AUTO_SCROLL_SPEED] = speed.coerceIn(0.05f, 1.0f) }
    }

    suspend fun setGridLayout(isGrid: Boolean) {
        context.readerDataStore.edit { it[Keys.IS_GRID_LAYOUT] = isGrid }
    }

    suspend fun setTtsSpeed(speed: Float) {
        context.readerDataStore.edit { it[Keys.TTS_SPEED] = speed.coerceIn(0.75f, 2.0f) }
    }

    suspend fun setShakeToSpeakEnabled(enabled: Boolean) {
        context.readerDataStore.edit { it[Keys.SHAKE_TO_SPEAK] = enabled }
    }

    suspend fun setReadingRulerEnabled(enabled: Boolean) {
        context.readerDataStore.edit { it[Keys.RULER_ENABLED] = enabled }
    }

    suspend fun setReadingRulerStyle(style: ReadingRulerStyle) {
        context.readerDataStore.edit { it[Keys.RULER_STYLE] = style.name }
    }

    suspend fun setReadingRulerPositionFraction(fraction: Float) {
        context.readerDataStore.edit { it[Keys.RULER_POSITION] = fraction.coerceIn(0.10f, 0.90f) }
    }

    suspend fun setReadingRulerBandHeightDp(heightDp: Float) {
        context.readerDataStore.edit { it[Keys.RULER_HEIGHT_DP] = heightDp.coerceIn(32f, 180f) }
    }

    suspend fun setReadingRulerOpacity(opacity: Float) {
        context.readerDataStore.edit { it[Keys.RULER_OPACITY] = opacity.coerceIn(0.15f, 0.80f) }
    }

    suspend fun enableAppLockWithPin(pinHash: String, pinSalt: String) {
        context.readerDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = true
            it[Keys.PIN_HASH] = pinHash
            it[Keys.PIN_SALT] = pinSalt
        }
    }

    suspend fun disableAppLock() {
        context.readerDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = false
            it[Keys.PIN_HASH] = ""
            it[Keys.PIN_SALT] = ""
            it[Keys.BIOMETRIC_UNLOCK] = false
        }
    }

    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        context.readerDataStore.edit { it[Keys.BIOMETRIC_UNLOCK] = enabled }
    }

    suspend fun setDailyGoalMinutes(minutes: Int) {
        context.readerDataStore.edit { it[Keys.DAILY_GOAL_MINUTES] = minutes.coerceIn(5, 600) }
    }

    suspend fun setWeeklyGoalDays(days: Int) {
        context.readerDataStore.edit { it[Keys.WEEKLY_GOAL_DAYS] = days.coerceIn(1, 7) }
    }

    suspend fun setPdfFitMode(mode: PdfFitMode) {
        context.readerDataStore.edit { it[Keys.PDF_FIT_MODE] = mode.name }
    }

    suspend fun setPdfScrollMode(mode: PdfScrollMode) {
        context.readerDataStore.edit { it[Keys.PDF_SCROLL_MODE] = mode.name }
    }

    suspend fun setRememberPdfZoom(enabled: Boolean) {
        context.readerDataStore.edit { it[Keys.REMEMBER_PDF_ZOOM] = enabled }
    }

    val studentProfileFlow: Flow<StudentProfile> = context.readerDataStore.data.map { prefs ->
        CoverPageCodec.decodeStudentProfileJson(prefs[Keys.SU_STUDENT_PROFILE_JSON])
    }

    suspend fun saveStudentProfile(profile: StudentProfile) {
        context.readerDataStore.edit { prefs ->
            prefs[Keys.SU_STUDENT_PROFILE_JSON] = CoverPageCodec.encodeStudentProfileJson(profile)
        }
    }

    val activeUniversityProfileIdFlow: Flow<String> = context.readerDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_UNIVERSITY_PROFILE_ID]
            ?.takeIf { it.isNotBlank() }
            ?: UniversityProfile.OFFICIAL_SU_ID
    }

    suspend fun setActiveUniversityProfileId(profileId: String) {
        context.readerDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_UNIVERSITY_PROFILE_ID] =
                profileId.trim().ifBlank { UniversityProfile.OFFICIAL_SU_ID }
        }
    }
}
