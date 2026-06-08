package com.epf.poc.bindid.webauthn

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-wide bridge between RedirectCallbackActivity (which receives the
 * `epfbindidpoc://callback/...` intent once Chrome redirects back) and
 * RedirectAuthSessionScreen (which is waiting on the result).
 *
 * This plumbing is the Android equivalent of what `ASWebAuthenticationSession`
 * does for you automatically on iOS: there, the OS owns the callback-URL
 * matching and hands the result straight to your completion handler. On
 * Android, Custom Tabs has no built-in "session with callback" API — you
 * must register your own redirect URI, receive it via an Activity intent
 * filter, and wire the result back to wherever the flow was started from.
 * That extra plumbing is itself a useful POC finding when comparing platforms.
 */
object RedirectAuthSessionBridge {
    private val _result = MutableStateFlow<Uri?>(null)
    val result: StateFlow<Uri?> = _result.asStateFlow()

    fun deliver(uri: Uri) {
        _result.value = uri
    }

    /** Call before starting a new session so a stale result isn't replayed. */
    fun reset() {
        _result.value = null
    }
}
