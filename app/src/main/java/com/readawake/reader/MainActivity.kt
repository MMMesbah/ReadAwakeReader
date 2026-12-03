package com.readawake.reader

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.readawake.reader.data.preferences.AppThemeMode
import com.readawake.reader.data.preferences.ReaderSettings
import com.readawake.reader.ui.lock.AppLockScreen
import com.readawake.reader.ui.navigation.AppNavGraph
import com.readawake.reader.ui.theme.ReadAwakeReaderTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private var pendingOpenBookId by mutableStateOf<Long?>(null)
    private var volumeKeyHandler: ((KeyEvent) -> Boolean)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIncomingIntent(intent)

        val app = application as ReadAwakeApp
        val container = app.container

        setContent {
            val loadedSettings by container.preferencesRepository.settingsFlow
                .collectAsStateWithLifecycle(initialValue = null)

            val settings = loadedSettings ?: ReaderSettings()
            val isDark = when (settings.appThemeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LaunchedEffect(isDark) {
                WindowCompat.getInsetsController(window, window.decorView)
                    .isAppearanceLightStatusBars = !isDark
            }

            var hasUnlockedThisLaunch by rememberSaveable { mutableStateOf(false) }

            ReadAwakeReaderTheme(appThemeMode = settings.appThemeMode) {
                val current = loadedSettings
                if (current == null) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                } else {
                    val mustShowLock = current.appLockEnabled &&
                        current.pinHash.isNotEmpty() &&
                        current.pinSalt.isNotEmpty() &&
                        !hasUnlockedThisLaunch

                    if (mustShowLock) {
                        AppLockScreen(
                            pinHash = current.pinHash,
                            pinSalt = current.pinSalt,
                            biometricEnabled = current.biometricUnlockEnabled,
                            onUnlocked = { hasUnlockedThisLaunch = true }
                        )
                    } else {
                        AppNavGraph(
                            application = app,
                            container = container,
                            pendingOpenBookId = pendingOpenBookId,
                            onPendingBookConsumed = { pendingOpenBookId = null },
                            onRegisterVolumeKeyHandler = { handler -> volumeKeyHandler = handler }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (event != null &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            val handler = volumeKeyHandler
            if (handler != null && handler(event)) {
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (event != null &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            val handler = volumeKeyHandler
            if (handler != null && handler(event)) {
                return true
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri: Uri = intent.data ?: return
        val mimeType = intent.type
        val app = application as ReadAwakeApp

        lifecycleScope.launch {
            app.container.bookRepository.importBook(uri, explicitMimeType = mimeType)
                .onSuccess { book ->
                    pendingOpenBookId = book.id
                }
                .onFailure { err ->
                    Toast.makeText(
                        this@MainActivity,
                        err.message ?: "Unable to open file",
                        Toast.LENGTH_LONG
                    ).show()
                }
        }
    }
}
