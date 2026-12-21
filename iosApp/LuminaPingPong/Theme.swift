import SwiftUI

enum LuminaTheme {
    static let primary = Color(red: 0.239, green: 1.0, blue: 0.690)
    static let onPrimary = Color(red: 0.0, green: 0.220, blue: 0.133)
    static let primaryContainer = Color(red: 0.0, green: 0.322, blue: 0.212)
    static let onPrimaryContainer = Color(red: 0.722, green: 1.0, blue: 0.851)
    static let secondary = Color(red: 0.478, green: 0.843, blue: 1.0)
    static let onSecondary = Color(red: 0.0, green: 0.204, blue: 0.290)
    static let tertiary = Color(red: 1.0, green: 0.702, blue: 0.690)
    static let tertiaryContainer = Color(red: 0.549, green: 0.114, blue: 0.133)
    static let onTertiaryContainer = Color(red: 1.0, green: 0.855, blue: 0.843)
    static let background = Color(red: 0.051, green: 0.051, blue: 0.051)
    static let onBackground = Color(red: 0.910, green: 0.902, blue: 0.918)
    static let surface = Color(red: 0.071, green: 0.071, blue: 0.071)
    static let surfaceContainer = Color(red: 0.110, green: 0.110, blue: 0.118)
    static let surfaceContainerHigh = Color(red: 0.149, green: 0.149, blue: 0.157)
    static let onSurface = Color(red: 0.910, green: 0.902, blue: 0.918)
    static let onSurfaceVariant = Color(red: 0.769, green: 0.776, blue: 0.816)
    static let outlineVariant = Color(red: 0.267, green: 0.278, blue: 0.306)
    static let error = Color(red: 1.0, green: 0.706, blue: 0.671)
}

struct GlassBackground: ViewModifier {
    var cornerRadius: CGFloat = 20
    var interactive: Bool = false

    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            if interactive {
                content.glassEffect(.regular.interactive(), in: .rect(cornerRadius: cornerRadius))
            } else {
                content.glassEffect(.regular, in: .rect(cornerRadius: cornerRadius))
            }
        } else {
            content
                .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
        }
    }
}

extension View {
    func luminaGlass(cornerRadius: CGFloat = 20, interactive: Bool = false) -> some View {
        modifier(GlassBackground(cornerRadius: cornerRadius, interactive: interactive))
    }
}

struct LuminaPrimaryButtonStyle: ButtonStyle {
    var fill: Color = LuminaTheme.secondary
    var foreground: Color = LuminaTheme.onSecondary

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .foregroundStyle(foreground)
            .frame(maxWidth: .infinity)
            .frame(minHeight: 52)
            .background(fill.opacity(configuration.isPressed ? 0.82 : 1), in: Capsule())
    }
}

struct LuminaTonalButtonStyle: ButtonStyle {
    var fill: Color = LuminaTheme.surfaceContainerHigh
    var foreground: Color = LuminaTheme.onSurface

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .foregroundStyle(foreground)
            .frame(maxWidth: .infinity)
            .frame(minHeight: 48)
            .background(fill.opacity(configuration.isPressed ? 0.82 : 1), in: Capsule())
    }
}
