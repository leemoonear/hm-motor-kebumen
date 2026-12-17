import SwiftUI

/// Staff shell (bundle com.rajawalimotor.admin).
///
/// Phase 1 scope: staff sign-in gate + section menu. The operational
/// screens (bookings board, proposals/invoices, payment review,
/// catalog & stock, support chat inbox, settings) are Phase 3 —
/// tracked in ios/README.md against the Android Admin parity list.
/// Nothing here writes business data yet, by design.
struct AdminRootView: View {
    @EnvironmentObject private var session: SessionStore

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    header
                    if session.isSignedIn {
                        dashboardMenu
                    } else {
                        StaffLoginView()
                    }
                }
                .padding(16)
            }
            .rajawaliScreenBackground()
            .navigationTitle("Rajawali Admin")
            .navigationBarTitleDisplayMode(.inline)
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("NEW RAJAWALI MOTOR")
                .font(RajawaliText.eyebrow)
                .foregroundStyle(RajawaliColor.orange)
            Text("Dashboard staf")
                .font(RajawaliText.title)
                .foregroundStyle(RajawaliColor.pale)
            Text(session.isSignedIn
                 ? "Masuk sebagai \(session.email ?? "staf"). Menu operasional menyusul (Fase 3)."
                 : "Masuk dengan akun staf (super_admin / admin / manager / cashier / mechanic). Pelanggan tidak memiliki akses ke aplikasi ini — role diperiksa server oleh RLS.")
                .font(RajawaliText.caption)
                .foregroundStyle(RajawaliColor.muted)
        }
    }

    private var dashboardMenu: some View {
        VStack(alignment: .leading, spacing: 12) {
            ForEach(AdminSection.allCases, id: \.self) { section in
                HStack(spacing: 12) {
                    Image(systemName: section.symbol)
                        .foregroundStyle(RajawaliColor.accent)
                        .frame(width: 28)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(section.title)
                            .font(RajawaliText.body)
                            .foregroundStyle(RajawaliColor.pale)
                        Text(section.subtitle)
                            .font(RajawaliText.caption)
                            .foregroundStyle(RajawaliColor.muted)
                    }
                    Spacer()
                    Text("Fase 3")
                        .font(RajawaliText.caption)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 3)
                        .background(Capsule().fill(RajawaliColor.warning.opacity(0.18)))
                        .foregroundStyle(RajawaliColor.warning)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .rajawaliCard()
            }
            Button("Keluar") {
                Task { try? await session.signOut() }
            }
            .buttonStyle(RajawaliPrimaryButtonStyle(background: RajawaliColor.evergreen))
        }
    }
}

private enum AdminSection: CaseIterable {
    case bookings, proposals, payments, catalog, chat, settings

    var title: String {
        switch self {
        case .bookings: return "Booking"
        case .proposals: return "Penawaran & invoice"
        case .payments: return "Pembayaran & bukti"
        case .catalog: return "Katalog & stok"
        case .chat: return "Chat pelanggan"
        case .settings: return "Pengaturan"
        }
    }

    var subtitle: String {
        switch self {
        case .bookings: return "Antrean, status, pencarian"
        case .proposals: return "Terbitkan & kelola tagihan"
        case .payments: return "Tinjau bukti transfer/QRIS"
        case .catalog: return "Barang, pemasok, mutasi stok"
        case .chat: return "Inbox dukungan pelanggan"
        case .settings: return "Metode pembayaran, nomor CS"
        }
    }

    var symbol: String {
        switch self {
        case .bookings: return "calendar.badge.clock"
        case .proposals: return "doc.text.fill"
        case .payments: return "creditcard.fill"
        case .catalog: return "shippingbox.fill"
        case .chat: return "bubble.left.and.bubble.right.fill"
        case .settings: return "gearshape.fill"
        }
    }
}

private struct StaffLoginView: View {
    @EnvironmentObject private var session: SessionStore

    @State private var email = ""
    @State private var password = ""
    @State private var isBusy = false
    @State private var errorMessage: String?

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            if !AppConfig.isConfigured {
                Text("Belum dikonfigurasi: isi AppConfig Supabase — lihat ios/README.md.")
                    .font(RajawaliText.caption)
                    .foregroundStyle(RajawaliColor.warning)
            }
            TextField("Email staf", text: $email)
                .keyboardType(.emailAddress)
                .textContentType(.emailAddress)
                .autocapitalization(.none)
                .disableAutocorrection(true)
                .padding(12)
                .background(RajawaliColor.evergreen, in: RoundedRectangle(cornerRadius: 12))
                .foregroundStyle(RajawaliColor.pale)
            SecureField("Kata sandi", text: $password)
                .textContentType(.password)
                .padding(12)
                .background(RajawaliColor.evergreen, in: RoundedRectangle(cornerRadius: 12))
                .foregroundStyle(RajawaliColor.pale)
            if let errorMessage {
                Text(errorMessage)
                    .font(RajawaliText.caption)
                    .foregroundStyle(RajawaliColor.highlight)
            }
            Button("Masuk") {
                Task { await submitEmail() }
            }
            .buttonStyle(RajawaliPrimaryButtonStyle())
            .disabled(isBusy || email.trimmingCharacters(in: .whitespaces).isEmpty || password.isEmpty)
            Button {
                Task { await submitGoogle() }
            } label: {
                Text("Lanjut dengan Google")
                    .font(RajawaliText.button)
                    .foregroundStyle(RajawaliColor.pale)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 14)
                    .background(RajawaliColor.evergreen, in: RoundedRectangle(cornerRadius: 14))
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.white.opacity(0.12)))
            }
            .disabled(isBusy)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .rajawaliCard()
    }

    private func submitEmail() async {
        isBusy = true
        errorMessage = nil
        defer { isBusy = false }
        do {
            try await session.signIn(email: email, password: password)
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    private func submitGoogle() async {
        isBusy = true
        errorMessage = nil
        defer { isBusy = false }
        do {
            try await session.signInWithGoogle()
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
