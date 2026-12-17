import SwiftUI

struct ServicesView: View {
    var onBookService: (String) -> Void
    @State private var query = ""

    private var filtered: [WorkshopService] {
        let trimmed = query.trimmingCharacters(in: .whitespaces)
        guard !trimmed.isEmpty else { return WorkshopCatalog.services }
        return WorkshopCatalog.services.filter {
            $0.title.localizedCaseInsensitiveContains(trimmed)
                || $0.description.localizedCaseInsensitiveContains(trimmed)
        }
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 12) {
                    ForEach(filtered) { service in
                        NavigationLink(value: service) {
                            VStack(alignment: .leading, spacing: 6) {
                                HStack {
                                    Text(service.title)
                                        .font(.system(size: 17, weight: .semibold, design: .rounded))
                                        .foregroundStyle(RajawaliColor.pale)
                                    Spacer()
                                    Text(service.note)
                                        .font(RajawaliText.caption)
                                        .padding(.horizontal, 8)
                                        .padding(.vertical, 3)
                                        .background(Capsule().fill(RajawaliColor.orange.opacity(0.18)))
                                        .foregroundStyle(RajawaliColor.orange)
                                }
                                Text(service.description)
                                    .font(RajawaliText.caption)
                                    .foregroundStyle(RajawaliColor.muted)
                                    .multilineTextAlignment(.leading)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .rajawaliCard()
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(16)
            }
            .scrollContentBackground(.hidden)
            .rajawaliScreenBackground()
            .searchable(text: $query, prompt: "Cari layanan")
            .navigationTitle("Layanan")
            .navigationDestination(for: WorkshopService.self) { service in
                ServiceDetailView(service: service, onBook: onBookService)
            }
        }
    }
}

private struct ServiceDetailView: View {
    let service: WorkshopService
    var onBook: (String) -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text(service.title)
                    .font(RajawaliText.title)
                    .foregroundStyle(RajawaliColor.pale)
                Text(service.note)
                    .font(RajawaliText.eyebrow)
                    .foregroundStyle(RajawaliColor.orange)
                Text(service.description)
                    .font(RajawaliText.body)
                    .foregroundStyle(RajawaliColor.muted)
                Text("Rincian gejala, manfaat, dan prosedur lengkap mengikuti katalog web/Android (src/lib/services.ts) — fase berikutnya, lihat ios/README.md.")
                    .font(RajawaliText.caption)
                    .foregroundStyle(RajawaliColor.muted)
                Button("Booking layanan ini") { onBook(service.title) }
                    .buttonStyle(RajawaliPrimaryButtonStyle())
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(16)
        }
        .rajawaliScreenBackground()
        .navigationBarTitleDisplayMode(.inline)
    }
}
