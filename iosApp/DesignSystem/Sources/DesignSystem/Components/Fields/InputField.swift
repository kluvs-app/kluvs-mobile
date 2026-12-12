import SwiftUI
import UIKit

// design-system tokens.json § component.input-field.counter-threshold
private let counterThreshold = 200

/// tokens.json § component.input-field.height, shared with `PasswordField` and `PickerField`.
let fieldHeight: CGFloat = 48

/// "1,962 / 2,000" in Fine print, right-aligned under the field; `danger` once over the limit.
private struct CharacterCounter: View {
    let count: Int
    let maxLength: Int

    var body: some View {
        Text("\(count.formatted()) / \(maxLength.formatted())")
            .kluvsStyle(KluvsTheme.typography.finePrint)
            .foregroundColor(count > maxLength ? KluvsTheme.colors.danger : KluvsTheme.colors.contentMuted)
            .frame(maxWidth: .infinity, alignment: .trailing)
    }
}

/// Editable form-field primitive covering every real editable shape found across the app
/// (design-system "Inputs", see design-system/docs/inputs.md) — plain text, prefix/suffix-
/// decorated (e.g. "#" page number, "%" percentage), and multiline — as parameter combinations
/// on one component, not separate variant types. For a read-only field that opens a picker or
/// dialog instead of accepting keyboard input, see `PickerField`. Mirrors Android's `InputField`.
///
/// Deliberate platform-idiom deviation: Android/M3's `OutlinedTextField` uses a *floating* label
/// (sits inline at rest, animates above the border on focus/fill) — that's a Material convention
/// with no standard iOS equivalent. This uses a static label above the field instead, the
/// conventional iOS forms pattern (and what the app's own pre-existing `InputFieldView` already
/// did) — not an attempt at pixel-identical floating-label parity.
///
/// - Parameters:
///   - error: non-nil shows a red border/label and this text below the field (no "Error:" prefix
///     added here — callers supply the full message, matching real usage).
///   - label: `nil` for a field whose screen already names it (e.g. under a "My Notes" eyebrow).
///   - helperText: muted hint text below the field, distinct from `error` — ignored if `error` is
///     also set.
///   - placeholder: text shown in the empty field, in the placeholder color.
///   - textStyle: the typed text's type rung; Body M by default.
///   - autosaveStatus: for a field with no Save button that saves itself: shows the
///     `AutosaveStatusLine` under the field.
///   - maxLength: a hard character limit: shows the character counter under the field within the
///     last 200 characters, and the danger border once the text is over it. The text past the
///     limit is kept; the form disables its own submit action.
///   - lineLimit: the lines a multiline field grows between before it scrolls.
///   - onFocusChange: called with `false` when the field loses focus (an autosaving field saves then).
public struct InputField: View {
    let label: String?
    @Binding var value: String
    var prefix: String?
    var suffix: String?
    var error: String?
    var helperText: String?
    var placeholder: String?
    var singleLine: Bool
    var enabled: Bool
    var keyboardType: UIKeyboardType
    var submitLabel: SubmitLabel
    var onSubmit: () -> Void
    var textStyle: KluvsTextStyle
    var autosaveStatus: AutosaveStatus?
    var maxLength: Int?
    var lineLimit: ClosedRange<Int>
    var onFocusChange: ((Bool) -> Void)?

    @FocusState private var isFocused: Bool

    public init(
        label: String?,
        value: Binding<String>,
        prefix: String? = nil,
        suffix: String? = nil,
        error: String? = nil,
        helperText: String? = nil,
        placeholder: String? = nil,
        singleLine: Bool = true,
        enabled: Bool = true,
        keyboardType: UIKeyboardType = .default,
        submitLabel: SubmitLabel = .done,
        onSubmit: @escaping () -> Void = {},
        textStyle: KluvsTextStyle = KluvsTheme.typography.body.medium,
        autosaveStatus: AutosaveStatus? = nil,
        maxLength: Int? = nil,
        lineLimit: ClosedRange<Int> = 3...6,
        onFocusChange: ((Bool) -> Void)? = nil
    ) {
        self.label = label
        self._value = value
        self.prefix = prefix
        self.suffix = suffix
        self.error = error
        self.helperText = helperText
        self.placeholder = placeholder
        self.singleLine = singleLine
        self.enabled = enabled
        self.keyboardType = keyboardType
        self.submitLabel = submitLabel
        self.onSubmit = onSubmit
        self.textStyle = textStyle
        self.autosaveStatus = autosaveStatus
        self.maxLength = maxLength
        self.lineLimit = lineLimit
        self.onFocusChange = onFocusChange
    }

