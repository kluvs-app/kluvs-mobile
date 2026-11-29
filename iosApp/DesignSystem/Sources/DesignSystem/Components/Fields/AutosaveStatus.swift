import SwiftUI

/// Where a self-saving field's save stands (design-system/docs/inputs.md § Autosave status).
/// Hollow — callers translate their own save state into this. Mirrors Android's `AutosaveStatus`.
public enum AutosaveStatus: Equatable {
    /// Before the first edit: nothing shows.
    case idle
    case saving
    /// `age`: how long ago it saved, aged like post timestamps ("just now", "5m").
    case saved(age: String)
    /// The save failed and retries on its own.
    case failed
}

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
        case .saving: "Saving…"
        case .saved(let age): "Saved · \(age)"
        case .failed: "Couldn't save. Trying again…"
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
