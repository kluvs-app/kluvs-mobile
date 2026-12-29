import SwiftUI
import DesignSystem
import Shared

/// Full-screen "couldn't load this" state — `EmptyState` with the error illustration and a Retry
/// action. A failure with no connection gets its own illustration. Mirrors Android's
/// `ErrorScreen` composable.
struct ErrorView: View {
    let error: Shared.DisplayError
    /// A section-level error (design-system/docs/states.md § 2): the same layout at the inline
    /// illustration size, in place of one section's content.
    var inline: Bool = false
    let onRetry: () -> Void

    var body: some View {
        EmptyState(
            heading: String(localized: "error_something_went_wrong"),
            body: error.message.resolve(),
            illustration: error.isNoConnection ? .connectionError : .error,
            inline: inline
        ) {
            PrimaryButton(text: String(localized: "button_retry"), action: onRetry)
        }
        .frame(maxWidth: .infinity, maxHeight: inline ? nil : .infinity)
    }
}

#Preview("Error") {
    ErrorView(
        error: Shared.DisplayError(message: Shared.UiText.Res(key: Shared.TextKey.UnknownError.shared), isNoConnection: false),
        onRetry: {}
    )
}

#Preview("Error — no connection") {
    ErrorView(
        error: Shared.DisplayError(message: Shared.UiText.Res(key: Shared.TextKey.NoConnection.shared), isNoConnection: true),
        onRetry: {}
    )
}
