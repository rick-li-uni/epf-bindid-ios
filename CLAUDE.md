# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

An iOS proof-of-concept that compares three ways of presenting a Transmit
Security / BindID WebAuthn (CIBA) web page from a native app, to evaluate
how WebAuthn/passkey behavior differs across them:

- `WKWebView` — in-process web view with its own isolated cookie/credential context
- `SFSafariViewController` — shares Safari's session/cookie/passkey state
- `ASWebAuthenticationSession` — web auth flow with app callback handling and an
  `ephemeral` toggle (shared vs. private browsing context)

There is no hardcoded test URL in the UI. The flow is: pick a presentation
mechanism on the landing screen (a segmented `Picker`), then tap the camera
button to scan a QR code containing a Transmit `/ciba?fid=...&t=...` link —
the scanned URL is opened with whichever mechanism is currently selected.
`Config.transmitPageURL` in [Config.swift](EPFBindIDPOC/Sources/Config.swift)
still exists as a reference/fallback constant but is not wired into the UI.

## Project generation — IMPORTANT

The Xcode project (`EPFBindIDPOC.xcodeproj`) is **generated from
[project.yml](project.yml) via XcodeGen** — do not hand-edit `project.pbxproj`.
After changing `project.yml` (or adding/removing source files, since XcodeGen
picks up folders by path), regenerate with:

```
xcodegen generate
```

XcodeGen is installed via Homebrew (`brew install xcodegen`).

## Common commands

Build for device (avoids the simulator toolchain):
```
xcodebuild -project EPFBindIDPOC.xcodeproj -scheme EPFBindIDPOC \
  -destination 'generic/platform=iOS' CODE_SIGNING_ALLOWED=NO build
```

Type-check Swift sources directly without invoking the full Xcode build system
(useful when `xcodebuild`'s simulator plugin is broken — see Known issues):
```
SDK=$(xcrun --sdk iphoneos --show-sdk-path)
xcrun swiftc -typecheck -sdk "$SDK" -target arm64-apple-ios16.0 EPFBindIDPOC/Sources/*.swift
```

There is no test target or scheme yet — this is a manual-comparison POC, not a
test suite.

## Architecture

Single-target SwiftUI app, deployment target iOS 16.0:

- [POCApp.swift](EPFBindIDPOC/Sources/POCApp.swift) — `@main` entry point
- [ContentView.swift](EPFBindIDPOC/Sources/ContentView.swift) — landing screen.
  `Presentation` (a `CaseIterable` enum) drives a segmented `Picker` for choosing
  the mechanism; `Route` (carrying the scanned `URL`) drives the presentation
  sheet. The toolbar/section camera button presents `QRScannerScreen` full-screen;
  a successful scan is routed via `route(for:using:)` to whichever `Presentation`
  is currently selected
- [QRScannerScreen.swift](EPFBindIDPOC/Sources/QRScannerScreen.swift) — AVFoundation
  QR scanner (`AVCaptureSession` + `AVCaptureMetadataOutput`) wrapped as
  `UIViewControllerRepresentable`; decodes the first QR payload, validates it as
  a URL, and reports it back via an `onScan` closure. Requires
  `NSCameraUsageDescription` (set via `project.yml`, not hand-edited in the plist)
- [WebViewScreen.swift](EPFBindIDPOC/Sources/WebViewScreen.swift) — SwiftUI `View`
  wrapping a `WKWebView` (`WebViewRepresentable`, `UIViewRepresentable`).
  `Coordinator` is both a `WKNavigationDelegate` (surfaces load failures as a red
  banner overlay instead of leaving a silent blank page, and prints lifecycle
  events — `didStartProvisionalNavigation`/`didCommit`/`didFail`/`didFinish` — to
  stdout) and a `WKScriptMessageHandler` that relays the page's `console.*` calls
  to stdout via `ConsoleBridge` (a `WKUserScript` injected at document-start that
  monkey-patches `console.log/info/warn/error/debug` to also `postMessage` to
  native code). All of it shows up prefixed `[WebView]` / `[WebView console.*]`
  in Xcode's console — handy for watching what the Transmit page logs during a
  WebAuthn attempt without opening Safari Web Inspector mid-flow.
  `WKWebConfigurationFactory` builds the shared `WKWebViewConfiguration`
- [SafariViewControllerScreen.swift](EPFBindIDPOC/Sources/SafariViewControllerScreen.swift) —
  `SFSafariViewController` wrapped as `UIViewControllerRepresentable`
- [AuthSessionScreen.swift](EPFBindIDPOC/Sources/AuthSessionScreen.swift) —
  `ASWebAuthenticationSession` driven by `AuthSessionCoordinator`
  (`ASWebAuthenticationPresentationContextProviding`); has an `ephemeral` toggle
  bound to `prefersEphemeralWebBrowserSession`
- [Config.swift](EPFBindIDPOC/Sources/Config.swift) — the test page URL and the
  app's custom URL scheme (`epfbindidpoc`) used as the `ASWebAuthenticationSession`
  callback target

When adding a new presentation mechanism, follow the existing pattern: a
`UIViewRepresentable`/`UIViewControllerRepresentable` (or coordinator-based) screen
type, added as a new `Route` case in `ContentView`.

## Behavioral notes worth knowing before changing this code

- `ASWebAuthenticationSession` only completes if the Transmit page redirects to
  `Config.callbackURLScheme://...`. If the live `/ciba` session has no app-scheme
  redirect configured server-side, the session will hang until manually dismissed —
  that is an expected POC finding, not a bug to "fix" in the harness.
- `WKWebView` has its own credential/cookie context, separate from Safari; platform
  passkey creation inside it generally requires WebAuthn entitlements and an
  associated `webcredentials` domain. `SFSafariViewController` and a non-ephemeral
  `ASWebAuthenticationSession`, by contrast, share Safari's session state.
- `prefersEphemeralWebBrowserSession` is the toggle that determines whether
  `ASWebAuthenticationSession` shares persistent state or runs isolated — compare
  both when evaluating WebAuthn behavior.
- A "blank page" after scanning a QR code is most often an expired Transmit
  `fid`/`t` token (they're session-scoped and short-lived) or an ATS/network
  issue, not a bug in the scanner — `WebViewScreen`'s red banner overlay
  surfaces the underlying `WKNavigationDelegate` error to distinguish these.

## Known issues in this environment

`xcodebuild` fails immediately with a broken `IDESimulatorFoundation` plugin
(symbol-not-found in `DVTDownloads.framework`) for *any* destination, including
`generic/platform=iOS`. This is an Xcode 26.5 installation issue, not a project
problem. The suggested fix `sudo xcodebuild -runFirstLaunch` requires an
interactive password. Until that's resolved, use the `swiftc -typecheck` command
above to validate Swift changes, or build/run from Xcode.app directly.
