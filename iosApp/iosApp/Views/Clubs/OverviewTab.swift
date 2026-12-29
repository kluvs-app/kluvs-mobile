import SwiftUI
import Shared
import DesignSystem

/// Overview tab: active-session summary (book, participation, own progress) and an
/// "up next" discussion teaser. Mirrors web's mobile Overview tab / Android's `OverviewTab`.
/// The club masthead (name, meta row) lives above the tab picker in `ClubsView`, not here.
/// The full discussion timeline and end-session flow stay on the Discussions tab.
struct OverviewTab: View {
    let clubDetails: Shared.ClubDetails?
    let sessionDetails: Shared.ActiveSessionDetails?
    var ownProgress: Shared.OwnProgressInfo? = nil
    var userRole: Shared.Role? = nil
    var members: [Shared.MemberListItemInfo] = []
    var currentMemberId: String? = nil
    var onEditSession: () -> Void = {}
    var onEndSession: () -> Void = {}
    var onUpdateProgress: () -> Void = {}
    var onCreateSession: () -> Void = {}
    var onToggleParticipation: (Bool) -> Void = { _ in }
    var onOpenDiscussion: (String) -> Void = { _ in }

    private var isAdminOrAbove: Bool { userRole == .owner || userRole == .admin }

    var body: some View {
        Group {
            if clubDetails == nil {
                NoTabData(text: String(localized: "empty_no_club_details"))
            } else if let session = sessionDetails {
                // Only the actual session content scrolls — a ScrollView also proposes
                // unbounded height to its content, so noActiveSessionState below is kept
                // outside of it entirely, otherwise it can't fill the tab either.
                ScrollView {
                    VStack(alignment: .leading, spacing: 20) {
                        sessionSummary(session: session)

                        if let next = session.discussions.first(where: { $0.isNext }) {
                            // One tap target from divider to divider: the teaser's padding
                            // stands in for the stack spacing.
                            VStack(spacing: 0) {
                                Divider()
                                upNextTeaser(discussion: next)
                                    .padding(.vertical, 20)
                                    .contentShape(Rectangle())
                                    .onTapGesture { onOpenDiscussion(next.id) }
                                Divider()
                            }
                        }
                    }
                    .padding(16)
                }
            } else {
                noActiveSessionState
            }
        }
    }

    // MARK: - Session Summary

    private var readingParticipants: [Shared.SessionParticipantInfo] {
        (sessionDetails?.participants ?? []).filter { $0.isReading }
    }

    private var readingMembers: [AvatarStackMember] {
        let matched: [Shared.MemberListItemInfo] = readingParticipants.compactMap { participant in
            members.first { $0.memberId == participant.memberId }
        }
        return matched.map {
            AvatarStackMember(id: $0.memberId, name: $0.name, avatarUrl: $0.avatarUrl, isOwn: $0.memberId == currentMemberId)
        }
    }

    private func isOwnReading(session: Shared.ActiveSessionDetails) -> Bool {
        guard let currentMemberId else { return false }
        return session.participants.contains { $0.memberId == currentMemberId && $0.isReading }
    }

    private var totalMemberCount: Int {
        Int(clubDetails?.memberCount ?? Int32(members.count))
    }

    @ViewBuilder
    private func sessionSummary(session: Shared.ActiveSessionDetails) -> some View {
        let ownReading = isOwnReading(session: session)
        let canToggle = currentMemberId != nil

        VStack(alignment: .leading, spacing: 12) {
            sessionHeader(session: session)
            participationRow(ownReading: ownReading, canToggle: canToggle)

            if ownReading {
                OwnProgressRow(
                    percent: ownProgress.map { Int($0.percent) },
                    statusLabel: ownProgress?.label.text,
                    onUpdateProgress: onUpdateProgress,
                    leftLabel: .localized("discussions_x_of_y", session.discussions.filter { $0.isPast }.count, session.discussions.count),
                    leftLabelEmphasized: true
                )
            }
        }
    }

