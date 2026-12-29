import Foundation
import Shared

extension Shared.ShelfStatus {
    var label: String {
        switch self {
        case .currentlyReading: String(localized: "shelf_currently_reading")
        case .read: String(localized: "shelf_read")
        case .wantToRead: String(localized: "shelf_want_to_read")
        default: String(localized: "shelf_not_finished")
        }
    }
}

extension KotlinInt {
    /// "1937", or "380 BCE" for a negative year. Never grouped ("1,937").
    var bookYearText: String {
        intValue < 0 ? .localized("book_year_bce_x", String(-intValue)) : String(intValue)
    }
}

struct DetailRowData: Identifiable {
    let id: String
    let label: String
    let value: String
}

// `year`/`pageCount` bridge as boxed `KotlinInt` (an NSNumber subclass); interpolating them
// directly invokes NSNumber's locale-aware `description` (e.g. "2,025"), so pull out `.intValue`
// first for a plain digit string.
extension Shared.Book {
    /// "George Orwell · 1949 · 328 pages · Secker & Warburg", without the parts the book doesn't have.
    func metaLine(volumeInfo: Shared.BookVolumeInfo?) -> String {
        var parts: [String] = [author]
        if let year { parts.append(year.bookYearText) }
        if let pageCount { parts.append(.localized("pages_x", pageCount.intValue)) }
        if let publisher = volumeInfo?.publisher { parts.append(publisher) }
        return parts.joined(separator: " · ")
    }

    /// Each detail the book has, with its label.
    func detailRows(volumeInfo: Shared.BookVolumeInfo?) -> [DetailRowData] {
        var rows: [DetailRowData] = []
        if let year {
            rows.append(DetailRowData(id: "published", label: String(localized: "book_field_published"), value: year.bookYearText))
        }
        if let pageCount {
            rows.append(DetailRowData(id: "pages", label: String(localized: "book_field_pages"), value: "\(pageCount.intValue)"))
        }
        if let publisher = volumeInfo?.publisher {
            rows.append(DetailRowData(id: "publisher", label: String(localized: "book_field_publisher"), value: publisher))
        }
        let isbn = volumeInfo?.isbn13 ?? volumeInfo?.isbn10 ?? self.isbn
        if let isbn {
            rows.append(DetailRowData(id: "isbn", label: String(localized: "book_field_isbn"), value: isbn))
        }
        if let language = volumeInfo?.language {
            rows.append(DetailRowData(id: "language", label: String(localized: "book_field_language"), value: displayLanguage(language)))
        }
        if let edition {
            rows.append(DetailRowData(id: "edition", label: String(localized: "book_field_edition"), value: edition))
        }
        return rows
    }
}

/// The language's name in the device's language, or `code` itself when it has none.
private func displayLanguage(_ code: String) -> String {
    Locale.current.localizedString(forLanguageCode: code) ?? code
}
