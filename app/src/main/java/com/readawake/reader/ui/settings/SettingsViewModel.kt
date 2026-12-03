package com.readawake.reader.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.readawake.reader.BuildConfig
import com.readawake.reader.data.backup.BackupManager
import com.readawake.reader.data.backup.BackupRestoreSummary
import com.readawake.reader.data.preferences.AppThemeMode
import com.readawake.reader.data.preferences.ReaderSettings
import com.readawake.reader.data.preferences.ReadingTheme
import com.readawake.reader.data.preferences.UserPreferencesRepository
import com.readawake.reader.data.update.ReleaseInfo
import com.readawake.reader.data.update.UpdateCheckResult
import com.readawake.reader.data.update.UpdateChecker
import com.readawake.reader.domain.PinSecurityManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    val settings: StateFlow<ReaderSettings> = preferencesRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ReaderSettings()
    )

    private val _isCheckingUpdates = MutableStateFlow(false)
    val isCheckingUpdates: StateFlow<Boolean> = _isCheckingUpdates.asStateFlow()

    private val _availableUpdate = MutableStateFlow<ReleaseInfo?>(null)
    val availableUpdate: StateFlow<ReleaseInfo?> = _availableUpdate.asStateFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    private val _restoreSummary = MutableStateFlow<BackupRestoreSummary?>(null)
    val restoreSummary: StateFlow<BackupRestoreSummary?> = _restoreSummary.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    fun setAppThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setAppThemeMode(mode)
        }
    }

    fun setDefaultReadingTheme(theme: ReadingTheme) {
        viewModelScope.launch {
            preferencesRepository.setDefaultReadingTheme(theme)
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setKeepScreenOn(enabled)
        }
    }

    fun setVolumeKeyPaging(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setVolumeKeyPaging(enabled)
        }
    }

    fun enableOrUpdatePin(pin: String) {
        if (!PinSecurityManager.isValidPin(pin)) return
        val salt = PinSecurityManager.generateSalt()
        val hash = PinSecurityManager.hashPin(pin, salt)
        viewModelScope.launch {
            preferencesRepository.enableAppLockWithPin(pinHash = hash, pinSalt = salt)
        }
    }

    fun verifyCurrentPin(pin: String): Boolean {
        val current = settings.value
        return PinSecurityManager.verifyPin(pin, current.pinSalt, current.pinHash)
    }

    fun disableAppLock() {
        viewModelScope.launch {
            preferencesRepository.disableAppLock()
        }
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricUnlockEnabled(enabled)
        }
    }

    fun checkForUpdates() {
        if (_isCheckingUpdates.value) return
        viewModelScope.launch {
            _isCheckingUpdates.value = true
            try {
                when (val result = UpdateChecker.checkForUpdates(BuildConfig.VERSION_NAME)) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        _availableUpdate.value = result.release
                    }
                    is UpdateCheckResult.UpToDate -> {
                        _snackbarMessages.emit("You're up to date!")
                    }
                    is UpdateCheckResult.Error -> {
                        _snackbarMessages.emit(result.message)
                    }
                }
            } finally {
                _isCheckingUpdates.value = false
            }
        }
    }

    fun dismissUpdateDialog() {
        _availableUpdate.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    fun exportBackup(context: Context, uri: Uri) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                backupManager.exportBackupToUri(
                    context = context,
                    uri = uri,
                    appVersionName = BuildConfig.VERSION_NAME
                ).fold(
                    onSuccess = { stats ->
                        _snackbarMessages.emit(
                            "Backup saved (${stats.bookCount} books, ${stats.highlightCount} highlights, ${stats.flashcardCount} cards)"
                        )
                    },
                    onFailure = { error ->
                        _snackbarMessages.emit(
                            error.message ?: "Failed to export backup."
                        )
                    }
                )
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun importBackup(context: Context, uri: Uri) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                backupManager.importBackupFromUri(context = context, uri = uri).fold(
                    onSuccess = { summary ->
                        _restoreSummary.value = summary
                    },
                    onFailure = { error ->
                        _snackbarMessages.emit(
                            error.message ?: "Unable to restore backup file."
                        )
                    }
                )
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun dismissRestoreSummary() {
        _restoreSummary.value = null
    }

    class Factory(
        private val preferencesRepository: UserPreferencesRepository,
        private val backupManager: BackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(preferencesRepository, backupManager) as T
        }
    }
}
