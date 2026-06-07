import SwiftUI
@preconcurrency import WebKit

/// Loads the Transmit page in an in-process WKWebView.
///
/// WebAuthn/passkey support requires `webView.configuration.preferences`
/// on iOS 17.4+ (`isElementFullscreenEnabled` is unrelated; the relevant
/// flag is the WebAuthn entitlement plus associated domains for passkeys).
/// Without `webAuthenticationApplications`/the webcredentials associated
/// domain, platform passkey creation inside a WKWebView will typically fail
/// or fall back to other authenticators — that fallback behavior is exactly
/// what this POC is probing.
///
/// Surfaces navigation failures as an overlay banner instead of a silent
/// blank page — useful when loading scanned URLs whose validity (https,
/// reachability, ATS exceptions, expired Transmit `fid`/`t` tokens, etc.)
/// isn't known ahead of time. Also prints navigation lifecycle events and
/// the page's `console.*` output to stdout (visible in Xcode's console),
/// since Safari Web Inspector isn't always convenient mid-WebAuthn-flow.
struct WebViewScreen: View {
    let url: URL

    @State private var loadError: String?

    var body: some View {
        ZStack(alignment: .top) {
            WebViewRepresentable(url: url, loadError: $loadError)
                .ignoresSafeArea(edges: .bottom)

            if let loadError {
                Text(loadError)
                    .font(.footnote)
                    .multilineTextAlignment(.center)
                    .padding(12)
                    .frame(maxWidth: .infinity)
                    .background(.red.opacity(0.85))
                    .foregroundStyle(.white)
            }
        }
    }
}

private struct WebViewRepresentable: UIViewRepresentable {
    let url: URL
    @Binding var loadError: String?

    func makeCoordinator() -> Coordinator {
        Coordinator(loadError: $loadError)
    }

    func makeUIView(context: Context) -> WKWebView {
        let configuration = WKWebConfigurationFactory.makeConfiguration()
        configuration.userContentController.add(context.coordinator, contentWorld: .page, name: ConsoleBridge.messageHandlerName)
        configuration.userContentController.addUserScript(ConsoleBridge.userScript)

        let webView = WKWebView(frame: .zero, configuration: configuration)
        webView.navigationDelegate = context.coordinator
        webView.load(URLRequest(url: url))
        return webView
    }

    func updateUIView(_ uiView: WKWebView, context: Context) {}

    final class Coordinator: NSObject, WKNavigationDelegate, WKScriptMessageHandler {
        @Binding var loadError: String?

        init(loadError: Binding<String?>) {
            _loadError = loadError
        }

        // MARK: WKNavigationDelegate — lifecycle logging

        func webView(_ webView: WKWebView, didStartProvisionalNavigation navigation: WKNavigation!) {
            print("[WebView] didStartProvisionalNavigation: \(webView.url?.absoluteString ?? "-")")
        }

        func webView(_ webView: WKWebView, didCommit navigation: WKNavigation!) {
            print("[WebView] didCommit: \(webView.url?.absoluteString ?? "-")")
        }

        func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError error: Error) {
            print("[WebView] didFailProvisionalNavigation: \(error.localizedDescription)")
            loadError = "Failed to load page:\n\(error.localizedDescription)"
        }

        func webView(_ webView: WKWebView, didFail navigation: WKNavigation!, withError error: Error) {
            print("[WebView] didFail: \(error.localizedDescription)")
            loadError = "Page load error:\n\(error.localizedDescription)"
        }

        func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) {
            print("[WebView] didFinish: \(webView.url?.absoluteString ?? "-")")
            loadError = nil
        }

        // MARK: WKScriptMessageHandler — console.* relay from the page

        func userContentController(_ userContentController: WKUserContentController, didReceive message: WKScriptMessage) {
            guard message.name == ConsoleBridge.messageHandlerName,
                  let body = message.body as? [String: Any],
                  let level = body["level"] as? String,
                  let text = body["message"] as? String else { return }
            print("[WebView console.\(level)] \(text)")
        }
    }
}

/// Injects a script that overrides `console.log/info/warn/error/debug` to
/// also forward each call to native code via a script message handler, so
/// page console output shows up in Xcode's console alongside navigation logs.
private enum ConsoleBridge {
    static let messageHandlerName = "consoleBridge"

    static let userScript: WKUserScript = {
        let source = """
        (function () {
            var bridge = window.webkit.messageHandlers.\(messageHandlerName);
            ['log', 'info', 'warn', 'error', 'debug'].forEach(function (level) {
                var original = console[level] ? console[level].bind(console) : function () {};
                console[level] = function () {
                    try {
                        var message = Array.prototype.slice.call(arguments).map(function (arg) {
                            try { return typeof arg === 'string' ? arg : JSON.stringify(arg); }
                            catch (e) { return String(arg); }
                        }).join(' ');
                        bridge.postMessage({ level: level, message: message });
                    } catch (e) {}
                    original.apply(console, arguments);
                };
            });
        })();
        """
        return WKUserScript(source: source, injectionTime: .atDocumentStart, forMainFrameOnly: false)
    }()
}

enum WKWebConfigurationFactory {
    static func makeConfiguration() -> WKWebViewConfiguration {
        let configuration = WKWebViewConfiguration()
        configuration.allowsInlineMediaPlayback = true
        configuration.defaultWebpagePreferences.allowsContentJavaScript = true
        return configuration
    }
}
