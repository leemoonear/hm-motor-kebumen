import SwiftUI

enum CustomerTab: Int {
    case home, services, booking, history, account
}

struct RootView: View {
    @State private var selectedTab: CustomerTab = .home
    @State private var preselectedServices: [String] = []

    var body: some View {
        TabView(selection: $selectedTab) {
            HomeView(onBookService: openBooking, onOpenServices: { selectedTab = .services })
                .tabItem { Label("Beranda", systemImage: "house.fill") }
                .tag(CustomerTab.home)

            ServicesView(onBookService: openBooking)
                .tabItem { Label("Layanan", systemImage: "wrench.and.screwdriver.fill") }
                .tag(CustomerTab.services)

            BookingView(preselectedServices: $preselectedServices)
                .tabItem { Label("Booking", systemImage: "calendar.badge.plus") }
                .tag(CustomerTab.booking)

            HistoryView()
                .tabItem { Label("Riwayat", systemImage: "clock.arrow.circlepath") }
                .tag(CustomerTab.history)

            AccountView()
                .tabItem { Label("Akun", systemImage: "person.crop.circle.fill") }
                .tag(CustomerTab.account)
        }
        .tint(RajawaliColor.accent)
    }

    private func openBooking(serviceTitle: String) {
        if !preselectedServices.contains(serviceTitle) {
            preselectedServices.append(serviceTitle)
        }
        selectedTab = .booking
    }
}
