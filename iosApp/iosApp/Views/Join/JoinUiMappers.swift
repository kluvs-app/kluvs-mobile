import Shared

extension Shared.InvitePreview {
    /// "12 members", with " · since 2019" when the club's founding year is known.
    var countLine: String {
        let members = String.localized("members_x", Int(memberCount))
        guard let foundedYear else { return members }
        return .localized("join_members_since_x", members, String(foundedYear.intValue))
    }
}

extension Shared.NextDiscussionInfo {
    /// "Today at 7:00 PM", "Tomorrow at 7:00 PM", or the full date and time.
    var whenText: String {
        switch daysAway {
        case 0: .localized("join_today_at_x", date.timeText())
        case 1: .localized("join_tomorrow_at_x", date.timeText())
        default: date.dateTimeText
        }
    }

    /// "Next discussion" within a day, otherwise "Next discussion · in 5 days".
    var hintText: String {
        daysAway <= 1 ? String(localized: "join_next_discussion") : .localized("join_next_discussion_in_x", Int(daysAway))
    }
}
