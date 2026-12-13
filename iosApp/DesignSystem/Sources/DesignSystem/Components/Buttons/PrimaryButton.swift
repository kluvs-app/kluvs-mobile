import SwiftUI

/// The single most important action on a screen (design-system "Primary", see
/// design-system/docs/buttons.md). Copper fill, white text, 12pt radius. Mirrors Android's
/// `PrimaryButton`.
///
/// Deliberately does not override the icon/text color per-caller: `KluvsTheme.colors.onAccent`
/// (white) already has correct, DS-canonical contrast against the copper fill in both themes.
///
/// Disabled keeps the shape and size and drops to the `divider` fill and `disabled` text, with no
/// transparency (docs/buttons.md § Disabled).
public struct PrimaryButton: View {
    let text: String
    let action: () -> Void
    var enabled: Bool
    var icon: IconType?
    /// Stretches the button to the width offered by its container, the way Compose callers get
    /// with `Modifier.fillMaxWidth()`. Opt-in because the background/border is drawn around the
    /// label: an outer `.frame(maxWidth: .infinity)` widens only the tap target, leaving the
    /// visible pill content-sized. Default false, so existing inline buttons are unaffected.
    var fillWidth: Bool

    public init(
        text: String,
        action: @escaping () -> Void,
        enabled: Bool = true,
        icon: IconType? = nil,
        fillWidth: Bool = false
    ) {
        self.text = text
        self.action = action
        self.enabled = enabled
        self.icon = icon
        self.fillWidth = fillWidth
    }

    private var containerColor: Color {
        enabled ? KluvsTheme.colors.accent : KluvsTheme.colors.divider
    }

    private var contentColor: Color {
        enabled ? KluvsTheme.colors.onAccent : KluvsTheme.colors.disabled
    }

    public var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                if let icon {
                    Icon(type: icon, contentDescription: nil, tint: contentColor)
                        .frame(width: 18, height: 18)
                }
                Text(text).kluvsStyle(KluvsTheme.typography.label)
            }
            .foregroundColor(contentColor)
            .padding(.vertical, 8)
            .padding(.horizontal, 24)
            .frame(maxWidth: fillWidth ? .infinity : nil, minHeight: 40)
            .background(containerColor)
            .clipShape(RoundedRectangle(cornerRadius: 12))
            .contentShape(TouchTarget())
        }
        .disabled(!enabled)
    }
}

#Preview {
    VStack(spacing: 12) {
        PrimaryButton(text: "Continue", action: {})
        PrimaryButton(text: "Create Session", action: {}, icon: .add)
        PrimaryButton(text: "Continue", action: {}, enabled: false)
        PrimaryButton(text: "Full Width", action: {}, fillWidth: true)
    }
    .padding()
}
