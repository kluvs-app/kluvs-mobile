import Foundation
import Shared

extension Shared.Kotlinx_datetimeLocalDateTime {
    /// "January 5, 2027 at 7:00 PM".
    var dateTimeText: String { .localized("date_at_time_x", date.dateText(), timeText()) }

    /// "7:00 PM", or "19:00" when the phone uses a 24-hour clock.
    func timeText(locale: Locale = .autoupdatingCurrent) -> String {
        let time = DateComponents(year: 1970, month: 1, day: 1, hour: Int(hour), minute: Int(minute))
        return time.utcText(.dateTime.hour().minute().locale(locale))
    }
}

extension Shared.Kotlinx_datetimeLocalDate {
    /// "January 5, 2027", or the parts of the date in `format`.
    func dateText(
        _ format: Date.FormatStyle = .dateTime.month(.wide).day().year(),
        locale: Locale = .autoupdatingCurrent
    ) -> String {
        DateComponents(year: Int(year), month: Int(month.ordinal) + 1, day: Int(day)).utcText(format.locale(locale))
    }
}

private extension DateComponents {
    /// Built and formatted in UTC, so a time the phone's own time zone skips can't shift.
    func utcText(_ format: Date.FormatStyle) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = .gmt
        guard let date = calendar.date(from: self) else { return "" }
        var format = format
        format.timeZone = .gmt
        return date.formatted(format)
    }
}
