import Foundation
import Supabase

/// Observable auth session shared by both apps. Restores the persisted
/// Supabase session on launch and tracks sign-in/out changes.
@MainActor
final class SessionStore: ObservableObject {
    @Published private(set) var userID: String?
    @Published private(set) var email: String?
    @Published private(set) var isReady = false

    var isSignedIn: Bool { userID != nil }

    private let service = SupabaseService.shared

    /// Call once from the app root `.task`. Keeps listening for auth
    /// state changes for the lifetime of the scene.
    func bootstrap() async {
        guard AppConfig.isConfigured else {
            isReady = true
            return
        }
        for await (_, session) in service.client.auth.authStateChanges {
            userID = session?.user.id.uuidString
            email = session?.user.email
            isReady = true
        }
    }

    func signIn(email: String, password: String) async throws {
        try await service.signIn(email: email.trimmingCharacters(in: .whitespaces), password: password)
    }

    func signUp(email: String, password: String) async throws {
        try await service.signUp(email: email.trimmingCharacters(in: .whitespaces), password: password)
    }

    func signInWithGoogle() async throws {
        let idToken = try await GoogleSignInManager.idToken()
        try await service.signInWithGoogle(idToken: idToken)
    }

    func signOut() async throws {
        try await service.signOut()
        userID = nil
        email = nil
    }
}
