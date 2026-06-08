package com.epf.poc.bindid.webauthn

import android.app.Activity
import android.os.Bundle
import android.util.Log

private const val TAG = "RedirectCallback"

/**
 * Registered in AndroidManifest.xml for `epfbindidpoc://callback/...`
 * (android:exported, android:launchMode="singleTask", BROWSABLE intent
 * filter). Chrome lands here once the Transmit/CIBA flow redirects back to
 * the app at the end of RedirectAuthSessionScreen's Custom Tab flow.
 *
 * It does nothing visible — just hands the resulting URI to
 * RedirectAuthSessionBridge and finishes immediately, returning focus to
 * whichever screen started the session. This split (separate Activity +
 * bridge) is the plumbing Android requires in place of the single
 * `ASWebAuthenticationSession(url:callbackURLScheme:completionHandler:)`
 * call iOS provides.
 */
class RedirectCallbackActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val uri = intent?.data
        Log.d(TAG, "Received redirect: $uri")
        if (uri != null) {
            RedirectAuthSessionBridge.deliver(uri)
        }
        finish()
    }
}
