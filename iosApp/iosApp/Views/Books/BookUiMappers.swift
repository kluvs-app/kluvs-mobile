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
    func metaLine(publisher: String?) -> String {
        var parts: [String] = [author]
        if let year { parts.append(year.bookYearText) }
        if let pageCount { parts.append(.localized("pages_x", pageCount.intValue)) }
        if let publisher { parts.append(publisher) }
        return parts.joined(separator: " · ")
    }
}

extension Shared.BookDetail {
    /// Each detail the book has, with its label.
    var detailRows: [DetailRowData] {
        var rows: [DetailRowData] = []
        if let year = book.year {
            rows.append(DetailRowData(id: "published", label: String(localized: "book_field_published"), value: year.bookYearText))
        }
        if let pageCount = book.pageCount {
            rows.append(DetailRowData(id: "pages", label: String(localized: "book_field_pages"), value: "\(pageCount.intValue)"))
        }
        if let publisher {
            rows.append(DetailRowData(id: "publisher", label: String(localized: "book_field_publisher"), value: publisher))
        }
        if let isbn {
            rows.append(DetailRowData(id: "isbn", label: String(localized: "book_field_isbn"), value: isbn))
        }
        if let language {
            rows.append(DetailRowData(id: "language", label: String(localized: "book_field_language"), value: displayLanguage(language)))
        }
        if let edition = book.edition {
            rows.append(DetailRowData(id: "edition", label: String(localized: "book_field_edition"), value: edition))
        }
        return rows
    }

    /// Where the book's data comes from, as Markdown.
    var dataCredit: String {
        guard let hardcoverUrl else { return String(localized: "book_credit_google_books") }
        return .localized("book_credit_hardcover_x", markdownLink(hardcoverUrl))
    }
}

extension Shared.Author {
    /// Where the bio comes from, as Markdown. Nil when there's no bio to credit.
    var bioCredit: String? {
        guard bio != nil, let bioSource else { return nil }
        switch bioSource {
        case .hardcover:
            return String(localized: "author_credit_hardcover")
        case .wikipedia:
            return .localized("author_credit_wikipedia_x", markdownLink(wikipediaUrl ?? "https://www.wikipedia.org"))
        case .knowledgeGraph:
            guard let wikipediaUrl else { return String(localized: "author_credit_knowledge_graph") }
            return .localized("author_credit_knowledge_graph_x", markdownLink(wikipediaUrl))
        default:
            return nil
        }
    }
}

/// A URL that can go inside a Markdown link: parentheses, common in Wikipedia's, would end it early.
private func markdownLink(_ url: String) -> String {
    url.replacingOccurrences(of: "(", with: "%28").replacingOccurrences(of: ")", with: "%29")
}

/// The language's name in the device's language, or `code` itself when it has none.
private func displayLanguage(_ code: String) -> String {
    Locale.current.localizedString(forLanguageCode: code) ?? code
}