    private func sessionHeader(session: Shared.ActiveSessionDetails) -> some View {
        HStack(alignment: .top, spacing: 16) {
            BookCoverImage(imageUrl: session.book.imageUrl, width: 80)

            VStack(alignment: .leading, spacing: 2) {
                HStack(alignment: .top) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(String(localized: "active_session_eyebrow").uppercased())
                            .kluvsStyle(KluvsTheme.typography.eyebrow)
                            .foregroundColor(KluvsTheme.colors.accent)

                        Text(session.book.title)
                            .kluvsStyle(KluvsTheme.typography.title.large, feature: true)
                            .foregroundColor(KluvsTheme.colors.content)
                    }
                    Spacer()
                    if isAdminOrAbove {
                        sessionOverflowMenu
                    }
                }
                Text(session.book.author)
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
            }
        }
    }

    @ViewBuilder
    private func participationRow(ownReading: Bool, canToggle: Bool) -> some View {
        HStack {
            if !readingMembers.isEmpty {
                HStack(spacing: 8) {
                    AvatarStack(members: readingMembers, size: 24)
                    Text(String.localized("x_of_y_reading", readingParticipants.count, totalMemberCount))
                        .kluvsStyle(KluvsTheme.typography.caption)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                }
            } else {
                Text("no_participants_yet")
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
            }

            Spacer()

            if canToggle {
                OutlinedButton(
                    text: String(localized: ownReading ? "opt_out" : "join_this_read"),
                    action: { onToggleParticipation(!ownReading) }
                )
            }
        }
    }

    private var sessionOverflowMenu: some View {
        ActionMenu(items: [
            ActionMenuItem(label: String(localized: "session_edit"), action: onEditSession),
            ActionMenuItem(label: String(localized: "session_end"), action: onEndSession, isDestructive: true),
        ])
    }

    // MARK: - No Active Session

    private var noActiveSessionState: some View {
        EmptyState(
            heading: String(localized: "session_empty_heading"),
            body: String(localized: "session_empty_body"),
            illustration: .noSession
        ) {
            if isAdminOrAbove {
                // Primary, not Secondary like other EmptyState actions — starting a session
                // is the single most important next step for a brand-new club.
                PrimaryButton(text: String(localized: "start_session"), action: onCreateSession)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    // MARK: - Up Next

    private func upNextTeaser(discussion: Shared.DiscussionTimelineItemInfo) -> some View {
        HStack(alignment: .top) {
            VStack(alignment: .leading, spacing: 4) {
                Text(String(localized: "up_next_eyebrow").uppercased())
                    .kluvsStyle(KluvsTheme.typography.eyebrow)
                    .foregroundColor(KluvsTheme.colors.accent)
                Text(discussion.title)
                    .kluvsStyle(KluvsTheme.typography.title.medium)
                    .foregroundColor(KluvsTheme.colors.content)
                Text(discussion.location ?? String(localized: "discussion_location_tbd"))
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
            }
            Spacer()
            Text(discussion.date.dateTimeText)
                .kluvsStyle(KluvsTheme.typography.caption)
                .foregroundColor(KluvsTheme.colors.accent)
        }
    }
}

#Preview("No session — admin") {
    OverviewTab(clubDetails: previewClubWithoutSession, sessionDetails: nil, userRole: .owner)
        .background(KluvsTheme.colors.background)
}

#Preview("No session — member") {
    OverviewTab(clubDetails: previewClubWithoutSession, sessionDetails: nil, userRole: .member)
        .background(KluvsTheme.colors.background)
}

private let previewClubWithoutSession = Shared.ClubDetails(
    clubId: "club1",
    clubName: "Test Club Name",
    memberCount: 6,
    foundedYear: 2026,
    currentBook: nil,
    nextDiscussion: nil,
    joinPolicy: nil,
    inviteUrl: nil
)
