import Foundation
import UIKit

#if canImport(GoogleSignIn)
import GoogleSignIn
#endif

enum GoogleSignInManagerError: LocalizedError {
    case notPresentable
    case missingIDToken
    case notConfigured

    var errorDescription: String? {
        switch self {
        case .notPresentable:
            return "Tidak dapat menampilkan dialog Google Sign-In."
        case .missingIDToken:
            return "Google tidak mengembalikan ID token."
        case .notConfigured:
            return "Google Sign-In belum dikonfigurasi (GOOGLE_WEB_CLIENT_ID kosong di AppConfig)."
        }
    }
}

/// Native Google Sign-In (mirrors the Android Credential Manager
/// flow): obtain a Google ID token on-device, then hand it to
/// Supabase — no browser redirect needed.
/// Requires: GoogleSignIn-iOS package, the web client ID above in
/// GIDConfiguration, and (for the OAuth redirect variant) the
/// reversed-client-ID URL scheme + GoogleService-Info.plist; see README.
enum GoogleSignInManager {
    static func idToken() async throws -> String {
        guard !AppConfig.googleWebClientID.isEmpty else {
            throw GoogleSignInManagerError.notConfigured
        }
        #if canImport(GoogleSignIn)
        guard let presenter = topViewController() else {
            throw GoogleSignInManagerError.notPresentable
        }
        let clientID = AppConfig.googleWebClientID
        return try await withCheckedThrowingContinuation { continuation in
            GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: clientID)
            GIDSignIn.sharedInstance.signIn(withPresenting: presenter) { result, error in
                if let error {
                    continuation.resume(throwing: error)
                    return
                }
                guard let token = result?.user.idToken?.tokenString else {
                    continuation.resume(throwing: GoogleSignInManagerError.missingIDToken)
                    return
                }
                continuation.resume(returning: token)
            }
        }
        #else
        throw GoogleSignInManagerError.notConfigured
        #endif
    }

    private static func topViewController() -> UIViewController? {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        let windows = scenes.flatMap { $0.windows }
        var controller = windows.first(where: { $0.isKeyWindow })?.rootViewController
            ?? windows.first?.rootViewController
        while let presented = controller?.presentedViewController {
            controller = presented
        }
        return controller
    }
}
