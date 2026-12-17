import Foundation

// MARK: - App configuration
//
// Fill these with the SAME public values the web/Android builds use
// (VITE_SUPABASE_URL / VITE_SUPABASE_PUBLISHABLE_KEY / GOOGLE_WEB_CLIENT_ID
// from the project .env.local). The publishable key and the Google
// web client ID are public identifiers, not secrets. Until they are
// filled in, the app shows a "not configured" state instead of failing.

enum AppConfig {
    static let supabaseURLString = ""
    static let supabasePublishableKey = ""
    static let googleWebClientID = ""

    static var isConfigured: Bool {
        !supabaseURLString.isEmpty && !supabasePublishableKey.isEmpty
    }
}

// MARK: - Booking (public.bookings)

struct Booking: Codable, Identifiable, Hashable {
    var id: String
    var bookingCode: String?
    var name: String
    var phone: String
    var vehicleType: String
    var brand: String
    var model: String
    var plate: String
    var year: String?
    var service: String
    var complaint: String
    var date: String
    var time: String
    var status: String
    var createdAt: String?
    var customerId: String?

    enum CodingKeys: String, CodingKey {
        case id
        case bookingCode = "booking_code"
        case name, phone
        case vehicleType = "vehicle_type"
        case brand, model, plate, year, service, complaint, date, time, status
        case createdAt = "created_at"
        case customerId = "customer_id"
    }
}

/// Insert payload for public.bookings (booking_code is server-generated).
struct NewBooking: Encodable {
    var id: String
    var name: String
    var phone: String
    var vehicleType: String
    var brand: String
    var model: String
    var plate: String
    var year: String?
    var service: String
    var complaint: String
    var customerId: String?
    var date: String
    var time: String
    var status: String

    enum CodingKeys: String, CodingKey {
        case id, name, phone, brand, model, plate, year, service, complaint, date, time, status
        case vehicleType = "vehicle_type"
        case customerId = "customer_id"
    }
}

/// Minimal row returned by the search_booking RPC (guest lookup).
struct BookingSummary: Decodable {
    var id: String?
    var bookingCode: String?
    var status: String?
    var service: String?
    var date: String?
    var time: String?
    var plate: String?

    enum CodingKeys: String, CodingKey {
        case id, status, service, date, time, plate
        case bookingCode = "booking_code"
    }
}

// MARK: - Invoice (phase 2 UI; model mirrors public.invoices)

struct Invoice: Codable, Identifiable, Hashable {
    var id: String
    var invoiceNumber: String
    var description: String
    var amount: Double
    var depositAmount: Double
    var paymentStatus: String
    var dueAt: String?

    enum CodingKeys: String, CodingKey {
        case id, description, amount
        case invoiceNumber = "invoice_number"
        case depositAmount = "deposit_amount"
        case paymentStatus = "payment_status"
        case dueAt = "due_at"
    }
}

// MARK: - Catalog constants (mirror src/lib/services.ts + web/Android)

struct WorkshopService: Identifiable, Hashable {
    var id: String
    var title: String
    var note: String
    var description: String
}

enum WorkshopCatalog {
    static let services: [WorkshopService] = [
        WorkshopService(id: "servis-mesin", title: "Servis Mesin", note: "Performa prima", description: "Diagnosa dan perbaikan mesin untuk performa optimal."),
        WorkshopService(id: "tune-up", title: "Tune Up", note: "Lebih responsif", description: "Penyetelan menyeluruh untuk kendaraan yang responsif."),
        WorkshopService(id: "ganti-oli", title: "Ganti Oli", note: "Perawatan rutin", description: "Perawatan berkala dengan oli berkualitas dan tepat."),
        WorkshopService(id: "rem-transmisi", title: "Rem & Transmisi", note: "Aman di jalan", description: "Pemeriksaan sistem pengereman dan perpindahan gigi."),
        WorkshopService(id: "kelistrikan", title: "Kelistrikan", note: "Diagnosa akurat", description: "Deteksi dan perbaikan kelistrikan kendaraan."),
        WorkshopService(id: "kaki-kaki", title: "Kaki-kaki", note: "Berkendara nyaman", description: "Perbaikan suspensi, roda, dan stabilitas berkendara."),
        WorkshopService(id: "ac-service", title: "Servis AC Mobil", note: "Kabin kembali dingin", description: "Inspeksi, pengisian freon, dan perbaikan AC mobil."),
        WorkshopService(id: "car-modification", title: "Modifikasi Mobil", note: "Tampil beda, tetap aman", description: "Modifikasi eksterior, interior, dan pencahayaan."),
        WorkshopService(id: "body-repainting", title: "Body Repair & Cat", note: "Rapikan penampilan", description: "Perbaikan bodi penyok dan pengecatan ulang."),
    ]

    static let vehicleTypes = ["Mobil", "Mobil Niaga", "Truk", "Bus", "Armada Perusahaan"]
    static let bookingSlots = ["08:00", "09:30", "11:00", "13:00", "14:30", "16:00"]
    static let initialStatus = "Menunggu konfirmasi"
}
