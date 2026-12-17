import SwiftUI

struct AccountView: View {
    @EnvironmentObject private var session: SessionStore

    @State private var mode: AccountMode = .login
    @State private var email = ""
    @State private var password = ""
    @State private var isBusy = false
    @State private var errorMessage: String?
    @State private var infoMessage: String?

    private enum AccountMode: String, CaseIterable {
        case login = "Masuk"
        case signup = "Daftar"
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("Akun")
                    .font(RajawaliText.title)
                    .foregroundStyle(RajawaliColor.pale)

                if !AppConfig.isConfigured {
                    Text("Aplikasi belum dikonfigurasi: isi AppConfig (URL & publishable key Supabase) — lihat ios/README.md.")
                        .font(RajawaliText.caption)
                        .foregroundStyle(RajawaliColor.warning)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .rajawaliCard()
                }

                if session.isSignedIn {
                    signedInCard
                } else {
                    signInCard
                }
            }
            .padding(16)
        }
        .rajawaliScreenBackground()
    }

    private var signedInCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 12) {
                Text(initial)
                    .font(.system(size: 22, weight: .bold, design: .rounded))
                    .foregroundStyle(.white)
                    .frame(width: 52, height: 52)
                    .background(Circle().fill(RajawaliColor.accent))
                VStack(alignment: .leading, spacing: 2) {
                    Text(session.email ?? "Akun pelanggan")
                        .font(RajawaliText.body)
                        .foregroundStyle(RajawaliColor.pale)
                    if let userID = session.userID {
                        Text(userID)
                            .font(.system(size: 11, design: .monospaced))
                            .foregroundStyle(RajawaliColor.muted)
                            .lineLimit(1)
                    }
                }
            }
            Text("Booking yang Anda buat akan terhubung ke akun ini dan muncul di tab Riwayat.")
                .font(RajawaliText.caption)
                .foregroundStyle(RajawaliColor.muted)
            Text("Penghapusan akun (Edge Function account-deletion, setara Android/web) menyusul pada fase akun lanjutan — lihat ios/README.md.")
                .font(RajawaliText.caption)
                .foregroundStyle(RajawaliColor.muted)
            Button("Keluar") {
                Task {
                    isBusy = true
                    defer { isBusy = false }
                    try? await session.signOut()
                }
            }
            .buttonStyle(RajawaliPrimaryButtonStyle(background: RajawaliColor.evergreen))
            .disabled(isBusy)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .rajawaliCard()
    }

    private var initial: String {
        let mail = session.email ?? ""
        return mail.prefix(1).uppercased().isEmpty ? "R" : mail.prefix(1).uppercased()
    }

    private var signInCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Picker("Mode", selection: $mode) {
                ForEach(AccountMode.allCases, id: \.self) { item in
                    Text(item.rawValue).tag(item)
                }
            }
            .pickerStyle(.segmented)

            TextField("Email", text: $email)
                .keyboardType(.emailAddress)
                .textContentType(.emailAddress)
                .autocapitalization(.none)
                .disableAutocorrection(true)
                .padding(12)
                .background(RajawaliColor.evergreen, in: RoundedRectangle(cornerRadius: 12))
                .foregroundStyle(RajawaliColor.pale)

            SecureField("Kata sandi", text: $password)
                .textContentType(mode == .login ? .password : .newPassword)
                .padding(12)
                .background(RajawaliColor.evergreen, in: RoundedRectangle(cornerRadius: 12))
                .foregroundStyle(RajawaliColor.pale)

            if let errorMessage {
                Text(errorMessage)
                    .font(RajawaliText.caption)
                    .foregroundStyle(RajawaliColor.highlight)
            }
            if let infoMessage {
                Text(infoMessage)
                    .font(RajawaliText.caption)
                    .foregroundStyle(RajawaliColor.success)
            }

            Button(mode == .login ? "Masuk" : "Buat akun") {
                Task { await submitEmailAuth() }
            }
            .buttonStyle(RajawaliPrimaryButtonStyle())
            .disabled(isBusy || email.trimmingCharacters(in: .whitespaces).isEmpty || password.isEmpty)

            Button {
                Task { await submitGoogle() }
            } label: {
                HStack(spacing: 10) {
                    Text("G").font(.system(size: 18, weight: .bold, design: .rounded))
                    Text("Lanjut dengan Google")
                }
                .font(RajawaliText.button)
                .foregroundStyle(RajawaliColor.pale)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 14)
                .background(RajawaliColor.evergreen, in: RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.white.opacity(0.12)))
            }
            .disabled(isBusy)

            Text("Akun pelanggan memakai email/kata sandi atau Google. Booking tamu tetap tersedia tanpa akun.")
                .font(RajawaliText.caption)
                .foregroundStyle(RajawaliColor.muted)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .rajawaliCard()
    }

    private func submitEmailAuth() async {
        isBusy = true
        errorMessage = nil
        infoMessage = nil
        defer { isBusy = false }
        do {
            switch mode {
            case .login:
                try await session.signIn(email: email, password: password)
            case .signup:
                try await session.signUp(email: email, password: password)
                infoMessage = "Akun dibuat. Bila verifikasi email aktif, cek kotak masuk lalu masuk."
            }
            password = ""
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    private func submitGoogle() async {
        isBusy = true
        errorMessage = nil
        infoMessage = nil
        defer { isBusy = false }
        do {
            try await session.signInWithGoogle()
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
