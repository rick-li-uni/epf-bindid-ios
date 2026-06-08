import SwiftUI
import SafariServices

/// Loads the Transmit page in SFSafariViewController.
///
/// This shares Safari's session/cookie/passkey state with the system,
/// so platform passkeys created via Safari should be available here —
/// the main reason to test this path against WKWebView's isolated context.
struct SafariViewControllerScreen: UIViewControllerRepresentable {
    let url: URL

    func makeUIViewController(context: Context) -> SFSafariViewController {
        let configuration = SFSafariViewController.Configuration()
        configuration.entersReaderIfAvailable = false
        return SFSafariViewController(url: url, configuration: configuration)
    }

    func updateUIViewController(_ uiViewController: SFSafariViewController, context: Context) {}
}
