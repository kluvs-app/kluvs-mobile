import SwiftUI

/// One member's answer, for `AttendanceCard` and `attendanceRosterSheet`. Hollow: no domain types.
/// Mirrors Android's `Attendee`.
///
/// `isOwn` marks the signed-in member: listed first, marked "(you)" in the roster.
public struct Attendee: Identifiable, Equatable {
    public let id: String
    public let name: String
    public let handle: String?
    public let avatarUrl: String?
    public let option: AttendanceOption
    public let isOwn: Bool

    public init(id: String, name: String, handle: String?, avatarUrl: String?, option: AttendanceOption, isOwn: Bool) {
        self.id = id
        self.name = name
        self.handle = handle
        self.avatarUrl = avatarUrl
        self.option = option
        self.isOwn = isOwn
    }
}

extension AttendanceOption {
    /// Going, Maybe, Not going: the order of the roster's groups and the avatar stack.
    var sortIndex: Int {
        switch self {
        case .yes: 0
        case .maybe: 1
        case .no: 2
        }
    }

    /// Active segment colors from design-system/docs/buttons.md § Status-icon variant.
    var tint: (background: Color, foreground: Color) {
        switch self {
        case .yes: (KluvsTheme.colors.successSubtle, KluvsTheme.colors.success)
        case .maybe: (KluvsTheme.colors.cardAlt, KluvsTheme.colors.content)
        case .no: (KluvsTheme.colors.dangerSubtle, KluvsTheme.colors.danger)
        }
    }
}

/// Attendance card (design-system/docs/attendance.md § 1): a Standard card with two rows split by
/// a divider. Row 1 is the member's own answer ("Are you going?" and the `AttendanceControl`); row 2
/// is everyone else's (an Avatar Stack and the counts), and opens the roster. Mirrors Android's
/// `AttendanceCard`.
///
/// - Parameters:
///   - attendees: everyone who answered; members with no answer have no entry.
///   - isPast: the discussion already happened: row 1 turns read-only and row 2 reads in past tense.
public struct AttendanceCard: View {
    let selected: AttendanceOption?
    let attendees: [Attendee]
    let isPast: Bool
    let onSelect: (AttendanceOption) -> Void
    let onOpenRoster: () -> Void

    public init(
        selected: AttendanceOption?,
        attendees: [Attendee],
        isPast: Bool,
        onSelect: @escaping (AttendanceOption) -> Void,
        onOpenRoster: @escaping () -> Void
    ) {
        self.selected = selected
        self.attendees = attendees
        self.isPast = isPast
        self.onSelect = onSelect
        self.onOpenRoster = onOpenRoster
    }

    public var body: some View {
        VStack(spacing: 0) {
            HStack {
                if isPast {
                    Text(selected != nil ? "You said you'd go" : "You didn't answer")
                        .kluvsStyle(KluvsTheme.typography.label)
                        .foregroundColor(KluvsTheme.colors.content)
                    Spacer()
                    if let selected { AttendanceStatusChip(option: selected) }
                } else {
                    Text("Are you going?")
                        .kluvsStyle(KluvsTheme.typography.label)
                        .foregroundColor(KluvsTheme.colors.content)
                    Spacer()
                    AttendanceControl(selected: selected, disabled: false, onSelect: onSelect)
                }
            }
            .padding(16)

            Rectangle().fill(KluvsTheme.colors.divider).frame(height: 1)

            if attendees.isEmpty {
                Text(isPast ? "Nobody answered." : "Be the first to answer.")
                    .kluvsStyle(KluvsTheme.typography.caption, feature: true)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(16)
            } else {
                Button(action: onOpenRoster) {
                    HStack(spacing: 8) {
                        AvatarStack(
                            members: stackOrder.map { AvatarStackMember(id: $0.id, name: $0.name, avatarUrl: $0.avatarUrl) },
                            size: 24, // component.attendance.stack-avatar: md
                            ringColor: KluvsTheme.colors.card
                        )
                        countText
                            .kluvsStyle(KluvsTheme.typography.caption)
                            .foregroundColor(KluvsTheme.colors.contentMuted)
                            .frame(maxWidth: .infinity, alignment: .leading)
                        Icon(type: .chevronRight, contentDescription: "See who's coming", tint: KluvsTheme.colors.contentMuted)
                            .frame(width: 14, height: 14)
                    }
                    .padding(16)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
        .background(KluvsTheme.colors.card)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    /// The member first when they've answered, then Going, Maybe, Not going.
    private var stackOrder: [Attendee] {
        attendees.sorted { lhs, rhs in
            if lhs.isOwn != rhs.isOwn { return lhs.isOwn }
            return lhs.option.sortIndex < rhs.option.sortIndex
        }
    }

    /// "**5 going** · 2 maybe", or "**5 said yes** · 2 maybe" once past. Zero counts are left out.
    private var countText: Text {
        let going = attendees.filter { $0.option == .yes }.count
        let maybe = attendees.filter { $0.option == .maybe }.count
        let notGoing = attendees.filter { $0.option == .no }.count
        let rest = [
            maybe > 0 ? "\(maybe) maybe" : nil,
            notGoing > 0 ? (isPast ? "\(notGoing) said no" : "\(notGoing) not going") : nil
        ].compactMap { $0 }.joined(separator: " · ")

        guard going > 0 else { return Text(rest) }
        let goingText = Text(isPast ? "\(going) said yes" : "\(going) going")
            .fontWeight(.medium)
            .foregroundColor(KluvsTheme.colors.labelVariant)
        return rest.isEmpty ? goingText : goingText + Text(" · \(rest)")
    }
}

/// Read-only answer chip for a past discussion, tinted like the matching RSVP segment.
private struct AttendanceStatusChip: View {
    let option: AttendanceOption

    var body: some View {
        Text({
            switch option {
            case .yes: "Yes"
            case .maybe: "Maybe"
            case .no: "No"
            }
        }())
        .kluvsStyle(KluvsTheme.typography.label)
        .foregroundColor(option.tint.foreground)
        .padding(.horizontal, 8)
        .padding(.vertical, 2)
        .background(option.tint.background)
        .clipShape(RoundedRectangle(cornerRadius: 2)) // radius.chip
    }
}

#Preview {
    struct Interactive: View {
        @State private var selected: AttendanceOption? = .yes
        private let others = [
            Attendee(id: "2", name: "Ana Ruiz", handle: "ana", avatarUrl: nil, option: .yes, isOwn: false),
            Attendee(id: "3", name: "Ben Ko", handle: "ben", avatarUrl: nil, option: .maybe, isOwn: false),
        ]
        private var attendees: [Attendee] {
            others + (selected.map { [Attendee(id: "1", name: "Me", handle: "me", avatarUrl: nil, option: $0, isOwn: true)] } ?? [])
        }

        var body: some View {
            VStack(spacing: 16) {
                AttendanceCard(selected: selected, attendees: attendees, isPast: false, onSelect: { selected = selected == $0 ? nil : $0 }, onOpenRoster: {})
                AttendanceCard(selected: nil, attendees: [], isPast: false, onSelect: { _ in }, onOpenRoster: {})
                AttendanceCard(selected: nil, attendees: [], isPast: true, onSelect: { _ in }, onOpenRoster: {})
                AttendanceCard(selected: .yes, attendees: attendees, isPast: true, onSelect: { _ in }, onOpenRoster: {})
            }
            .padding(20)
            .background(KluvsTheme.colors.background)
        }
    }
    return Interactive()
}
