import XCTest
import Shared
@testable import Kluvs

final class DateUiMappersTests: XCTestCase {
    private let date = Shared.Kotlinx_datetimeLocalDate(year: 2026, month: 1, day: 5)
    private let us = Locale(identifier: "en_US")

    private func at(_ hour: Int32, _ minute: Int32 = 0) -> Shared.Kotlinx_datetimeLocalDateTime {
        Shared.Kotlinx_datetimeLocalDateTime(year: 2026, month: 1, day: 5, hour: hour, minute: minute, second: 0, nanosecond: 0)
    }

    /// iOS puts a narrow space before AM and PM.
    private func plainSpaces(_ text: String) -> String {
        text.replacingOccurrences(of: "\u{202F}", with: " ")
    }

    func testUSEnglishDates() {
        XCTAssertEqual(date.dateText(locale: us), "January 5, 2026")
        XCTAssertEqual(date.dateText(.dateTime.month(.abbreviated).day().year(), locale: us), "Jan 5, 2026")
        XCTAssertEqual(date.dateText(.dateTime.month(.abbreviated).day(), locale: us), "Jan 5")
    }

    func testDatesFollowTheLanguage() {
        XCTAssertEqual(date.dateText(locale: Locale(identifier: "es_ES")), "5 de enero de 2026")
        XCTAssertEqual(date.dateText(locale: Locale(identifier: "de_DE")), "5. Januar 2026")
    }

    func testTimesFollowTheClock() {
        var components = Locale.Components(locale: us)
        components.hourCycle = .zeroToTwentyThree

        XCTAssertEqual(at(19).timeText(locale: Locale(components: components)), "19:00")
        XCTAssertEqual(plainSpaces(at(19).timeText(locale: us)), "7:00 PM")
        XCTAssertEqual(plainSpaces(at(0).timeText(locale: us)), "12:00 AM")
        XCTAssertEqual(plainSpaces(at(12).timeText(locale: us)), "12:00 PM")
        XCTAssertEqual(plainSpaces(at(9, 30).timeText(locale: us)), "9:30 AM")
    }

    func testCopyJoinsTheValues() {
        XCTAssertEqual(String.localized("date_at_time_x", "January 5, 2026", "7:00 PM"), "January 5, 2026 at 7:00 PM")
    }

    func testBookYears() {
        XCTAssertEqual(KotlinInt(int: 1937).bookYearText, "1937")
        XCTAssertEqual(KotlinInt(int: -380).bookYearText, "380 BCE")
        XCTAssertEqual(KotlinInt(int: -2100).bookYearText, "2100 BCE")
    }
}
