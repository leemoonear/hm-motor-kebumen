import SwiftUI

struct BookingView: View {
    @EnvironmentObject private var session: SessionStore
    @Binding var preselectedServices: [String]

    @State private var name = ""
    @State private var phone = ""
    @State private var vehicleType = WorkshopCatalog.vehicleTypes[0]
    @State private var brand = ""
    @State private var model = ""
    @State private var plate = ""
    @State private var year = ""
    @State private var complaint = ""
    @State private var date = Date()
    @State private var slot = WorkshopCatalog.bookingSlots[0]

    @State private var isSubmitting = false
    @State private var errorMessage: String?
    @State private var successCode: String?
    @State private var successBookingId: String?

    private var isValid: Bool {
        !name.trimmingCharacters(in: .whitespaces).isEmpty
            && !phone.trimmingCharacters(in: .whitespaces).isEmpty
            && !brand.trimmingCharacters(in: .whitespaces).isEmpty
            && !model.trimmingCharacters(in: .whitespaces).isEmpty
            && !plate.trimmingCharacters(in: .whitespaces).isEmpty
            && !complaint.trimmingCharacters(in: .whitespaces).isEmpty
            && !preselectedServices.isEmpty
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("Booking servis")
                    .font(RajawaliText.title)
                    .foregroundStyle(RajawaliColor.pale)
                Text(session.isSignedIn
                     ? "Booking akan terhubung ke akun Anda."
                     : "Anda bisa booking sebagai tamu, atau masuk dulu agar riwayat tersinkron.")
                    .font(RajawaliText.caption)
                    .foregroundStyle(RajawaliColor.muted)

                if let successCode {
                    confirmation(code: successCode)
                } else if let successBookingId {
                    confirmation(code: successBookingId)
                }

                if let errorMessage {
                    Text(errorMessage)
                        .font(RajawaliText.caption)
                        .foregroundStyle(RajawaliColor.highlight)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .rajawaliCard()
                }

                fieldSection
                servicesSection
                scheduleSection

                Button(isSubmitting ? "Menyimpan booking…" : "Kirim Booking") {
                    Task { await submit() }
                }
                .buttonStyle(RajawaliPrimaryButtonStyle())
                .disabled(!isValid || isSubmitting)
                .opacity(isValid ? 1 : 0.5)
            }
            .padding(16)
        }
        .rajawaliScreenBackground()
    }

    private func confirmation(code: String) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Label("Booking diterima", systemImage: "checkmark.circle.fill")
                .font(RajawaliText.heading)
                .foregroundStyle(RajawaliColor.success)
            Text("Kode/ID booking Anda:")
                .font(RajawaliText.caption)
                .foregroundStyle(RajawaliColor.muted)
            Text(code)
                .font(.system(size: 20, weight: .bold, design: .monospaced))
                .foregroundStyle(RajawaliColor.pale)
                .textSelection(.enabled)
            Text("Status awal: \(WorkshopCatalog.initialStatus). Admin akan mengonfirmasi jadwal dan estimasi.")
                .font(RajawaliText.caption)
                .foregroundStyle(RajawaliColor.muted)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .rajawaliCard()
    }

    private var fieldSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            textField("Nama lengkap", text: $name)
            textField("No. WhatsApp", text: $phone, keyboard: .phonePad)
            Picker("Jenis kendaraan", selection: $vehicleType) {
                ForEach(WorkshopCatalog.vehicleTypes, id: \.self) { type in
                    Text(type).tag(type)
                }
            }
            .pickerStyle(.menu)
            textField("Merk kendaraan", text: $brand)
            textField("Model kendaraan", text: $model)
            textField("Plat nomor", text: $plate)
                .textCase(.uppercase)
            textField("Tahun (opsional)", text: $year, keyboard: .numberPad)
            VStack(alignment: .leading, spacing: 6) {
                Text("Keluhan / kebutuhan servis")
                    .font(RajawaliText.caption)
                    .foregroundStyle(RajawaliColor.muted)
                TextEditor(text: $complaint)
                    .frame(minHeight: 90)
                    .scrollContentBackground(.hidden)
                    .padding(8)
                    .background(RajawaliColor.evergreen, in: RoundedRectangle(cornerRadius: 12))
                    .foregroundStyle(RajawaliColor.pale)
            }
        }
    }

    private var servicesSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("Pilih layanan (bisa lebih dari satu)")
                .font(RajawaliText.caption)
                .foregroundStyle(RajawaliColor.muted)
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 140), spacing: 10)], spacing: 10) {
                ForEach(WorkshopCatalog.services) { service in
                    let selected = preselectedServices.contains(service.title)
                    Button {
                        toggleService(service.title)
                    } label: {
                        HStack(spacing: 6) {
                            if selected {
                                Image(systemName: "checkmark.circle.fill")
                            }
                            Text(service.title)
                                .font(RajawaliText.caption)
                                .multilineTextAlignment(.leading)
                        }
                        .foregroundStyle(selected ? Color.white : RajawaliColor.pale)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(10)
                        .background(
                            RoundedRectangle(cornerRadius: 12, style: .continuous)
                                .fill(selected ? RajawaliColor.accent : RajawaliColor.evergreen)
                        )
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    private var scheduleSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            DatePicker("Tanggal", selection: $date, in: startOfToday..., displayedComponents: .date)
                .colorScheme(.dark)
            Picker("Jam kedatangan", selection: $slot) {
                ForEach(WorkshopCatalog.bookingSlots, id: \.self) { item in
                    Text(item).tag(item)
                }
            }
            .pickerStyle(.segmented)
            Text("Jam yang sudah terisi akan ditolak server — pilih slot lain bila muncul pesan konflik.")
                .font(RajawaliText.caption)
                .foregroundStyle(RajawaliColor.muted)
        }
        .rajawaliCard()
    }

    private var startOfToday: Date {
        Calendar.current.startOfDay(for: Date())
    }

    private func textField(_ title: String, text: Binding<String>, keyboard: UIKeyboardType = .default) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title)
                .font(RajawaliText.caption)
                .foregroundStyle(RajawaliColor.muted)
            TextField(title, text: text)
                .keyboardType(keyboard)
                .autocapitalization(keyboard == .phonePad ? .none : .words)
                .padding(12)
                .background(RajawaliColor.evergreen, in: RoundedRectangle(cornerRadius: 12))
                .foregroundStyle(RajawaliColor.pale)
        }
    }

    private func toggleService(_ title: String) {
        if preselectedServices.contains(title) {
            preselectedServices.removeAll { $0 == title }
        } else {
            preselectedServices.append(title)
        }
    }

    private func submit() async {
        isSubmitting = true
        errorMessage = nil
        successCode = nil
        successBookingId = nil
        defer { isSubmitting = false }

        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "yyyy-MM-dd"

        let bookingID = UUID().uuidString
        let payload = NewBooking(
            id: bookingID,
            name: name.trimmingCharacters(in: .whitespaces),
            phone: phone.trimmingCharacters(in: .whitespaces),
            vehicleType: vehicleType,
            brand: brand.trimmingCharacters(in: .whitespaces),
            model: model.trimmingCharacters(in: .whitespaces),
            plate: plate.trimmingCharacters(in: .whitespaces).uppercased(),
            year: year.trimmingCharacters(in: .whitespaces).isEmpty
                ? nil
                : year.trimmingCharacters(in: .whitespaces),
            service: preselectedServices.joined(separator: ", "),
            complaint: complaint.trimmingCharacters(in: .whitespaces),
            customerId: session.userID,
            date: formatter.string(from: date),
            time: "\(slot):00",
            status: WorkshopCatalog.initialStatus
        )

        do {
            let saved = try await SupabaseService.shared.createBooking(payload)
            if let code = saved.bookingCode {
                successCode = code
            } else {
                do {
                    if let code = try await SupabaseService.shared.bookingCode(forBookingId: bookingID) {
                        successCode = code
                    } else {
                        successBookingId = bookingID
                    }
                } catch {
                    successBookingId = bookingID
                }
            }
        } catch {
            errorMessage = "Booking belum berhasil disimpan: \(error.localizedDescription)"
        }
    }
}
