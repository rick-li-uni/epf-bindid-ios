package com.epf.poc.bindid.ui

import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Opens the Transmit page in a Chrome Custom Tab — the Android analog to the
 * iOS POC's SFSafariViewController screen. Custom Tabs run inside Chrome's
 * process and share its session/cookie/passkey state, so platform passkeys
 * created via Chrome should be available here. That's the main reason to
 * compare this against the isolated WebView path.
 *
 * Launches automatically when the screen appears (mirrors the iOS screen
 * presenting SFSafariViewController immediately on sheet presentation), with
 * a manual "Reopen" button for re-running the comparison without navigating
 * back and forth.
 */
@Composable
fun CustomTabsScreen(url: String) {
    val context = LocalContext.current

    fun launch() {
        val intent = CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
        intent.launchUrl(context, Uri.parse(url))
    }

    LaunchedEffect(url) {
        launch()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Opened in a Chrome Custom Tab.")
        Text(url)
        Button(onClick = { launch() }, modifier = Modifier.padding(top = 16.dp)) {
            Text("Reopen Custom Tab")
        }
    }
}
