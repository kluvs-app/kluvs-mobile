import SwiftUI

/// Supporting/secondary action, "muted" emphasis (design-system "Secondary / Outlined", grey
/// variant — see design-system/docs/buttons.md), e.g. "Join this Read" / "Opt out" / "Update"
/// progress. Use `SecondaryButton` for the copper/active variant of this same role. Mirrors
/// Android's `OutlinedButton`.
public struct OutlinedButton: View {
    let text: String
    let action: () -> Void
    var enabled: Bool
    var icon: IconType?
    var fillWidth: Bool

    public init(text: String, action: @escaping () -> Void, enabled: Bool = true, icon: IconType? = nil, fillWidth: Bool = false) {
        self.text = text
        self.action = action
        self.enabled = enabled
        self.icon = icon
        self.fillWidth = fillWidth
    }

    private var contentColor: Color { enabled ? KluvsTheme.colors.contentMuted : KluvsTheme.colors.disabled }

    public var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                if let icon {
                    Icon(type: icon, contentDescription: nil, tint: contentColor)
                        .frame(width: 18, height: 18)
                }
                Text(text)
                    .kluvsStyle(KluvsTheme.typography.label)
                    .foregroundColor(contentColor)
            }
            .padding(.vertical, 8)
            .padding(.horizontal, 24)
            .frame(maxWidth: fillWidth ? .infinity : nil, minHeight: 40)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .strokeBorder(KluvsTheme.colors.divider, lineWidth: 1)
            )
            .contentShape(TouchTarget())
        }
        .disabled(!enabled)
    }
}

#Preview {
    VStack(spacing: 12) {
        OutlinedButton(text: "Join this Read", action: {})
        OutlinedButton(text: "Join this Read", action: {}, enabled: false)
        OutlinedButton(text: "Sign Out", action: {}, icon: .signOut, fillWidth: true)
    }
    .padding()
}
