import SwiftUI
import DesignSystem
import Shared

/// Full-screen "couldn't load this" state — `EmptyState` with the error illustration and a Retry
/// action. A failure with no connection gets its own illustration. Mirrors Android's
/// `ErrorScreen` composable.
struct ErrorView: View {
    let error: Shared.DisplayError
    let onRetry: () -> Void

    var body: some View {
        EmptyState(
            heading: String(localized: "error_something_went_wrong"),
            body: error.message,
            illustration: error.isNoConnection ? .connectionError : .error
        ) {
            PrimaryButton(text: String(localized: "button_retry"), action: onRetry)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

#Preview("Error") {
    ErrorView(
        error: Shared.DisplayError(message: "Something went wrong. Please try again.", isNoConnection: false),
        onRetry: {}
    )
}

#Preview("Error — no connection") {
    ErrorView(
        error: Shared.DisplayError(message: "Check your connection and try again.", isNoConnection: true),
        onRetry: {}
    )
}
