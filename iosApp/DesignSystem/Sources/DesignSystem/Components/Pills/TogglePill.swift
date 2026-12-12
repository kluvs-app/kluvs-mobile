import SwiftUI

/// On/off pill (design-system "Pill" family, docs/buttons.md § Pills) — binary checked/unchecked,
/// not a multi-option selector, so unlike `ToggleControl<T>` there's no generic option list here.
/// Two forms, as on Android:
/// - Icon-only (e.g. a like/favorite button): a 36 circle, copper border/tint when `checked`,
///   grey otherwise.
/// - Labelled (e.g. "I'm ready" / "Ready" on a Board): grey border and label when off; copper
///   border, a leading check and its on label when on. It's as wide as its widest state, so it
///   never changes width when it switches. A disabled labelled pill keeps its value, in grey.
///
/// Mirrors Android's `TogglePill` overloads.
public struct TogglePill: View {
    private enum Form {
        case icon(checked: IconType, unchecked: IconType, contentDescription: String?)
        case labelled(label: String, checkedLabel: String)
    }

    let checked: Bool
    let onToggle: () -> Void
    private let form: Form
    var enabled: Bool

    public init(
        checked: Bool,
        onToggle: @escaping () -> Void,
        iconChecked: IconType,
        iconUnchecked: IconType,
        contentDescription: String?,
        enabled: Bool = true
    ) {
        self.checked = checked
        self.onToggle = onToggle
        self.form = .icon(checked: iconChecked, unchecked: iconUnchecked, contentDescription: contentDescription)
        self.enabled = enabled
    }

    public init(
        checked: Bool,
        onToggle: @escaping () -> Void,
        label: String,
        checkedLabel: String,
        enabled: Bool = true
    ) {
        self.checked = checked
        self.onToggle = onToggle
        self.form = .labelled(label: label, checkedLabel: checkedLabel)
        self.enabled = enabled
    }

    public var body: some View {
        switch form {
        case let .icon(iconChecked, iconUnchecked, contentDescription):
            iconPill(iconChecked: iconChecked, iconUnchecked: iconUnchecked, contentDescription: contentDescription)
        case let .labelled(label, checkedLabel):
            labelledPill(label: label, checkedLabel: checkedLabel)
        }
    }

    private func iconPill(iconChecked: IconType, iconUnchecked: IconType, contentDescription: String?) -> some View {
        let tint: Color = !enabled ? KluvsTheme.colors.disabled : (checked ? KluvsTheme.colors.accent : KluvsTheme.colors.contentMuted)
        let borderColor = enabled && checked ? KluvsTheme.colors.accent : KluvsTheme.colors.divider
        return Button(action: onToggle) {
            Icon(type: checked ? iconChecked : iconUnchecked, contentDescription: contentDescription, tint: tint)
                .frame(width: 16, height: 16)
                .frame(width: 36, height: 36)
                .overlay(Circle().strokeBorder(borderColor, lineWidth: 1))
                .contentShape(TouchTarget()) // component.toggle-pill.touch-target
        }
        .disabled(!enabled)
    }

    private func labelledPill(label: String, checkedLabel: String) -> some View {
        let tint: Color = !enabled ? KluvsTheme.colors.disabled : (checked ? KluvsTheme.colors.accent : KluvsTheme.colors.contentMuted)
        let borderColor = enabled && checked ? KluvsTheme.colors.accent : KluvsTheme.colors.divider
        return Button(action: onToggle) {
            // Both states laid out in the same place, the inactive one invisible, so the width never changes
            ZStack {
                Text(label).pillLabelStyle()
                    .padding(.horizontal, 16)
                    .opacity(checked ? 0 : 1)
                HStack(spacing: 6) {
                    Icon(type: .check, contentDescription: nil, tint: tint)
                        .frame(width: 16, height: 16)
                    Text(checkedLabel).pillLabelStyle()
                }
                .padding(.leading, 12)
                .padding(.trailing, 16)
                .opacity(checked ? 1 : 0)
            }
            .foregroundColor(tint)
            .frame(minHeight: 32) // component.button.pill.height
            .overlay(Capsule().strokeBorder(borderColor, lineWidth: 1))
            .frame(minHeight: 48) // component.button.pill.touch-target
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityLabel(checked ? checkedLabel : label)
        .accessibilityValue(checked ? "On" : "Off")
        .accessibilityAddTraits(.isToggle)
    }
}

extension Text {
    /// component.button.pill.font-*: 12, medium, +0.04em. Shared by both pills.
    func pillLabelStyle() -> Text {
        font(KluvsTheme.typography.finePrint.font.weight(.medium)).tracking(0.48)
    }
}

#Preview {
    HStack(spacing: 12) {
        TogglePill(checked: false, onToggle: {}, iconChecked: .like, iconUnchecked: .likeOutlined, contentDescription: "Like")
        TogglePill(checked: true, onToggle: {}, iconChecked: .like, iconUnchecked: .likeOutlined, contentDescription: "Like", enabled: false)
    }
    .padding()
}

#Preview("Labelled") {
    StatefulLabelledTogglePillPreview()
}

private struct StatefulLabelledTogglePillPreview: View {
    @State private var ready = false

    var body: some View {
        HStack(spacing: 12) {
            TogglePill(checked: ready, onToggle: { ready.toggle() }, label: "I'm ready", checkedLabel: "Ready")
            TogglePill(checked: true, onToggle: { ready.toggle() }, label: "I'm ready", checkedLabel: "Ready", enabled: false)
        }
        .padding()
    }
}
