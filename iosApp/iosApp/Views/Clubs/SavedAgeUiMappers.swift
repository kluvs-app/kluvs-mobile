import Foundation
import Shared

extension Shared.SavedAge {
    /// A note's age, read after "Saved · ": "just now", "5m", "Yesterday", "Dec 4".
    var noteAge: String {
        self is Shared.SavedAge.JustNow ? String(localized: "age_just_now") : postTime
    }

    /// A Board entry's time, on its own: "Just now", "5m", "3h", "Yesterday", "Dec 4, 2025".
    var postTime: String {
        switch self {
        case let minutes as Shared.SavedAge.Minutes: return .localized("age_minutes_x", Int(minutes.count))
        case let hours as Shared.SavedAge.Hours: return .localized("age_hours_x", Int(hours.count))
        case is Shared.SavedAge.Yesterday: return String(localized: "age_yesterday")
        case let onDate as Shared.SavedAge.OnDate: return onDate.dateText
        default: return String(localized: "age_just_now_capitalized")
        }
    }
}

private extension Shared.SavedAge.OnDate {
    var dateText: String {
        let components = DateComponents(year: Int(date.year), month: Int(date.month.ordinal) + 1, day: Int(date.day))
        guard let day = Calendar(identifier: .gregorian).date(from: components) else { return "" }
        let format = Date.FormatStyle.dateTime.month(.abbreviated).day()
        return day.formatted(isThisYear ? format : format.year())
    }
}
