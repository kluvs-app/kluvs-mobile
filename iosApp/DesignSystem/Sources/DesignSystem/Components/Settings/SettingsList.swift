import SwiftUI

// The settings list (design-system/docs/settings-list.md): titled groups of rows on a card,
// with hairline dividers between rows. Mirrors Android's `SettingsList.kt`.

private enum Metrics {
    static let headingGap: CGFloat = 8
    static let noteGap: CGFloat = 8
    static let textInset: CGFloat = 4
    static let rowMinHeight: CGFloat = 52
    static let rowPaddingH: CGFloat = 16
    static let rowPaddingV: CGFloat = 10
    static let rowGap: CGFloat = 12
    static let leadingSize: CGFloat = 20
    static let dividerInset: CGFloat = 16
    static let chevronSize: CGFloat = 18
    static let externalSize: CGFloat = 16
    static let noticePadding: CGFloat = 16
    static let noticeIconSize: CGFloat = 20
    static let cornerRadius: CGFloat = 12
}

/// What a `SettingsRow` shows at its trailing edge.
public enum SettingsTrailing: Equatable {
    case none
    case chevron
    case externalLink
    /// A short current value, followed by a chevron
    case value(String)
}

/// A titled group of rows on one card. Rows are separated by inset dividers.
/// iOS 18 for `Group(subviews:)`, which finds the rows to divide; the app targets 18.2.
@available(iOS 18.0, *)
public struct SettingsGroup<Content: View>: View {
    let heading: String?
    let note: String?
    let content: Content

    public init(heading: String? = nil, note: String? = nil, @ViewBuilder content: () -> Content) {
        self.heading = heading
        self.note = note
        self.content = content()
    }

