package com.epf.poc.bindid.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private const val TAG = "WebView"

/**
 * Loads the Transmit page in an in-process android.webkit.WebView — the
 * Android analog to the iOS POC's WKWebView screen: an isolated cookie/
 * credential context, separate from Chrome's.
 *
 * WebAuthn/passkey support inside WebView requires API 34+ and the page
 * being served over a verified Digital Asset Links association
 * (similar in spirit to iOS's webcredentials associated domains); without
 * it, platform passkey creation will generally fail or fall back — exactly
 * the behavior this POC is probing.
 *
 * Mirrors WebViewScreen.swift's diagnostics:
 *  - navigation lifecycle (onPageStarted/onPageFinished/onReceivedError) is
 *    logged and surfaced as a red banner instead of a silent blank page
 *  - the page's console.* output is relayed via WebChromeClient.onConsoleMessage
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewScreen(url: String) {
    var loadError by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                            Log.d(TAG, "onPageStarted: $url")
                            loadError = null
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            Log.d(TAG, "onPageFinished: $url")
                        }

                        override fun onReceivedError(
                            view: WebView,
                            errorCode: Int,
                            description: String?,
                            failingUrl: String?
                        ) {
                            Log.e(TAG, "onReceivedError [$errorCode] $description ($failingUrl)")
                            loadError = "Failed to load page ($errorCode):\n$description"
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                            Log.d(
                                TAG,
                                "console.${message.messageLevel().name.lowercase()} " +
                                    "${message.message()} " +
                                    "(${message.sourceId()}:${message.lineNumber()})"
                            )
                            return true
                        }
                    }

                    loadUrl(url)
                }
            }
        )

        loadError?.let { message ->
            Text(
                text = message,
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Red.copy(alpha = 0.85f))
                    .padding(12.dp)
            )
        }
    }
}
