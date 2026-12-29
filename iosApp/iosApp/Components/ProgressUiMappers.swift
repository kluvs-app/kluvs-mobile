import Shared

extension Shared.ProgressLabel {
    /// "Finished", "42 of 169 pages" or "25% complete".
    var text: String {
        switch self {
        case let pages as Shared.ProgressLabel.Pages:
            return .localized("progress_pages_x_of_y", Int(pages.current), Int(pages.total))
        case let percent as Shared.ProgressLabel.Percent:
            return .localized("progress_percent_x", Int(percent.value))
        default:
            return String(localized: "progress_finished")
        }
    }
}
