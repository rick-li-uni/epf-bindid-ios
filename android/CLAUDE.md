# CLAUDE.md (Android)

This file provides guidance to Claude Code (claude.ai/code) when working with the Android module of this repository. See [../CLAUDE.md](../CLAUDE.md) for the repo-wide overview and how this relates to [../ios](../ios).

## What this is

The Android counterpart to the iOS POC: it compares three ways of presenting
a Transmit Security / BindID WebAuthn (CIBA) web page from a native app, to
evaluate how WebAuthn/passkey behavior differs across them:

- `WebView` (`android.webkit.WebView`) — in-process web view with its own
  isolated cookie/credential context. Analog to iOS's `WKWebView`.
- Chrome Custom Tabs (`androidx.browser.customtabs.CustomTabsIntent`) — runs
  in Chrome's process and shares its session/cookie/passkey state. Analog to
  iOS's `SFSafariViewController`.
- Redirect auth session (Custom Tabs + a registered redirect URI) — the
  closest Android analog to `ASWebAuthenticationSession`. Unlike iOS, Android
  has no single API that opens a tab *and* hands you the callback URL, so
  this POC builds that plumbing itself (see Architecture).

As with the iOS app, there's no hardcoded test URL in the UI — pick a
mechanism on the landing screen, then scan a QR code containing a Transmit
`/ciba?fid=...&t=...` link (the `fid`/`t` params are session-scoped and
expire quickly). `Config.TRANSMIT_PAGE_URL` exists as a reference constant
but isn't wired into the UI.

## Common commands

This is a standard Gradle/Android project. From `android/`:

```
./gradlew :app:assembleDebug          # build a debug APK
./gradlew :app:compileDebugKotlin     # fast compile-only check (no resource/dex steps)
./gradlew :app:installDebug           # install on a connected device/emulator (needs adb)
```

There is no test target yet — like the iOS app, this is a manual-comparison
POC, not a test suite.

### SDK setup (this environment)

The Android SDK lives at `~/android-sdk` (installed via
`brew install --cask android-commandlinetools`, then
`sdkmanager --sdk_root=~/android-sdk --install "platform-tools" "platforms;android-34" "build-tools;34.0.0"`).
`local.properties` (gitignored, machine-specific) points `sdk.dir` there —
recreate it with `echo "sdk.dir=$HOME/android-sdk" > local.properties` on a
fresh checkout. `adb` is at `~/android-sdk/platform-tools/adb`.

## Architecture

Single-module Compose app (`app/`), namespace `com.epf.poc.bindid`, minSdk 26 / compileSdk 34:

- [MainActivity.kt](app/src/main/java/com/epf/poc/bindid/MainActivity.kt) —
  single-activity Compose app with a small sealed-interface `Screen` state
  machine (`Home -> Scanning -> Result`) standing in for the iOS app's
  `.sheet`/`.fullScreenCover`-driven `Route` navigation. No Jetpack Navigation
  dependency — the flow is intentionally linear.
- [ui/HomeScreen.kt](app/src/main/java/com/epf/poc/bindid/ui/HomeScreen.kt) —
  landing screen; a `Presentation` enum drives a radio-button selector
  (analog to iOS's segmented `Picker`/`Presentation`). The "Scan QR" button
  requests camera permission via `ActivityResultContracts.RequestPermission`
  before launching the scanner.
- [qr/QRScannerScreen.kt](app/src/main/java/com/epf/poc/bindid/qr/QRScannerScreen.kt) —
  CameraX (`ProcessCameraProvider`/`ImageAnalysis`) + ML Kit barcode scanning
  (`BarcodeScanning`, restricted to `FORMAT_QR_CODE`); reports the first
  decoded payload via `onScan`. Analog to iOS's AVFoundation-based
  `QRScannerScreen`.
- [ui/WebViewScreen.kt](app/src/main/java/com/epf/poc/bindid/ui/WebViewScreen.kt) —
  `android.webkit.WebView` wrapped via `AndroidView`. `WebViewClient` logs
  navigation lifecycle (`onPageStarted`/`onPageFinished`/`onReceivedError`)
  and surfaces failures as a red banner instead of a silent blank page;
  `WebChromeClient.onConsoleMessage` relays the page's `console.*` output to
  Logcat (tag `WebView`) — the Android analog of the iOS app's
  `ConsoleBridge`/`WKScriptMessageHandler` relay.
- [ui/CustomTabsScreen.kt](app/src/main/java/com/epf/poc/bindid/ui/CustomTabsScreen.kt) —
  launches `CustomTabsIntent` immediately on composition (mirrors iOS
  presenting `SFSafariViewController` on sheet appearance), with a manual
  "Reopen" button for re-running the comparison.
- [ui/RedirectAuthSessionScreen.kt](app/src/main/java/com/epf/poc/bindid/ui/RedirectAuthSessionScreen.kt) +
  [webauthn/RedirectCallbackActivity.kt](app/src/main/java/com/epf/poc/bindid/webauthn/RedirectCallbackActivity.kt) +
  [webauthn/RedirectAuthSessionBridge.kt](app/src/main/java/com/epf/poc/bindid/webauthn/RedirectAuthSessionBridge.kt) —
  the redirect-session flow, three pieces because Android has no single
  "open a tab and get the callback URL" API:
    1. The screen launches a `CustomTabsIntent` (with an `ephemeral` toggle
       wired to `EXTRA_ENABLE_EPHEMERAL_BROWSING`, the closest analog to
       `prefersEphemeralWebBrowserSession`)
    2. `RedirectCallbackActivity` is registered in the manifest for
       `epfbindidpoc://callback/...` (`singleTask`, `BROWSABLE`) and receives
       control when the Transmit flow redirects back to the app
    3. It hands the resulting `Uri` to `RedirectAuthSessionBridge` (a
       `MutableStateFlow`) and finishes; the screen observes the flow via
       `collectAsStateWithLifecycle` to display the result
- [Config.kt](app/src/main/java/com/epf/poc/bindid/Config.kt) — the reference
  Transmit page URL and the `epfbindidpoc://callback` redirect URI constants
  (also referenced from `app/build.gradle.kts` via `manifestPlaceholders` for
  the intent-filter `scheme`/`host`).

When adding a new presentation mechanism, follow the existing pattern: a
Compose screen function added as a `Presentation` enum case and a branch in
`MainActivity`'s `App()` `when`.

## Behavioral notes worth knowing before changing this code

- The redirect auth session only completes if the live Transmit `/ciba`
  session is configured server-side to redirect to `epfbindidpoc://callback`.
  If it isn't, the Custom Tab just sits there until manually dismissed — an
  expected POC finding (mirrors the iOS `ASWebAuthenticationSession` note),
  not a bug in the harness.
- `WebView` has its own credential/cookie context, separate from Chrome;
  platform passkey creation inside it generally requires API 34+ and a
  verified Digital Asset Links association — the rough Android counterpart to
  iOS's `webcredentials` associated domains. Custom Tabs and the redirect
  session, by contrast, share Chrome's session state.
- `EXTRA_ENABLE_EPHEMERAL_BROWSING` requires Chrome 116+ (roughly paired with
  API 34) and is silently ignored on browsers that don't support it — verify
  it's actually taking effect on the test device before drawing conclusions
  from the "ephemeral" toggle.
- A "blank page" after scanning a QR code is most often an expired Transmit
  `fid`/`t` token or a network/ATS-equivalent issue, not a scanner bug —
  `WebViewScreen`'s red banner overlay and Logcat (`onReceivedError`) surface
  the underlying cause.
