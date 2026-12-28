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

extension AttendanceOption {
    /// A roster group's heading.
    var groupLabel: String {
        switch self {
        case .yes: .ds("ds_attendance_group_going")
        case .maybe: .ds("ds_attendance_group_maybe")
        case .no: .ds("ds_attendance_group_not_going")
        }
    }
}

extension Array where Element == Attendee {
    /// The member first when they've answered, then Going, Maybe, Not going.
    var stackOrder: [Attendee] {
        sorted { lhs, rhs in
            if lhs.isOwn != rhs.isOwn { return lhs.isOwn }
            return lhs.option.sortIndex < rhs.option.sortIndex
        }
    }
}
