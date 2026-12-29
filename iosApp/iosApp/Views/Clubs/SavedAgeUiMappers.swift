import Foundation
import Shared

extension Shared.SavedAge {
    /// A note's age, read after "Saved · ": "just now", "5m", "Yesterday", "Dec 4".
    var noteAge: String {
        self is Shared.SavedAge.JustNow ? String(localized: "age_just_now") : postTime
    }

    /// A Board entry's time, on its own: "Just now", "5m", "3h", "Yesterday", "Dec 4, 2025".
    var postTime: String {
        let monthAndDay = Date.FormatStyle.dateTime.month(.abbreviated).day()
        switch self {
        case let minutes as Shared.SavedAge.Minutes: return .localized("age_minutes_x", Int(minutes.count))
        case let hours as Shared.SavedAge.Hours: return .localized("age_hours_x", Int(hours.count))
        case is Shared.SavedAge.Yesterday: return String(localized: "age_yesterday")
        case let onDate as Shared.SavedAge.OnDate: return onDate.date.dateText(onDate.isThisYear ? monthAndDay : monthAndDay.year())
        default: return String(localized: "age_just_now_capitalized")
        }
    }
}
