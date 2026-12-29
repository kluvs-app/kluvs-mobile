import SwiftUI

/// Hollow tri-state RSVP option — decoupled from the app's `AttendanceStatus` domain type.
/// Mirrors Android's `AttendanceOption`.
public enum AttendanceOption: CaseIterable {
    case yes, maybe, no
}

private let segments: [AttendanceOption] = [.yes, .maybe, .no]

/// RSVP control for a single discussion — mirrors Android's `AttendanceControl`. A 3-segment
/// icon pill (yes, maybe, no), tinted by status (design-system/docs/buttons.md § Segmented Control,
/// status-icon variant). No segment active means not answered.
///
/// Hollow — takes a plain `AttendanceOption` instead of the app's `AttendanceStatus` domain type;
/// callers translate at the call site via small private extensions.
///
/// - Parameters:
///   - selected: the signed-in member's current RSVP, or `nil` if they haven't responded.
public struct AttendanceControl: View {
    let selected: AttendanceOption?
    let disabled: Bool
    let onSelect: (AttendanceOption) -> Void

    public init(
        selected: AttendanceOption?,
        disabled: Bool,
        onSelect: @escaping (AttendanceOption) -> Void
    ) {
        self.selected = selected
        self.disabled = disabled
        self.onSelect = onSelect
    }

    public var body: some View {
        HStack(spacing: 0) {
            ForEach(Array(segments.enumerated()), id: \.offset) { index, option in
                AttendanceSegment(
                    option: option,
                    isSelected: selected == option,
                    disabled: disabled,
                    isFirst: index == 0,
                    onTap: { onSelect(option) }
                )
            }
        }
        .clipShape(Capsule())
        .overlay(Capsule().strokeBorder(KluvsTheme.colors.divider, lineWidth: 1))
    }
}

private struct AttendanceSegment: View {
    let option: AttendanceOption
    let isSelected: Bool
    let disabled: Bool
    let isFirst: Bool
    let onTap: () -> Void

    private var background: Color {
        if disabled { return isSelected ? KluvsTheme.colors.divider : KluvsTheme.colors.card }
        return switch (isSelected, option) {
        case (true, .yes): KluvsTheme.colors.successSubtle
        case (true, .no): KluvsTheme.colors.dangerSubtle
        case (true, _): KluvsTheme.colors.cardAlt
        default: KluvsTheme.colors.card
        }
    }

    private var tint: Color {
        if disabled { return KluvsTheme.colors.disabled }
        return switch (isSelected, option) {
        case (true, .yes): KluvsTheme.colors.success
        case (true, .no): KluvsTheme.colors.danger
        case (true, _): KluvsTheme.colors.content
        default: KluvsTheme.colors.contentMuted
        }
    }

    private var iconType: IconType {
        switch option {
        case .yes: .check
        case .maybe: .help
        case .no: .close
        }
    }

    private var accessibilityDescription: String {
        switch option {
        case .yes: .ds("ds_attendance_rsvp_yes")
        case .maybe: .ds("ds_attendance_rsvp_maybe")
        case .no: .ds("ds_attendance_rsvp_no")
        }
    }

    var body: some View {
        Button(action: onTap) {
            Icon(type: iconType, contentDescription: accessibilityDescription, tint: tint)
                .frame(width: 13, height: 13)
                .frame(width: 28, height: 28)
                .background(background)
                .overlay(alignment: .leading) {
                    if !isFirst {
                        Rectangle().fill(KluvsTheme.colors.divider).frame(width: 1)
                    }
                }
                .contentShape(TouchTarget(axes: .vertical))
        }
        .disabled(disabled)
    }
}

#Preview {
    struct Interactive: View {
        @State private var selected: AttendanceOption? = .yes
        var body: some View {
            VStack(spacing: 12) {
                AttendanceControl(selected: selected, disabled: false, onSelect: { selected = selected == $0 ? nil : $0 })
                AttendanceControl(selected: .no, disabled: true, onSelect: { _ in })
            }
            .padding()
        }
    }
    return Interactive()
}
