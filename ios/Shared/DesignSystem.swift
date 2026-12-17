import SwiftUI

// MARK: - Colors (mirrors Android RajawaliMotorDesignSystem dark palette)

extension Color {
    init(hex: UInt32, alpha: Double = 1) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255,
            opacity: alpha
        )
    }
}

enum RajawaliColor {
    static let abyss = Color(hex: 0x000000)
    static let forest = Color(hex: 0x141414)
    static let evergreen = Color(hex: 0x1C1C1C)
    static let pale = Color(hex: 0xFFFFFF)
    static let accent = Color(hex: 0xE00027)
    static let highlight = Color(hex: 0xFF3355)
    static let muted = Color(hex: 0xA3A3A3)
    static let orange = Color(hex: 0xF26B1D)
    static let success = Color(hex: 0x2FBF71)
    static let warning = Color(hex: 0xF5B544)
}

// MARK: - Surfaces & text styles

struct RajawaliCardModifier: ViewModifier {
    func body(content: Content) -> some View {
        content
            .padding(16)
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(RajawaliColor.evergreen)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .stroke(Color.white.opacity(0.08), lineWidth: 1)
            )
    }
}

extension View {
    func rajawaliCard() -> some View {
        modifier(RajawaliCardModifier())
    }

    func rajawaliScreenBackground() -> some View {
        background(RajawaliColor.abyss.ignoresSafeArea())
    }
}

enum RajawaliText {
    static let eyebrow: Font = .system(size: 12, weight: .semibold, design: .rounded)
    static let title: Font = .system(size: 28, weight: .bold, design: .rounded)
    static let heading: Font = .system(size: 20, weight: .bold, design: .rounded)
    static let body: Font = .system(size: 16, weight: .regular)
    static let caption: Font = .system(size: 13, weight: .regular)
    static let button: Font = .system(size: 16, weight: .semibold, design: .rounded)
}

struct RajawaliPrimaryButtonStyle: ButtonStyle {
    var background: Color = RajawaliColor.accent

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(RajawaliText.button)
            .foregroundStyle(Color.white)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 14)
            .background(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(background)
                    .opacity(configuration.isPressed ? 0.8 : 1)
            )
    }
}

extension ButtonStyle where Self == RajawaliPrimaryButtonStyle {
    static var rajawaliPrimary: RajawaliPrimaryButtonStyle { RajawaliPrimaryButtonStyle() }
}
