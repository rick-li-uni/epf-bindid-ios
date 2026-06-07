import Foundation

enum Config {
    /// The Transmit Security / BindID WebAuthn (CIBA) test page under evaluation.
    /// Replace `fid`/`t` with fresh values from a live session before each test run.
    static let transmitPageURL = URL(string: "https://qraux.citi.com/ciba?fid=BID_b7d306b3&t=o82ebT9uRduwwx1NdmZOxg")!

    /// Custom URL scheme this POC registers, used as the callback target for
    /// ASWebAuthenticationSession when the Transmit flow redirects back to the app.
    static let callbackURLScheme = "epfbindidpoc"
}
