# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A two-platform proof-of-concept that compares ways of presenting a Transmit
Security / BindID WebAuthn (CIBA) web page (a `/ciba?fid=...&t=...` link)
from a native app, to evaluate how WebAuthn/passkey behavior differs across
presentation mechanisms — in-process web view vs. system-browser-backed views
vs. callback-based auth sessions.

The repo is split by platform:

- **[ios/](ios/CLAUDE.md)** — SwiftUI POC comparing `WKWebView`,
  `SFSafariViewController`, and `ASWebAuthenticationSession`. Generated via
  XcodeGen from `ios/project.yml`.
- **[android/](android/CLAUDE.md)** — Jetpack Compose POC comparing
  `WebView`, Chrome Custom Tabs, and a hand-built redirect-based auth session
  (Android has no single API equivalent to `ASWebAuthenticationSession`).
  Standard Gradle project under `android/`.

Each platform's `CLAUDE.md` has the platform-specific commands, architecture,
and behavioral notes — read the relevant one before working in `ios/` or
`android/`. Both apps follow the same UX pattern deliberately, to keep the
comparison apples-to-apples: pick a presentation mechanism on the landing
screen, then scan a QR code containing a fresh Transmit `/ciba` link (the
`fid`/`t` query params are session-scoped and expire quickly, so neither app
hardcodes a test URL in the UI).

## Cross-platform comparison map

| Concern | iOS | Android |
|---|---|---|
| Isolated in-process web view | `WKWebView` | `android.webkit.WebView` |
| Shares system browser's session/passkey state | `SFSafariViewController` | Chrome Custom Tabs (`CustomTabsIntent`) |
| Callback-based auth session | `ASWebAuthenticationSession` (built-in) | Custom Tabs + a registered redirect URI + a bridge (hand-built — see `android/CLAUDE.md`) |
| Ephemeral/private session toggle | `prefersEphemeralWebBrowserSession` | `EXTRA_ENABLE_EPHEMERAL_BROWSING` (Chrome 116+) |
| Page console log relay | `WKScriptMessageHandler` + injected `WKUserScript` | `WebChromeClient.onConsoleMessage` |
| QR scan → load URL | AVFoundation (`AVCaptureSession`/`AVCaptureMetadataOutput`) | CameraX + ML Kit barcode scanning |

That last row's asymmetry — iOS needing its own AVFoundation pipeline vs.
Android needing its own redirect-callback plumbing — is itself one of the
more interesting platform-comparison findings to keep in mind.
