import SwiftUI
import Shared
import DesignSystem

/// Share Club sheet body — presented via `.kluvsBottomSheet` at the call site (`ClubsView`), not
/// as its own `View` wrapping a `.sheet`. Mirrors web's `ShareClubModal`: "Who can join?" segmented
/// control (`ToggleControl`, matching web's Private/Invite Link pill row exactly, rather than
/// keeping the previous single on/off Toggle), invite URL row with Copy, and a "Copied" state.
///
/// `onRotate`/"Rotate link" is a mobile-only addition beyond web's modal (web has no regenerate
/// action) — kept as-is since it's pre-existing, already-wired functionality, not something this
/// pass should remove just because web doesn't have it.
///
/// Toggling the join policy and rotating the invite token are owner-only (`canManage`); an admin
/// sees the current link read-only with just the copy/share actions, same as before.
///
/// A nil `joinPolicy` means it hasn't loaded, not that the club is private: the sheet shows a
/// spinner while `isLoading`, then an error with Retry if it's still missing.
struct ShareClubFields: View {
    let joinPolicy: Shared.JoinPolicy?
    let inviteUrl: String?
    let canManage: Bool
    let isLoading: Bool
    let isOperationInProgress: Bool
    let onRetry: () -> Void
    let onTogglePolicy: (Shared.JoinPolicy) -> Void
    let onRotate: () -> Void
    let onCopy: (String) -> Void
    let onShare: (String) -> Void

    @State private var copied = false

    private var isInviteActive: Bool {
        joinPolicy == Shared.JoinPolicy.inviteLink && inviteUrl != nil
    }

    var body: some View {
        if let joinPolicy {
            fields(joinPolicy: joinPolicy)
        } else if isLoading || isOperationInProgress {
            LoadingSpinner()
                .frame(maxWidth: .infinity)
        } else {
            ErrorView(
                error: Shared.DisplayError(
                    message: Shared.UiText.Raw(text: String(localized: "share_club_load_error")),
                    isNoConnection: false
                ),
                inline: true,
                onRetry: onRetry
            )
        }
    }

    private func fields(joinPolicy: Shared.JoinPolicy) -> some View {
        VStack(alignment: .leading, spacing: 20) {
            VStack(alignment: .leading, spacing: 8) {
                Text(String(localized: "share_club_who_can_join").uppercased())
                    .kluvsStyle(KluvsTheme.typography.eyebrow)
                    .foregroundColor(KluvsTheme.colors.contentMuted)

                ToggleControl(
                    options: [Shared.JoinPolicy.private_, Shared.JoinPolicy.inviteLink],
                    selected: joinPolicy,
                    onSelect: onTogglePolicy,
                    label: { String(localized: $0 == Shared.JoinPolicy.inviteLink ? "share_club_policy_invite_link" : "share_club_policy_private") }
                )
                .disabled(!canManage || isOperationInProgress)
                .opacity(canManage && !isOperationInProgress ? 1 : 0.6)
            }

            if isOperationInProgress {
                HStack {
                    Spacer()
                    LoadingSpinner()
                    Spacer()
                }
            } else if isInviteActive, let inviteUrl {
                VStack(alignment: .leading, spacing: 12) {
                    HStack(spacing: 12) {
                        Text(inviteUrl)
                            .kluvsStyle(KluvsTheme.typography.mono)
                            .foregroundColor(KluvsTheme.colors.contentMuted)
                            .lineLimit(1)
                            .truncationMode(.middle)
                        Spacer()
                        TriggerPill(
                            text: String(localized: "button_copy"),
                            action: {
                                onCopy(inviteUrl)
                                copied = true
                                DispatchQueue.main.asyncAfter(deadline: .now() + 2) { copied = false }
                            },
                            success: copied,
                            successText: String(localized: "button_copied")
                        )
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 12)
                    .background(KluvsTheme.colors.cardAlt)
                    .overlay(RoundedRectangle(cornerRadius: 8).strokeBorder(KluvsTheme.colors.divider, lineWidth: 1))
                    .clipShape(RoundedRectangle(cornerRadius: 8))

                    HStack {
                        SecondaryButton(text: String(localized: "button_share"), action: { onShare(inviteUrl) })
                        Spacer()
                        if canManage {
                            SecondaryButton(text: String(localized: "share_club_rotate_link"), action: onRotate, enabled: !isOperationInProgress)
                        }
                    }
                }
            } else if !canManage {
                Text("share_club_off")
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
            }
        }
    }
}

#Preview {
    ShareClubFields(
        joinPolicy: Shared.JoinPolicy.inviteLink,
        inviteUrl: "https://app.kluvs.com/join/abc123",
        canManage: true,
        isLoading: false,
        isOperationInProgress: false,
        onRetry: {},
        onTogglePolicy: { _ in },
        onRotate: {},
        onCopy: { _ in },
        onShare: { _ in }
    )
    .padding()
    .background(KluvsTheme.colors.bar)
}
