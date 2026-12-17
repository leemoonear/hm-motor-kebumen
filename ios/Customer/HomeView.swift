import SwiftUI

struct HomeView: View {
    var onBookService: (String) -> Void
    var onOpenServices: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                hero
                quickActions
                servicesPreview
                infoCard
            }
            .padding(16)
        }
        .rajawaliScreenBackground()
    }

    private var hero: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("BENGKEL PROFESIONAL · KEBUMEN")
                .font(RajawaliText.eyebrow)
                .foregroundStyle(RajawaliColor.orange)
            Text("Lebih dari sekedar bengkel.\nPartner perjalanan Anda.")
                .font(RajawaliText.title)
                .foregroundStyle(RajawaliColor.pale)
            Text("Perawatan presisi untuk mobil, truk, bus, dan armada niaga. Diagnosa jujur, teknisi berpengalaman, dan pengerjaan yang bisa Anda percaya.")
                .font(RajawaliText.body)
                .foregroundStyle(RajawaliColor.muted)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(20)
        .background(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [RajawaliColor.accent.opacity(0.9), RajawaliColor.abyss],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
        )
    }

    private var quickActions: some View {
        HStack(spacing: 12) {
            Button("Booking Servis") { onBookService(WorkshopCatalog.services[0].title) }
                .buttonStyle(RajawaliPrimaryButtonStyle())
            Button("Lihat Layanan") { onOpenServices() }
                .buttonStyle(RajawaliPrimaryButtonStyle(background: RajawaliColor.evergreen))
        }
    }

    private var servicesPreview: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Layanan unggulan")
                .font(RajawaliText.heading)
                .foregroundStyle(RajawaliColor.pale)
            ForEach(WorkshopCatalog.services.prefix(3)) { service in
                Button {
                    onBookService(service.title)
                } label: {
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Text(service.title)
                                .font(.system(size: 17, weight: .semibold, design: .rounded))
                                .foregroundStyle(RajawaliColor.pale)
                            Spacer()
                            Text(service.note)
                                .font(RajawaliText.caption)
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
    }

    private var infoCard: some View {
        VStack(alignment: .leading, spacing: 8) {
            Label("Jl. Kusuma No. 79, Kebumen", systemImage: "mappin.and.ellipse")
            Label("Booking menentukan tanggal & jam kedatangan Anda", systemImage: "calendar")
            Label("Estimasi biaya dikonfirmasi admin sebelum pengerjaan", systemImage: "checklist")
        }
        .font(RajawaliText.caption)
        .foregroundStyle(RajawaliColor.muted)
        .frame(maxWidth: .infinity, alignment: .leading)
        .rajawaliCard()
    }
}
