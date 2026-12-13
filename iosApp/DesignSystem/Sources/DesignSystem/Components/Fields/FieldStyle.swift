import SwiftUI

/// tokens.json § component.input-field.height
let fieldHeight: CGFloat = 48

/// The label above a field: 12, medium (design-system/docs/inputs.md).
let fieldLabelStyle = KluvsTextStyle(font: .plexSansMedium(size: 12), tracking: 0.4, lineSpacing: 4)

/// The colors `InputField`, `PasswordField` and `PickerField` share, for the field's current state
/// (design-system/docs/inputs.md § States). Mirrors Android's `fieldColors`.
struct FieldColors {
    var enabled: Bool
    var isError: Bool
    var isFocused: Bool = false

    var border: Color {
        if !enabled { return KluvsTheme.colors.divider }
        if isError { return KluvsTheme.colors.danger }
        return isFocused ? KluvsTheme.colors.accent : KluvsTheme.colors.divider
    }
    var label: Color {
        if !enabled { return KluvsTheme.colors.disabled }
        if isError { return KluvsTheme.colors.danger }
        return isFocused ? KluvsTheme.colors.accent : KluvsTheme.colors.contentMuted
    }
    var text: Color { enabled ? KluvsTheme.colors.content : KluvsTheme.colors.disabled }
    var placeholder: Color { enabled ? KluvsTheme.colors.placeholder : KluvsTheme.colors.disabled }
    /// The prefix and suffix.
    var affix: Color { enabled ? KluvsTheme.colors.contentMuted : KluvsTheme.colors.disabled }
    /// The helper or error text under the field.
    var supporting: Color {
        if !enabled { return KluvsTheme.colors.disabled }
        return isError ? KluvsTheme.colors.danger : KluvsTheme.colors.contentMuted
    }
}
