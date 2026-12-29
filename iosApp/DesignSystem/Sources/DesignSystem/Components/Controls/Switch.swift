import SwiftUI

// design-system tokens.json § component.switch
private let trackWidth: CGFloat = 48
private let trackHeight: CGFloat = 28
private let thumbSize: CGFloat = 22
private let thumbInset: CGFloat = 3
private let touchTarget: CGFloat = 48

// design-system tokens.json § motion.duration.base and motion.easing.default
private let switchAnimation = Animation.timingCurve(0.2, 0.8, 0.2, 1, duration: 0.18)

/// On/off switch for a setting (design-system/docs/switch.md), drawn to the spec instead of the
/// system `Toggle` so it matches Android and web. A pill track with a round thumb that sits left
/// when off and right when on. Never copper: the on state is carried by the thumb's position and
/// the inverse-colored track. A disabled switch still shows its value.
///
/// Use it inside a `SwitchRow`, which makes the whole row the tap target and gives it its label.
/// Mirrors Android's `Switch`.
public struct Switch: View {
    let checked: Bool
    var enabled: Bool

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    public init(checked: Bool, enabled: Bool = true) {
        self.checked = checked
        self.enabled = enabled
    }

    private var trackColor: Color {
        switch (checked, enabled) {
        case (true, true): KluvsTheme.colors.labelVariant
        case (true, false): KluvsTheme.colors.disabled
        default: KluvsTheme.colors.divider
        }
    }

    private var thumbColor: Color {
        switch (checked, enabled) {
        case (true, true): KluvsTheme.colors.background
        case (true, false): KluvsTheme.colors.divider
        case (false, true): KluvsTheme.colors.contentMuted
        case (false, false): KluvsTheme.colors.disabled
        }
    }

    public var body: some View {
        Capsule()
            .fill(trackColor)
            .frame(width: trackWidth, height: trackHeight)
            .overlay(alignment: checked ? .trailing : .leading) {
                Circle()
                    .fill(thumbColor)
                    .frame(width: thumbSize, height: thumbSize)
                    .padding(thumbInset)
            }
            .animation(reduceMotion ? nil : switchAnimation, value: checked)
    }
}

/// A `Switch` in its row (design-system/docs/switch.md § Row): the `label` on the left with
/// optional `supportingText` under it, the switch trailing. Tapping anywhere on the row toggles
/// it. Mirrors Android's `SwitchRow`.
public struct SwitchRow: View {
    let label: String
    @Binding var checked: Bool
    var supportingText: String?
    var enabled: Bool

    public init(label: String, checked: Binding<Bool>, supportingText: String? = nil, enabled: Bool = true) {
        self.label = label
        self._checked = checked
        self.supportingText = supportingText
        self.enabled = enabled
    }

    public var body: some View {
        Button(action: { checked.toggle() }) {
            HStack(spacing: 16) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(label)
                        .kluvsStyle(KluvsTheme.typography.label)
                        .foregroundColor(enabled ? KluvsTheme.colors.content : KluvsTheme.colors.disabled)
                    if let supportingText {
                        Text(supportingText)
                            .kluvsStyle(KluvsTheme.typography.caption)
                            .foregroundColor(enabled ? KluvsTheme.colors.contentMuted : KluvsTheme.colors.disabled)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                Switch(checked: checked, enabled: enabled)
                    .frame(width: touchTarget, height: touchTarget)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
        .accessibilityValue(String.ds(checked ? "ds_switch_on" : "ds_switch_off"))
        .accessibilityAddTraits(.isToggle)
    }
}

#Preview {
    StatefulSwitchPreview()
}

private struct StatefulSwitchPreview: View {
    @State private var spoilers = false

    var body: some View {
        VStack(spacing: 8) {
            SwitchRow(label: "Contains spoilers", checked: $spoilers, supportingText: "Hidden until each reader taps to reveal")
            SwitchRow(label: "Disabled off", checked: .constant(false), enabled: false)
            SwitchRow(label: "Disabled on", checked: .constant(true), enabled: false)
        }
        .padding()
        .background(KluvsTheme.colors.bar)
    }
}
