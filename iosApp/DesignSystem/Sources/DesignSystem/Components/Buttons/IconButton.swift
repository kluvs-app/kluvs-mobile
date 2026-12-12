import SwiftUI

/// A tappable icon — nothing more, no container/border/background, unlike the rest of the
/// button family. Mirrors Android's `IconButton`.
///
/// 24 icon in a 48 tap target (tokens.json § component.button.icon).
public struct IconButton: View {
    let type: IconType
    let contentDescription: String?
    let action: () -> Void
    var enabled: Bool
    var tint: Color?
    var iconSize: CGFloat

    public init(
        type: IconType,
        contentDescription: String?,
        action: @escaping () -> Void,
        enabled: Bool = true,
        tint: Color? = nil,
        iconSize: CGFloat = 24
    ) {
        self.type = type
        self.contentDescription = contentDescription
        self.action = action
        self.enabled = enabled
        self.tint = tint
        self.iconSize = iconSize
    }

    public var body: some View {
        Button(action: action) {
            Icon(type: type, contentDescription: contentDescription, tint: enabled ? tint : KluvsTheme.colors.disabled)
                .frame(width: iconSize, height: iconSize)
                .frame(minWidth: TouchTarget.size, minHeight: TouchTarget.size)
                .contentShape(Rectangle())
        }
        .disabled(!enabled)
    }
}

#Preview {
    HStack(spacing: 8) {
        IconButton(type: .back, contentDescription: "Back", action: {})
        IconButton(type: .more, contentDescription: "More options", action: {})
        IconButton(type: .more, contentDescription: "More options", action: {}, enabled: false)
    }
    .padding()
}
