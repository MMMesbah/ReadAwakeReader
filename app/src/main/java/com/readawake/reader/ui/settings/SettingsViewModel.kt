package com.readawake.reader.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.readawake.reader.BuildConfig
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
    private val preferencesRepository: UserPreferencesRepository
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

    class Factory(
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(preferencesRepository) as T
        }
    }
}
