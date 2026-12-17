import SwiftUI

@main
struct RajawaliMotorAdminApp: App {
    @StateObject private var session = SessionStore()

    var body: some Scene {
        WindowGroup {
            AdminRootView()
                .environmentObject(session)
                .task { await session.bootstrap() }
        }
    }
}
