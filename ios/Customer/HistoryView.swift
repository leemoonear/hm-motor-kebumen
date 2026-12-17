import SwiftUI

struct HistoryView: View {
    @EnvironmentObject private var session: SessionStore

    @State private var bookings: [Booking] = []
    @State private var isLoading = false
    @State private var errorMessage: String?

    @State private var lookupQuery = ""
    @State private var lookupResults: [BookingSummary] = []
    @State private var isLookingUp = false
    @State private var lookupError: String?

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("Riwayat booking")
                    .font(RajawaliText.title)
                    .foregroundStyle(RajawaliColor.pale)

                lookupSection

                if session.isSignedIn {
                    myBookingsSection
                } else {
                    Text("Masuk dari tab Akun agar booking Anda otomatis tampil di sini. Tanpa masuk, gunakan pencarian kode booking di atas.")
                        .font(RajawaliText.caption)
                        .foregroundStyle(RajawaliColor.muted)
                        .rajawaliCard()
                }
            }
            .padding(16)
        }
        .rajawaliScreenBackground()
        .task(id: session.userID) {
            if let userID = session.userID {
                await loadMine(userID: userID)
            } else {
                bookings = []
            }
        }
    }

    // MARK: Sections

    private var lookupSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("Cari booking (kode / ID booking)")
                .font(RajawaliText.caption)
                .foregroundStyle(RajawaliColor.muted)
            HStack(spacing: 10) {
                TextField("Kode booking", text: $lookupQuery)
                    .autocapitalization(.none)
                    .disableAutocorrection(true)
                    .padding(12)
                    .background(RajawaliColor.evergreen, in: RoundedRectangle(cornerRadius: 12))
                    .foregroundStyle(RajawaliColor.pale)
                Button(isLookingUp ? "Mencari…" : "Cari") {
                    Task { await performLookup() }
                }
                .font(RajawaliText.button)
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
                .background(RajawaliColor.accent, in: RoundedRectangle(cornerRadius: 12))
                .foregroundStyle(.white)
                .disabled(lookupQuery.trimmingCharacters(in: .whitespaces).isEmpty || isLookingUp)
            }
            if let lookupError {
                Text(lookupError)
                    .font(RajawaliText.caption)
                    .foregroundStyle(RajawaliColor.highlight)
            }
            ForEach(lookupResults.indices, id: \.self) { index in
                summaryCard(lookupResults[index])
            }
            if !lookupResults.isEmpty {
                Text("Hasil pencarian tamu bersifat ringkas. Detail tagihan/invoice menyusul pada fase pembayaran.")
                    .font(RajawaliText.caption)
                    .foregroundStyle(RajawaliColor.muted)
            }
        }
    }

    private var myBookingsSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("Booking saya")
                    .font(RajawaliText.heading)
                    .foregroundStyle(RajawaliColor.pale)
                Spacer()
                Button("Muat ulang") {
                    if let userID = session.userID { Task { await loadMine(userID: userID) } }
                }
                .font(RajawaliText.caption)
            }
            if isLoading {
                ProgressView().tint(RajawaliColor.pale)
            } else if let errorMessage {
                Text(errorMessage)
                    .font(RajawaliText.caption)
                    .foregroundStyle(RajawaliColor.highlight)
            } else if bookings.isEmpty {
                Text("Belum ada booking pada akun ini.")
                    .font(RajawaliText.caption)
                    .foregroundStyle(RajawaliColor.muted)
            } else {
                ForEach(bookings) { booking in
                    bookingRow(booking)
                }
            }
        }
    }

    // MARK: Rows

    private func bookingRow(_ booking: Booking) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(alignment: .top) {
                Text(booking.bookingCode ?? String(booking.id.prefix(8)))
                    .font(.system(size: 16, weight: .bold, design: .rounded))
                    .foregroundStyle(RajawaliColor.pale)
                Spacer()
                statusPill(booking.status)
            }
            Text(booking.service)
                .font(RajawaliText.body)
                .foregroundStyle(RajawaliColor.pale)
            Text("\(booking.date) · \(String(booking.time.prefix(5))) · \(booking.plate)")
                .font(RajawaliText.caption)
                .foregroundStyle(RajawaliColor.muted)
            Text("\(booking.brand) \(booking.model)")
                .font(RajawaliText.caption)
                .foregroundStyle(RajawaliColor.muted)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .rajawaliCard()
    }

    private func summaryCard(_ row: BookingSummary) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Text(row.bookingCode ?? (row.id.map { String($0.prefix(8)) } ?? "-"))
                    .font(.system(size: 16, weight: .bold, design: .rounded))
                    .foregroundStyle(RajawaliColor.pale)
                Spacer()
                if let status = row.status { statusPill(status) }
            }
            if let service = row.service {
                Text(service).font(RajawaliText.body).foregroundStyle(RajawaliColor.pale)
            }
            let detail = [row.date, row.time.map { String($0.prefix(5)) }, row.plate]
                .compactMap { $0 }
                .joined(separator: " · ")
            if !detail.isEmpty {
                Text(detail).font(RajawaliText.caption).foregroundStyle(RajawaliColor.muted)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .rajawaliCard()
    }

    private func statusPill(_ status: String) -> some View {
        let color: Color = status.localizedCaseInsensitiveContains("selesai")
            ? RajawaliColor.success
            : (status.localizedCaseInsensitiveContains("batal") ? RajawaliColor.highlight : RajawaliColor.warning)
        return Text(status)
            .font(RajawaliText.caption)
            .padding(.horizontal, 8)
            .padding(.vertical, 3)
            .background(Capsule().fill(color.opacity(0.18)))
            .foregroundStyle(color)
    }

    // MARK: Loading

    private func loadMine(userID: String) async {
        isLoading = true
        errorMessage = nil
        defer { isLoading = false }
        do {
            bookings = try await SupabaseService.shared.myBookings(customerId: userID)
        } catch {
            errorMessage = "Gagal memuat riwayat: \(error.localizedDescription)"
        }
    }

    private func performLookup() async {
        isLookingUp = true
        lookupError = nil
        lookupResults = []
        defer { isLookingUp = false }
        do {
            lookupResults = try await SupabaseService.shared.lookupBooking(
                query: lookupQuery.trimmingCharacters(in: .whitespaces)
            )
            if lookupResults.isEmpty {
                lookupError = "Tidak ditemukan. Periksa kembali kode booking Anda."
            }
        } catch {
            lookupError = "Pencarian gagal: \(error.localizedDescription)"
        }
    }
}
