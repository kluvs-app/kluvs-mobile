import SwiftUI
import DesignSystem

/// Hard block shown when the installed app is older than the backend supports
/// (`NavigationState.UpdateRequired`). The only way forward is the App Store, which `onUpdate`
/// opens as a shared platform effect. Mirrors Android's `ForceUpdateScreen` composable.
struct ForceUpdateView: View {
    let onUpdate: () -> Void

    var body: some View {
        EmptyState(
            heading: String(localized: "force_update_heading"),
            body: String(localized: "force_update_body"),
            illustration: .forceUpdate
        ) {
            PrimaryButton(
                text: String(localized: "force_update_button"),
                action: onUpdate,
                fillWidth: true
            )
        }
        // The illustration must sit directly on the background role, never on a card or bar
        .background(KluvsTheme.colors.background.ignoresSafeArea())
    }
}

#Preview {
    ForceUpdateView(onUpdate: {})
}
