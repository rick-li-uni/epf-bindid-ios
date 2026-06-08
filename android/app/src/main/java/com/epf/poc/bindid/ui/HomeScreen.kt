package com.epf.poc.bindid.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.epf.poc.bindid.qr.hasCameraPermission

/**
 * Presentation mechanism options — Android analogs to the iOS POC's
 * Presentation enum (WKWebView / SFSafariViewController / ASWebAuthenticationSession).
 */
enum class Presentation(val label: String) {
    WEB_VIEW("WebView"),
    CUSTOM_TABS("Chrome Custom Tabs"),
    REDIRECT_AUTH_SESSION("Redirect auth session (Custom Tabs + callback)")
}

/**
 * Landing screen: pick a presentation mechanism, then scan a QR code to load
 * a Transmit `/ciba` link with it. Mirrors ContentView.swift's flow — there's
 * deliberately no hardcoded test URL; everything comes from a scanned QR code,
 * since `fid`/`t` tokens are session-scoped and expire quickly.
 *
 * `onScanRequested` is provided by MainActivity, which owns navigation between
 * this screen, the scanner, and the result screens (WebView / Custom Tabs /
 * RedirectAuthSession) — keeping this composable focused on selection only.
 */
@Composable
fun HomeScreen(onLaunch: (Presentation) -> Unit) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(Presentation.WEB_VIEW) }
    var pendingLaunch by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onLaunch(selected)
        } else {
            Toast.makeText(context, "Camera permission is required to scan a QR code", Toast.LENGTH_SHORT).show()
        }
        pendingLaunch = false
    }

    fun requestScan() {
        if (hasCameraPermission(context)) {
            onLaunch(selected)
        } else {
            pendingLaunch = true
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Text("Presentation mechanism", modifier = Modifier.padding(bottom = 8.dp))

        Column(Modifier.selectableGroup()) {
            Presentation.entries.forEach { presentation ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = (presentation == selected),
                            onClick = { selected = presentation }
                        )
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = (presentation == selected), onClick = { selected = presentation })
                    Text(presentation.label, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }

        Button(
            onClick = { requestScan() },
            modifier = Modifier.padding(top = 24.dp)
        ) {
            Text("Scan QR and open with ${selected.label}")
        }
    }
}