    public var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if let heading {
                Text(heading.uppercased())
                    .kluvsStyle(KluvsTheme.typography.eyebrow)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                    .accessibilityAddTraits(.isHeader)
                    .padding(.horizontal, Metrics.textInset)
                    .padding(.bottom, Metrics.headingGap)
            }
            VStack(spacing: 0) {
                Group(subviews: content) { rows in
                    ForEach(Array(rows.enumerated()), id: \.element.id) { index, row in
                        if index > 0 {
                            Rectangle()
                                .fill(KluvsTheme.colors.divider)
                                .frame(height: 1)
                                .padding(.leading, Metrics.dividerInset)
                        }
                        row
                    }
                }
            }
                // A Standard card (docs/cards.md): border and shadow on light only
                .clipShape(RoundedRectangle(cornerRadius: Metrics.cornerRadius))
                .background(
                    RoundedRectangle(cornerRadius: Metrics.cornerRadius)
                        .fill(KluvsTheme.colors.card)
                        .shadow(color: KluvsTheme.colors.cardShadow, radius: 1, y: 1)
                )
                .overlay(
                    RoundedRectangle(cornerRadius: Metrics.cornerRadius)
                        .strokeBorder(KluvsTheme.colors.cardBorder, lineWidth: 1)
                )
            if let note {
                Text(note)
                    .kluvsStyle(KluvsTheme.typography.caption)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                    .padding(.horizontal, Metrics.textInset)
                    .padding(.top, Metrics.noteGap)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// A tappable row: the whole row opens what it names.
public struct SettingsRow<Leading: View>: View {
    let label: String
    let caption: String?
    let trailing: SettingsTrailing
    let enabled: Bool
    let action: () -> Void
    let leading: Leading?

    public init(
        label: String,
        caption: String? = nil,
        trailing: SettingsTrailing = .none,
        enabled: Bool = true,
        action: @escaping () -> Void,
        @ViewBuilder leading: () -> Leading
    ) {
        self.label = label
        self.caption = caption
        self.trailing = trailing
        self.enabled = enabled
        self.action = action
        self.leading = leading()
    }

    public var body: some View {
        Button(action: action) {
            RowFrame(label: label, caption: caption, enabled: enabled, leading: leading) {
                switch trailing {
                case .none:
                    EmptyView()
                case .chevron:
                    Chevron()
                case .externalLink:
                    Icon(type: .externalLink, contentDescription: nil, tint: KluvsTheme.colors.contentMuted)
                        .frame(width: Metrics.externalSize, height: Metrics.externalSize)
                case .value(let text):
                    Text(text)
                        .kluvsStyle(KluvsTheme.typography.caption)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                    Chevron()
                }
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityHint(trailing == .externalLink ? String.ds("ds_settings_opens_in_browser") : "")
    }
}

public extension SettingsRow where Leading == EmptyView {
    init(
        label: String,
        caption: String? = nil,
        trailing: SettingsTrailing = .none,
        enabled: Bool = true,
        action: @escaping () -> Void
    ) {
        self.init(label: label, caption: caption, trailing: trailing, enabled: enabled, action: action) { EmptyView() }
    }
}

/// A row ending in a Switch; the whole row toggles it.
public struct SettingsSwitchRow: View {
    let label: String
    let caption: String?
    @Binding var checked: Bool
    let enabled: Bool

    public init(label: String, checked: Binding<Bool>, caption: String? = nil, enabled: Bool = true) {
        self.label = label
        self._checked = checked
        self.caption = caption
        self.enabled = enabled
    }

    public var body: some View {
        Button(action: { checked.toggle() }) {
            RowFrame(label: label, caption: caption, enabled: enabled, leading: EmptyView?.none) {
                Switch(checked: checked, enabled: enabled)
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

/// A row that hosts its own control (a segmented control, a button) at its trailing edge.
public struct SettingsControlRow<Leading: View, Control: View>: View {
    let label: String
    let caption: String?
    let enabled: Bool
    let leading: Leading?
    let control: Control

    public init(
        label: String,
        caption: String? = nil,
        enabled: Bool = true,
        @ViewBuilder leading: () -> Leading,
        @ViewBuilder control: () -> Control
    ) {
        self.label = label
        self.caption = caption
        self.enabled = enabled
        self.leading = leading()
        self.control = control()
    }

    public var body: some View {
        RowFrame(label: label, caption: caption, enabled: enabled, leading: leading) { control }
    }
}

public extension SettingsControlRow where Leading == EmptyView {
    init(label: String, caption: String? = nil, enabled: Bool = true, @ViewBuilder control: () -> Control) {
        self.init(label: label, caption: caption, enabled: enabled, leading: { EmptyView() }, control: control)
    }
}

/// A 20 box for a row's leading icon or brand mark. A nil `tint` draws a multicolour mark as is.
public struct SettingsLeadingIcon: View {
    let type: IconType
    let tint: Color?

    public init(type: IconType, tint: Color? = KluvsTheme.colors.contentMuted) {
        self.type = type
        self.tint = tint
    }

    public var body: some View {
        Group {
            if let tint {
                Icon(type: type, contentDescription: nil, tint: tint)
            } else {
                type.image.resizable().renderingMode(.original).scaledToFit()
            }
        }
        .frame(width: 18, height: 18)
        .frame(width: Metrics.leadingSize, height: Metrics.leadingSize)
    }
}

/// A highlighted card that explains why the rows below can't be used yet, with the fix.
public struct SettingsNotice: View {
    let title: String
    let message: String
    let actionLabel: String
    let onAction: () -> Void

    public init(title: String, message: String, actionLabel: String, onAction: @escaping () -> Void) {
        self.title = title
        self.message = message
        self.actionLabel = actionLabel
        self.onAction = onAction
    }

    public var body: some View {
        HStack(alignment: .top, spacing: Metrics.rowGap) {
            Icon(type: .info, contentDescription: nil, tint: KluvsTheme.colors.accent)
                .frame(width: Metrics.noticeIconSize, height: Metrics.noticeIconSize)
            VStack(alignment: .leading, spacing: 0) {
                Text(title)
                    .kluvsStyle(KluvsTheme.typography.label)
                    .foregroundColor(KluvsTheme.colors.content)
                Text(message)
                    .kluvsStyle(KluvsTheme.typography.caption)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                    .padding(.top, 4)
                PrimaryButton(text: actionLabel, action: onAction)
                    .padding(.top, 12)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(Metrics.noticePadding)
        .background(KluvsTheme.colors.cardHighlight)
        .clipShape(RoundedRectangle(cornerRadius: Metrics.cornerRadius))
        .overlay(
            RoundedRectangle(cornerRadius: Metrics.cornerRadius)
                .strokeBorder(KluvsTheme.colors.accent, lineWidth: 1.5)
        )
    }
}

// MARK: - Private

private struct RowFrame<Leading: View, Trailing: View>: View {
    let label: String
    let caption: String?
    let enabled: Bool
    let leading: Leading?
    @ViewBuilder let trailing: () -> Trailing

    var body: some View {
        HStack(spacing: Metrics.rowGap) {
            if let leading { leading }
            VStack(alignment: .leading, spacing: 2) {
                Text(label)
                    .kluvsStyle(KluvsTheme.typography.label)
                    .foregroundColor(enabled ? KluvsTheme.colors.content : KluvsTheme.colors.disabled)
                if let caption {
                    Text(caption)
                        .kluvsStyle(KluvsTheme.typography.caption)
                        .foregroundColor(enabled ? KluvsTheme.colors.contentMuted : KluvsTheme.colors.disabled)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            trailing()
        }
        .padding(.horizontal, Metrics.rowPaddingH)
        .padding(.vertical, Metrics.rowPaddingV)
        .frame(minHeight: Metrics.rowMinHeight)
    }
}

private struct Chevron: View {
    var body: some View {
        Icon(type: .chevronRight, contentDescription: nil, tint: KluvsTheme.colors.contentMuted)
            .frame(width: Metrics.chevronSize, height: Metrics.chevronSize)
    }
}

// MARK: - Preview

@available(iOS 18.0, *)
private struct SettingsListPreview: View {
    @State private var reminders = true
    @State private var newBook = false
    @State private var theme = "System"

    var body: some View {
        ScrollView {
            VStack(spacing: 24) {
                SettingsNotice(
                    title: "Notifications are off",
                    message: "Turn them on in your phone's settings to hear about your clubs.",
                    actionLabel: "Open Settings",
                    onAction: {}
                )
                SettingsGroup(heading: "Notifications") {
                    SettingsRow(label: "Notifications", trailing: .value("All on"), action: {})
                }
                SettingsGroup(heading: "Appearance") {
                    SettingsControlRow(label: "Theme") {
                        ToggleControl(options: ["Dark", "System", "Light"], selected: theme, onSelect: { theme = $0 }, label: { $0 })
                            .fixedSize()
                    }
                }
                SettingsGroup(heading: "Discussions", note: "Only for clubs you manage.") {
                    SettingsSwitchRow(label: "Reminders", checked: $reminders, caption: "The day before a discussion")
                    SettingsSwitchRow(label: "New book", checked: $newBook)
                    SettingsSwitchRow(label: "Disabled", checked: .constant(true), enabled: false)
                }
                SettingsGroup(heading: "Sign-in methods") {
                    SettingsControlRow(label: "Discord", caption: "Not linked", leading: {
                        SettingsLeadingIcon(type: .brandDiscord, tint: .discordBlue)
                    }) {
                        TextButton(text: "Link", action: {}, emphasized: true)
                    }
                    SettingsRow(label: "Privacy Policy", trailing: .externalLink, action: {}) {
                        SettingsLeadingIcon(type: .email)
                    }
                }
            }
            .padding(20)
        }
        .background(KluvsTheme.colors.background)
    }
}

#Preview {
    if #available(iOS 18.0, *) {
        SettingsListPreview()
    }
}
