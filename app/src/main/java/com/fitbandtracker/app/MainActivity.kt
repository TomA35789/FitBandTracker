package com.fitbandtracker.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitbandtracker.app.domain.model.UserSettings
import com.fitbandtracker.app.domain.repository.SettingsRepository
import com.fitbandtracker.app.ui.navigation.FitBandNavHost
import com.fitbandtracker.app.ui.theme.FitBandTrackerTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_SCANNER = "extra_open_scanner"
    }

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private var openScannerRequested by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openScannerRequested = intent?.getBooleanExtra(EXTRA_OPEN_SCANNER, false) == true

        setContent {
            val settings by settingsRepository.observeSettings()
                .collectAsStateWithLifecycle(initialValue = UserSettings())

            FitBandTrackerTheme(themeMode = settings.darkThemeMode) {
                FitBandNavHost(
                    openScannerOnStart = openScannerRequested,
                    onScannerIntentConsumed = { openScannerRequested = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_SCANNER, false)) {
            openScannerRequested = true
        }
    }
}
