package com.epf.poc.bindid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.epf.poc.bindid.qr.QRScannerScreen
import com.epf.poc.bindid.ui.CustomTabsScreen
import com.epf.poc.bindid.ui.HomeScreen
import com.epf.poc.bindid.ui.Presentation
import com.epf.poc.bindid.ui.RedirectAuthSessionScreen
import com.epf.poc.bindid.ui.WebViewScreen

/**
 * Single-activity Compose app. Owns simple state-based navigation across:
 *   Home -> QRScanner -> (WebView | CustomTabs | RedirectAuthSession)
 *
 * This mirrors ContentView.swift's `Route`/`isScanningQRCode` sheet-driven
 * flow on iOS, just expressed with a `when`-based screen switch instead of
 * SwiftUI's `.sheet`/`.fullScreenCover` modifiers — there's no Jetpack
 * Navigation dependency here since the flow is intentionally linear and small.
 */
private sealed interface Screen {
    data object Home : Screen
    data class Scanning(val presentation: Presentation) : Screen
    data class Result(val presentation: Presentation, val url: String) : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    App()
                }
            }
        }
    }
}

@Composable
private fun App() {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }

    when (val current = screen) {
        is Screen.Home -> HomeScreen(
            onLaunch = { presentation -> screen = Screen.Scanning(presentation) }
        )

        is Screen.Scanning -> QRScannerScreen(
            onScan = { scannedUrl ->
                screen = Screen.Result(current.presentation, scannedUrl)
            }
        )

        is Screen.Result -> when (current.presentation) {
            Presentation.WEB_VIEW -> WebViewScreen(url = current.url)
            Presentation.CUSTOM_TABS -> CustomTabsScreen(url = current.url)
            Presentation.REDIRECT_AUTH_SESSION -> RedirectAuthSessionScreen(url = current.url)
        }
    }
}
