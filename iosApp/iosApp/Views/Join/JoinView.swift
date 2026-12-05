import SwiftUI
import Shared
import DesignSystem

/// Join-by-invite-token screen, the first screen of the Join flow. It's presented from an invite
/// Universal Link, signed in or not, and from "Join with a code" on the Clubs list, with an empty
/// code field. Joining closes the flow and opens the club in the Clubs tab. Mirrors Android's
/// `JoinScreen`.
///
/// When `initialToken` is present the code is pre-filled and previewed immediately, so a
/// recipient who tapped a link sees the club rather than an empty text field.
///
/// The preview shows only the club name — `Shared.ClubPreview` has no avatar/member-count yet
/// (also a follow-up, needs a backend spec change).
struct JoinView: View {
    var initialToken: String? = nil

    @StateObject private var viewModel = JoinViewModelWrapper()

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            TopAppBar(header: "Join a club", onNavigateBack: { viewModel.onBackClicked() })

            VStack(alignment: .leading, spacing: 16) {
                InputField(
                    label: "Invite code",
                    value: Binding(
                        get: { viewModel.tokenInput },
                        set: { viewModel.onTokenChanged($0) }
                    )
                )
                .frame(maxWidth: .infinity)

                SecondaryButton(
                    text: "Preview",
                    action: { viewModel.previewInvite() },
                    enabled: viewModel.canPreview,
                    fillWidth: true
                )

                if viewModel.isLoadingPreview {
                    LoadingSpinner()
                }

                if let previewError = viewModel.previewError {
                    Text(previewError)
                        .kluvsStyle(KluvsTheme.typography.body.medium)
                        .foregroundColor(KluvsTheme.colors.danger)
                }

                if let preview = viewModel.preview {
                    Text(preview.name)
                        .kluvsStyle(KluvsTheme.typography.headline.small)
                        .foregroundColor(KluvsTheme.colors.content)

                    if let joinError = viewModel.joinError {
                        Text(joinError)
                            .kluvsStyle(KluvsTheme.typography.body.medium)
                            .foregroundColor(KluvsTheme.colors.danger)
                    }

                    PrimaryButton(
                        text: viewModel.isJoining ? "Joining…" : "Join",
                        action: { viewModel.onJoinClicked() },
                        enabled: viewModel.canJoin,
                        fillWidth: true
                    )
                }

                Spacer()
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(16)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(KluvsTheme.colors.background)
        .toolbar(.hidden, for: .navigationBar)
        .task {
            guard let initialToken, !initialToken.isEmpty else { return }
            viewModel.onTokenChanged(initialToken)
            viewModel.previewInvite()
        }
    }
}

#Preview {
    JoinView()
        .environmentObject(RootSnackbars())
}
