import SwiftUI
import AuthenticationServices

/// Drives the Transmit page through ASWebAuthenticationSession.
///
/// Notes for this POC:
///  - The Transmit/CIBA page must redirect to `Config.callbackURLScheme://...`
///    for the session to complete and call back into the app. If the page
///    has no app-scheme redirect configured server-side, this path will hang
///    until the user dismisses it manually — that's a finding worth recording,
///    not a bug in this harness.
///  - `prefersEphemeralWebBrowserSession` toggles whether the session shares
///    Safari's persistent cookie/passkey state (false) or runs in a private,
///    isolated context (true). Compare both to see how WebAuthn behaves.
struct AuthSessionScreen: View {
    let url: URL

    @State private var statusText = "Idle"
    @State private var ephemeral = false
    @StateObject private var coordinator = AuthSessionCoordinator()

    var body: some View {
        VStack(spacing: 16) {
            Toggle("Ephemeral session (prefersEphemeralWebBrowserSession)", isOn: $ephemeral)
                .padding(.horizontal)

            Button("Start ASWebAuthenticationSession") {
                start()
            }

            Text(statusText)
                .font(.footnote)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
                .padding(.horizontal)

            Spacer()
        }
        .padding(.top, 32)
    }

    private func start() {
        statusText = "Starting session…"
        coordinator.start(
            url: url,
            callbackURLScheme: Config.callbackURLScheme,
            ephemeral: ephemeral
        ) { result in
            switch result {
            case .success(let callbackURL):
                statusText = "Completed.\nCallback: \(callbackURL.absoluteString)"
            case .failure(let error):
                statusText = "Failed: \(error.localizedDescription)"
            }
        }
    }
}

@MainActor
final class AuthSessionCoordinator: NSObject, ObservableObject, ASWebAuthenticationPresentationContextProviding {
    private var session: ASWebAuthenticationSession?

    func start(
        url: URL,
        callbackURLScheme: String,
        ephemeral: Bool,
        completion: @escaping (Result<URL, Error>) -> Void
    ) {
        let session = ASWebAuthenticationSession(url: url, callbackURLScheme: callbackURLScheme) { callbackURL, error in
            if let error {
                completion(.failure(error))
            } else if let callbackURL {
                completion(.success(callbackURL))
            }
        }
        session.prefersEphemeralWebBrowserSession = ephemeral
        session.presentationContextProvider = self
        self.session = session
        session.start()
    }

    nonisolated func presentationAnchor(for session: ASWebAuthenticationSession) -> ASPresentationAnchor {
        MainActor.assumeIsolated {
            UIApplication.shared.connectedScenes
                .compactMap { $0 as? UIWindowScene }
                .flatMap { $0.windows }
                .first { $0.isKeyWindow } ?? ASPresentationAnchor()
        }
    }
}
