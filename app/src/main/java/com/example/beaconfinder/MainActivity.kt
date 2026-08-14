package com.example.beaconfinder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.beaconfinder.repository.ThemeMode
import com.example.beaconfinder.ui.navigation.BeaconFinderNavHost
import com.example.beaconfinder.ui.theme.BeaconFinderTheme

class MainActivity : ComponentActivity() {

    private val app by lazy { application as BeaconFinderApp }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by app.settingsRepository.settings.collectAsState(initial = null)
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (settings?.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                else -> systemDark
            }

            BeaconFinderTheme(darkTheme = darkTheme) {
                BeaconFinderNavHost(
                    repository = app.beaconRepository,
                    settingsRepository = app.settingsRepository
                )
            }
        }
    }
}
