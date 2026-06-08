package com.epf.poc.bindid

/**
 * Mirrors the iOS POC's Config.swift: the Transmit Security / BindID WebAuthn
 * (CIBA) test page and the redirect scheme used by the Custom-Tabs-based
 * "auth session" flow (this app's analog to ASWebAuthenticationSession).
 */
object Config {
    /**
     * Reference/fallback Transmit `/ciba` test page. Like the iOS POC, the UI
     * doesn't hardcode this — you scan a QR code containing a fresh link
     * instead, since `fid`/`t` are session-scoped and expire quickly.
     */
    const val TRANSMIT_PAGE_URL =
        "https://qraux.citi.com/ciba?fid=BID_b7d306b3&t=o82ebT9uRduwwx1NdmZOxg"

    /**
     * Scheme + host this app registers via AndroidManifest's
     * `${redirectScheme}://${redirectHost}/...` intent filter, used as the
     * callback target for the redirect-based auth session
     * (RedirectAuthSessionScreen / RedirectCallbackActivity).
     */
    const val REDIRECT_SCHEME = "epfbindidpoc"
    const val REDIRECT_HOST = "callback"
    const val REDIRECT_URI = "$REDIRECT_SCHEME://$REDIRECT_HOST"
}
