import SwiftUI

/// The roster's grouped list (design-system/docs/attendance.md § 2): Going, Maybe and Not going,
/// each an Eyebrow with its count. Empty groups are left out; the member comes first in their
/// group, the rest by name.
struct AttendanceRoster: View {
    let attendees: [Attendee]

    var body: some View {
        VStack(alignment: .leading, spacing: 20) {
            ForEach(AttendanceOption.allCases, id: \.sortIndex) { option in
                let group = attendees
                    .filter { $0.option == option }
                    .sorted { lhs, rhs in
                        if lhs.isOwn != rhs.isOwn { return lhs.isOwn }
                        return lhs.name.localizedCaseInsensitiveCompare(rhs.name) == .orderedAscending
                    }
                if !group.isEmpty {
                    VStack(alignment: .leading, spacing: 12) {
                        Text("\(option.groupLabel) · \(group.count)".uppercased())
                            .kluvsStyle(KluvsTheme.typography.eyebrow)
                            .foregroundColor(KluvsTheme.colors.contentMuted)
                        ForEach(group) { RosterRow(attendee: $0) }
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private extension AttendanceOption {
    var groupLabel: String {
        switch self {
        case .yes: "Going"
        case .maybe: "Maybe"
        case .no: "Not going"
        }
    }
}

/// Member Row (design-system/docs/members.md § 1) without the role eyebrow.
private struct RosterRow: View {
    let attendee: Attendee

    var body: some View {
        HStack(spacing: 12) {
            // component.attendance.roster-avatar: lg
            Avatar(name: attendee.name, avatarUrl: attendee.avatarUrl, size: 40, memberId: attendee.id, isOwn: attendee.isOwn)
            VStack(alignment: .leading, spacing: 0) {
                Text(attendee.isOwn ? "\(attendee.name) (you)" : attendee.name)
                    .kluvsStyle(KluvsTheme.typography.label)
                    .foregroundColor(KluvsTheme.colors.content)
                if let handle = attendee.handle {
                    Text("@\(handle)")
                        .kluvsStyle(KluvsTheme.typography.finePrint)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                }
            }
        }
    }
}

public extension View {
    /// Presents the attendance roster in a bottom sheet titled "Attendance · N". It scrolls inside
    /// itself, has no actions, and closes by dragging it down or tapping outside. Mirrors Android's
    /// `AttendanceRosterSheet`.
    func attendanceRosterSheet(isPresented: Binding<Bool>, attendees: [Attendee]) -> some View {
        kluvsBottomSheet(isPresented: isPresented, header: "Attendance · \(attendees.count)") {
            // Hugs a short roster; a long one scrolls instead of growing past the screen.
            ViewThatFits(in: .vertical) {
                AttendanceRoster(attendees: attendees)
                ScrollView { AttendanceRoster(attendees: attendees) }
            }
        }
    }
}

#Preview {
    AttendanceRoster(attendees: [
        Attendee(id: "1", name: "Me", handle: "me", avatarUrl: nil, option: .yes, isOwn: true),
        Attendee(id: "2", name: "Ana Ruiz", handle: "ana", avatarUrl: nil, option: .yes, isOwn: false),
        Attendee(id: "3", name: "Ben Ko", handle: nil, avatarUrl: nil, option: .maybe, isOwn: false),
        Attendee(id: "4", name: "Cleo Park", handle: "cleo", avatarUrl: nil, option: .no, isOwn: false),
    ])
    .padding(24)
    .background(KluvsTheme.colors.bar)
}
