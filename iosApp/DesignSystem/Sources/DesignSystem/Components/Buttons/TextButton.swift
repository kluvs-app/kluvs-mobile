import SwiftUI

/// Low-emphasis action with no container (design-system "Ghost / Text" — see
/// design-system/docs/buttons.md), e.g. "Forgot password?" or "Cancel." Copper or grey text,
/// selected via `emphasized`. Mirrors Android's `TextButton`.
public struct TextButton: View {
    let text: String
    let action: () -> Void
    var enabled: Bool
    var emphasized: Bool
    var destructive: Bool

    public init(text: String, action: @escaping () -> Void, enabled: Bool = true, emphasized: Bool = false, destructive: Bool = false) {
        self.text = text
        self.action = action
        self.enabled = enabled
        self.emphasized = emphasized
        self.destructive = destructive
    }

    private var color: Color {
        if !enabled { return KluvsTheme.colors.disabled }
        if destructive { return KluvsTheme.colors.danger }
        return emphasized ? KluvsTheme.colors.accent : KluvsTheme.colors.contentMuted
    }

    public var body: some View {
        Button(action: action) {
            Text(text)
                .kluvsStyle(KluvsTheme.typography.label)
                .foregroundColor(color)
                .padding(.vertical, 8)
                .padding(.horizontal, 12)
                .frame(minHeight: 40)
                .contentShape(TouchTarget())
        }
        .disabled(!enabled)
    }
}

#Preview {
    VStack(spacing: 4) {
        TextButton(text: "Cancel", action: {})
        TextButton(text: "Forgot password?", action: {}, emphasized: true)
        TextButton(text: "Cancel", action: {}, enabled: false)
        TextButton(text: "Delete Account", action: {}, destructive: true)
    }
    .padding()
}
