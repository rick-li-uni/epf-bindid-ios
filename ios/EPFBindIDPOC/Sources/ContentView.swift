import SwiftUI

/// Landing screen: pick which presentation mechanism to test the scanned
/// WebAuthn page with, then scan a QR code to load it. Each mechanism
/// exercises WebAuthn/passkeys differently and is worth comparing side by side:
///   - WKWebView: in-process web view, no shared Safari credential state
///   - SFSafariViewController: shares Safari's session/passkey state
///   - ASWebAuthenticationSession: ephemeral or shared web session with callback handling
struct ContentView: View {
    @State private var selectedPresentation: Presentation = .webView
    @State private var presentedRoute: Route?
    @State private var isScanningQRCode = false

    enum Presentation: String, CaseIterable, Identifiable {
        case webView = "WKWebView"
        case safariViewController = "SFSafariViewController"
        case authSession = "ASWebAuthenticationSession"

        var id: String { rawValue }
    }

    enum Route: Identifiable {
        case webView(URL)
        case safariViewController(URL)
        case authSession(URL)

        var id: String {
            switch self {
            case .webView(let url): "webView:\(url.absoluteString)"
            case .safariViewController(let url): "safari:\(url.absoluteString)"
            case .authSession(let url): "authSession:\(url.absoluteString)"
            }
        }
    }

    var body: some View {
        NavigationStack {
            List {
                Section("Presentation mechanism") {
                    Picker("Presentation mechanism", selection: $selectedPresentation) {
                        ForEach(Presentation.allCases) { presentation in
                            Text(presentation.rawValue).tag(presentation)
                        }
                    }
                    .pickerStyle(.inline)
                    .labelsHidden()
                }
                Section("Scan QR code") {
                    Button {
                        isScanningQRCode = true
                    } label: {
                        Label("Scan QR and open with \(selectedPresentation.rawValue)", systemImage: "camera")
                    }
                }
            }
            .navigationTitle("Transmit WebAuthn POC")
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button {
                        isScanningQRCode = true
                    } label: {
                        Image(systemName: "camera")
                    }
                    .accessibilityLabel("Scan QR code")
                }
            }
            .sheet(item: $presentedRoute) { route in
                switch route {
                case .webView(let url):
                    WebViewScreen(url: url)
                case .safariViewController(let url):
                    SafariViewControllerScreen(url: url)
                case .authSession(let url):
                    AuthSessionScreen(url: url)
                }
            }
            .fullScreenCover(isPresented: $isScanningQRCode) {
                QRScannerScreen { scannedURL in
                    presentedRoute = route(for: scannedURL, using: selectedPresentation)
                }
            }
        }
    }

    private func route(for url: URL, using presentation: Presentation) -> Route {
        switch presentation {
        case .webView: .webView(url)
        case .safariViewController: .safariViewController(url)
        case .authSession: .authSession(url)
        }
    }
}
