package com.epf.poc.bindid.ui

import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epf.poc.bindid.Config
import com.epf.poc.bindid.webauthn.RedirectAuthSessionBridge

/**
 * Drives the Transmit page through a Custom-Tabs-plus-redirect flow — this
 * POC's analog to ASWebAuthenticationSession on iOS.
 *
 * Important differences from the iOS path, all worth recording as findings:
 *  - Android has no single API that opens a browser tab *and* hands you the
 *    callback URL; you must register your own redirect URI
 *    (`epfbindidpoc://callback`, see AndroidManifest + RedirectCallbackActivity)
 *    and wire the result back yourself (RedirectAuthSessionBridge).
 *  - Like ASWebAuthenticationSession, this only completes if the live
 *    Transmit `/ciba` session is configured server-side to redirect to the
 *    app's scheme. Otherwise the Custom Tab just sits there until dismissed
 *    — an expected POC finding, not a harness bug.
 *  - The "ephemeral" toggle requests Chrome's incognito-style Custom Tab mode
 *    (`EXTRA_ENABLE_EPHEMERAL_BROWSING`, Chrome 116+ / API 34+) — the closest
 *    analog to `prefersEphemeralWebBrowserSession`. Whether it actually
 *    isolates session/passkey state the way iOS's flag does is itself worth
 *    comparing.
 */
@Composable
fun RedirectAuthSessionScreen(url: String) {
    val context = LocalContext.current
    var ephemeral by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Idle") }

    val redirectResult by RedirectAuthSessionBridge.result.collectAsStateWithLifecycle()

    LaunchedEffect(redirectResult) {
        redirectResult?.let { uri ->
            status = "Completed.\nCallback: $uri"
        }
    }

    fun start() {
        RedirectAuthSessionBridge.reset()
        status = "Starting Custom Tab session…"

        val customTabsIntent = CustomTabsIntent.Builder().setShowTitle(true).build()
        if (ephemeral) {
            // EXTRA_ENABLE_EPHEMERAL_BROWSING — requires a recent enough Chrome;
            // silently ignored on browsers that don't support it.
            customTabsIntent.intent.putExtra("androidx.browser.customtabs.extra.ENABLE_EPHEMERAL_BROWSING", true)
        }
        customTabsIntent.launchUrl(context, Uri.parse(url))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row {
            Text("Ephemeral browsing (EXTRA_ENABLE_EPHEMERAL_BROWSING)")
            Switch(checked = ephemeral, onCheckedChange = { ephemeral = it })
        }

        Button(onClick = { start() }, modifier = Modifier.padding(top = 16.dp)) {
            Text("Start redirect auth session")
        }

        Text(
            text = status,
            modifier = Modifier.padding(top = 16.dp),
            textAlign = TextAlign.Center
        )

        Text(
            text = "Redirect URI: ${Config.REDIRECT_URI}",
            modifier = Modifier.padding(top = 24.dp)
        )
    }
}