    /// Over `maxLength`, counted in UTF-16 units like the backend and Kotlin's `String.length`.
    private var isOverLimit: Bool { maxLength.map { value.utf16.count > $0 } ?? false }
    private var borderColor: Color {
        if error != nil || isOverLimit { return KluvsTheme.colors.danger }
        return isFocused ? KluvsTheme.colors.accent : KluvsTheme.colors.divider
    }
    private var borderWidth: CGFloat { isFocused ? 2 : 1 } // component.input-field.border-width
    private var labelColor: Color {
        if error != nil { return KluvsTheme.colors.danger }
        return isFocused ? KluvsTheme.colors.accent : KluvsTheme.colors.contentMuted
    }

    private var prompt: Text? {
        placeholder.map { Text($0).foregroundColor(KluvsTheme.colors.placeholder) }
    }

    public var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            if let label {
                Text(label)
                    .kluvsStyle(KluvsTheme.typography.caption)
                    .foregroundColor(labelColor)
            }

            HStack(alignment: .top, spacing: 4) {
                if let prefix {
                    Text(prefix)
                        .kluvsStyle(KluvsTheme.typography.body.medium)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                }

                Group {
                    if singleLine {
                        TextField("", text: $value, prompt: prompt)
                            .onSubmit(onSubmit)
                    } else {
                        TextField("", text: $value, prompt: prompt, axis: .vertical)
                            .lineLimit(lineLimit)
                    }
                }
                .focused($isFocused)
                .kluvsStyle(textStyle)
                .foregroundColor(KluvsTheme.colors.content)
                .tint(KluvsTheme.colors.accent)
                .keyboardType(keyboardType)
                .submitLabel(submitLabel)
                .disabled(!enabled)

                if let suffix {
                    Text(suffix)
                        .kluvsStyle(KluvsTheme.typography.body.medium)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .frame(minHeight: fieldHeight)
            .background(enabled ? KluvsTheme.colors.card : KluvsTheme.colors.background)
            .overlay(RoundedRectangle(cornerRadius: 8).strokeBorder(borderColor, lineWidth: borderWidth))
            .contentShape(Rectangle())
            .onTapGesture { if enabled { isFocused = true } }

            if let supporting = error ?? helperText {
                Text(supporting)
                    .kluvsStyle(KluvsTheme.typography.caption)
                    .foregroundColor(error != nil ? KluvsTheme.colors.danger : KluvsTheme.colors.contentMuted)
            }

            if let autosaveStatus {
                AutosaveStatusLine(status: autosaveStatus)
            }

            if let maxLength, maxLength - value.utf16.count <= counterThreshold {
                CharacterCounter(count: value.utf16.count, maxLength: maxLength)
            }
        }
        .onChange(of: isFocused) { _, focused in onFocusChange?(focused) }
    }
}

#Preview {
    StatefulFieldPreview(["", "42", "70", "", "not-an-email", "disabled@kluvs.app"]) { values in
        VStack(spacing: 12) {
            InputField(label: "Email", value: values[0], helperText: "We'll never share this.", keyboardType: .emailAddress)
            InputField(label: "Page", value: values[1], prefix: "#", keyboardType: .numberPad)
            InputField(label: "Progress", value: values[2], suffix: "%", keyboardType: .numberPad)
            InputField(label: "Note", value: values[3], singleLine: false)
            InputField(
                label: nil,
                value: values[3],
                singleLine: false,
                textStyle: KluvsTheme.typography.body.large,
                autosaveStatus: .saved(age: "just now")
            )
            InputField(label: "Email", value: values[4], error: "Enter a valid email address.")
            InputField(label: "Email", value: values[5], enabled: false)
        }
        .padding()
    }
}

/// Small helper so `#Preview` can host multiple independent `@State`-bound fields at once
/// (this codebase's established interactive-preview convention).
struct StatefulFieldPreview<Content: View>: View {
    @State private var values: [String]
    let content: ([Binding<String>]) -> Content

    init(_ initial: [String], @ViewBuilder content: @escaping ([Binding<String>]) -> Content) {
        self._values = State(initialValue: initial)
        self.content = content
    }

    var body: some View {
        content((0..<values.count).map { index in
            Binding(get: { values[index] }, set: { values[index] = $0 })
        })
    }
}
