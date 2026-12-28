import SwiftUI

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
                    Text(String.ds(selected != nil ? "ds_attendance_past_answered" : "ds_attendance_past_unanswered"))
                        .kluvsStyle(KluvsTheme.typography.label)
                        .foregroundColor(KluvsTheme.colors.content)
                    Spacer()
                    if let selected { AttendanceStatusChip(option: selected) }
                } else {
                    Text(String.ds("ds_attendance_question"))
                        .kluvsStyle(KluvsTheme.typography.label)
                        .foregroundColor(KluvsTheme.colors.content)
                    Spacer()
                    AttendanceControl(selected: selected, disabled: false, onSelect: onSelect)
                }
            }
            .padding(16)

            Rectangle().fill(KluvsTheme.colors.divider).frame(height: 1)

            if attendees.isEmpty {
                Text(String.ds(isPast ? "ds_attendance_nobody_answered" : "ds_attendance_be_first"))
                    .kluvsStyle(KluvsTheme.typography.caption, feature: true)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(16)
            } else {
                Button(action: onOpenRoster) {
                    HStack(spacing: 8) {
                        AvatarStack(
                            members: attendees.stackOrder.map { AvatarStackMember(id: $0.id, name: $0.name, avatarUrl: $0.avatarUrl, isOwn: $0.isOwn) },
                            size: 24 // component.attendance.stack-avatar: md
                        )
                        countText
                            .kluvsStyle(KluvsTheme.typography.caption)
                            .foregroundColor(KluvsTheme.colors.contentMuted)
                            .frame(maxWidth: .infinity, alignment: .leading)
                        Icon(type: .chevronRight, contentDescription: .ds("ds_attendance_open_roster"), tint: KluvsTheme.colors.contentMuted)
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


    /// "**5 going** · 2 maybe", or "**5 said yes** · 2 maybe" once past. Zero counts are left out.
    private var countText: Text {
        let going = attendees.filter { $0.option == .yes }.count
        let maybe = attendees.filter { $0.option == .maybe }.count
        let notGoing = attendees.filter { $0.option == .no }.count
        let rest: String = [
            maybe > 0 ? .ds("ds_attendance_count_maybe", maybe) : nil,
            notGoing > 0 ? .ds(isPast ? "ds_attendance_count_said_no" : "ds_attendance_count_not_going", notGoing) : nil
        ].compactMap { $0 }.joined(separator: " · ")

        guard going > 0 else { return Text(rest) }
        let goingText = Text(String.ds(isPast ? "ds_attendance_count_said_yes" : "ds_attendance_count_going", going))
            .fontWeight(.medium)
            .foregroundColor(KluvsTheme.colors.labelVariant)
        return rest.isEmpty ? goingText : goingText + Text(verbatim: " · \(rest)")
    }
}

/// Read-only answer chip for a past discussion, tinted like the matching RSVP segment.
private struct AttendanceStatusChip: View {
    let option: AttendanceOption

    var body: some View {
        Text({
            switch option {
            case .yes: String.ds("ds_attendance_yes")
            case .maybe: String.ds("ds_attendance_maybe")
            case .no: String.ds("ds_attendance_no")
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
