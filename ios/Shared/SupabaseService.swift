import Foundation
import Supabase

enum AppServiceError: LocalizedError {
    case notConfigured
    case missingBookingCode

    var errorDescription: String? {
        switch self {
        case .notConfigured:
            return "Aplikasi belum dikonfigurasi (URL/key Supabase kosong di AppConfig)."
        case .missingBookingCode:
            return "Booking tersimpan, tetapi kode booking belum diterbitkan server. Coba cari lagi di Riwayat."
        }
    }
}

/// Single Supabase client shared by the Customer and Admin targets.
/// Uses the public publishable key only — never a service_role key.
final class SupabaseService {
    static let shared = SupabaseService()

    let client: SupabaseClient

    private init() {
        let url = URL(string: AppConfig.supabaseURLString) ?? URL(string: "https://example.invalid")!
        let key = AppConfig.supabasePublishableKey.isEmpty ? "placeholder" : AppConfig.supabasePublishableKey
        client = SupabaseClient(supabaseURL: url, supabaseKey: key)
    }

    private func requireConfigured() throws {
        guard AppConfig.isConfigured else { throw AppServiceError.notConfigured }
    }

    // MARK: - Auth

    func signIn(email: String, password: String) async throws {
        try requireConfigured()
        _ = try await client.auth.signIn(email: email, password: password)
    }

    func signUp(email: String, password: String) async throws {
        try requireConfigured()
        _ = try await client.auth.signUp(email: email, password: password)
    }

    func signInWithGoogle(idToken: String) async throws {
        try requireConfigured()
        _ = try await client.auth.signInWithIdToken(
            credentials: .init(provider: .google, idToken: idToken)
        )
    }

    func signOut() async throws {
        try requireConfigured()
        try await client.auth.signOut()
    }

    // MARK: - Bookings

    func myBookings(customerId: String) async throws -> [Booking] {
        try requireConfigured()
        let rows: [Booking] = try await client
            .from("bookings")
            .select()
            .eq("customer_id", value: customerId)
            .order("created_at", ascending: false)
            .execute()
            .value
        return rows
    }

    /// Guest/any lookup through the search_booking RPC (same RPC the
    /// web and Android apps use to resolve a booking code).
    func lookupBooking(query: String) async throws -> [BookingSummary] {
        try requireConfigured()
        let rows: [BookingSummary] = try await client
            .rpc("search_booking", params: ["p_query": query])
            .execute()
            .value
        return rows
    }

    func createBooking(_ booking: NewBooking) async throws -> Booking {
        try requireConfigured()
        let inserted: [Booking] = try await client
            .from("bookings")
            .insert(booking)
            .select()
            .execute()
            .value
        guard let saved = inserted.first else { throw AppServiceError.missingBookingCode }
        return saved
    }

    func bookingCode(forBookingId bookingId: String) async throws -> String? {
        let rows = try await lookupBooking(query: bookingId)
        return rows.first?.bookingCode
    }
}
