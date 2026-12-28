import SwiftUI
import Shared
import DesignSystem

struct MembersTab: View {
    let members: [Shared.MemberListItemInfo]
    var participants: [Shared.SessionParticipantInfo] = []
    var currentMemberId: String? = nil
    var userRole: Shared.Role? = nil
    var onChangeRole: (String) -> Void = { _ in }
    var onRemoveMember: (String) -> Void = { _ in }
    var onTransferOwnership: (String) -> Void = { _ in }
    var onInviteMember: () -> Void = {}

    private var isAdminOrAbove: Bool { userRole == .owner || userRole == .admin }
    private var isOwner: Bool { userRole == .owner }
    private var readingByMemberId: [String: Bool] {
        Dictionary(uniqueKeysWithValues: participants.map { ($0.memberId, $0.isReading) })
    }
    private var showEmptyState: Bool { members.count <= 1 && isAdminOrAbove }

    var body: some View {
        if members.isEmpty {
            NoTabData(text: String(localized: "no_members_in_club"))
        } else {
            VStack(alignment: .leading, spacing: 0) {
                HStack {
                    Text(String.localized("members_x", members.count))
                        .kluvsStyle(KluvsTheme.typography.title.small, feature: true)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                    Spacer()
                    // The EmptyState below already carries its own "Invite Members" action, so
                    // this would just be a redundant second invite button.
                    if isAdminOrAbove && !showEmptyState {
                        OutlinedButton(text: String(localized: "invite"), action: onInviteMember)
                    }
                }
                .padding(.bottom, 12)

                ScrollView {
                    memberRows
                    if showEmptyState {
                        EmptyState(
                            heading: String(localized: "members_empty_heading"),
                            body: String(localized: "members_empty_body"),
                            illustration: .emptyMembers,
                            inline: true
                        ) {
                            SecondaryButton(text: String(localized: "invite_members"), action: onInviteMember)
                        }
                    }
                }
            }
            .padding(16)
        }
    }

    private var memberRows: some View {
        ForEach(Array(members.enumerated()), id: \.element.memberId) { index, member in
            let isSelf = member.memberId == currentMemberId
            MemberListItem(
                member: member,
                isSelf: isSelf,
                isReading: readingByMemberId[member.memberId],
                showAdminActions: isAdminOrAbove && (!isSelf || isOwner) && member.role != .owner,
                showRemove: isOwner && !isSelf && member.role != .owner,
                showTransferOwnership: isOwner && !isSelf && member.role != .owner,
                onChangeRole: { onChangeRole(member.memberId) },
                onRemove: { onRemoveMember(member.memberId) },
                onTransferOwnership: { onTransferOwnership(member.memberId) }
            )

            if index < members.count - 1 {
                Divider()
            }
        }
    }
}

// MARK: - Member List Item

private struct MemberListItem: View {
    let member: Shared.MemberListItemInfo
    var isSelf: Bool = false
    var isReading: Bool? = nil
    var showAdminActions: Bool = false
    var showRemove: Bool = false
    var showTransferOwnership: Bool = false
    var onChangeRole: () -> Void = {}
    var onRemove: () -> Void = {}
    var onTransferOwnership: () -> Void = {}

    var body: some View {
        HStack(alignment: .center, spacing: 14) {
            Avatar(name: member.name, avatarUrl: member.avatarUrl, size: 40, memberId: member.memberId, isOwn: isSelf)

            // Identity column carries as much weight as the right rail's two tiers instead of
            // looking sparse next to it — matches Android's MemberListItem.
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 8) {
                    Text(member.name)
                        .kluvsStyle(KluvsTheme.typography.body.large)
                        .foregroundColor(KluvsTheme.colors.content)
                    if isSelf {
                        Text(String(localized: "you").uppercased())
                            .kluvsStyle(KluvsTheme.typography.eyebrow)
                            .foregroundColor(KluvsTheme.colors.accent)
                    }
                }
                Text(verbatim: "@\(member.handle)")
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
            }
            .padding(.vertical, 8)

            Spacer()

            VStack(alignment: .trailing, spacing: 0) {
                HStack(spacing: 8) {
                    if let isReading {
                        // 16pt icon inside 8pt padding = 32pt total box, matching Android's
                        // Modifier.size(32.dp).padding(8.dp) (fixed outer box, smaller visible icon).
                        Icon(
                            type: isReading ? .reading : .readingOff,
                            contentDescription: String(localized: isReading ? "member_reading" : "member_skipping"),
                            tint: isReading ? KluvsTheme.colors.accent : KluvsTheme.colors.contentMuted
                        )
                        .frame(width: 16, height: 16)
                        .padding(8)
                    }
                    if showAdminActions || showRemove || showTransferOwnership {
                        ActionMenu(items: {
                            var items: [ActionMenuItem] = []
                            if showAdminActions {
                                items.append(ActionMenuItem(label: String(localized: "member_change_role"), action: onChangeRole))
                            }
                            if showTransferOwnership {
                                items.append(ActionMenuItem(label: String(localized: "member_make_owner"), action: onTransferOwnership))
                            }
                            if showRemove {
                                items.append(ActionMenuItem(label: String(localized: "button_remove"), action: onRemove, isDestructive: true))
                            }
                            return items
                        }())
                    }
                }
                if member.role != .member {
                    RoleEyebrow(role: member.role)
                } else {
                    Spacer().frame(height: 16)
                }
            }
        }
        .padding(.vertical, 12)
    }
}

#Preview("Just you") {
    MembersTab(
        members: [
            Shared.MemberListItemInfo(
                memberId: "0",
                name: "Iván Garza Bermea",
                handle: "ivangarzab",
                avatarUrl: nil,
                role: .owner,
                userId: "u0"
            )
        ],
        currentMemberId: "0",
        userRole: .owner
    )
    .background(KluvsTheme.colors.background)
}
