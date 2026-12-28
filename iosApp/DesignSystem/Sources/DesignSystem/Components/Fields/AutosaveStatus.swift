import SwiftUI

/// The autosave status line under a field with no Save button: Fine print, right-aligned,
/// `placeholder` color, or `danger` when a save failed. Renders nothing while `.idle`.
/// Mirrors Android's `AutosaveStatusLine`.
public struct AutosaveStatusLine: View {
    let status: AutosaveStatus

    public init(status: AutosaveStatus) {
        self.status = status
    }

    private var text: String? {
        switch status {
        case .idle: nil
        case .saving: .ds("ds_autosave_saving")
        case .saved(let age): .ds("ds_autosave_saved_x", age)
        case .failed: .ds("ds_autosave_failed")
        }
    }

    public var body: some View {
        if let text {
            Text(text)
                .kluvsStyle(KluvsTheme.typography.finePrint)
                .foregroundColor(status == .failed ? KluvsTheme.colors.danger : KluvsTheme.colors.placeholder)
                .frame(maxWidth: .infinity, alignment: .trailing)
        }
    }
}

#Preview {
    VStack(spacing: 8) {
        AutosaveStatusLine(status: .saving)
        AutosaveStatusLine(status: .saved(age: "just now"))
        AutosaveStatusLine(status: .failed)
    }
    .padding()
}
