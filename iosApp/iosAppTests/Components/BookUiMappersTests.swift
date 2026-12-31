import XCTest
import Shared
@testable import Kluvs

final class BookUiMappersTests: XCTestCase {
    private func author(bio: String? = "A bio", source: Shared.AuthorBioSource?, wikipediaUrl: String? = nil) -> Shared.Author {
        Shared.Author(name: "Ana Ruiz", description: nil, imageUrl: nil, bio: bio, bioSource: source, wikipediaUrl: wikipediaUrl, topBooks: [])
    }

    /// The links a reader can tap in a credit.
    private func links(_ markdown: String?) throws -> [String] {
        let text = try AttributedString(markdown: XCTUnwrap(markdown))
        return text.runs.compactMap { $0.link?.absoluteString }
    }

    func testWikipediaCreditLinksToTheArticleAndTheLicense() throws {
        let credit = author(source: .wikipedia, wikipediaUrl: "https://en.wikipedia.org/wiki/Ana_Ruiz_(writer)").bioCredit
        XCTAssertEqual(try links(credit), [
            "https://en.wikipedia.org/wiki/Ana_Ruiz_%28writer%29",
            "https://creativecommons.org/licenses/by-sa/4.0/",
        ])
    }

    func testKnowledgeGraphCreditAddsWikipediaOnlyWithItsLink() throws {
        XCTAssertEqual(try links(author(source: .knowledgeGraph).bioCredit).count, 1)
        XCTAssertEqual(try links(author(source: .knowledgeGraph, wikipediaUrl: "https://en.wikipedia.org/wiki/Ana").bioCredit).count, 3)
    }

    func testNoCreditWithoutABioOrItsSource() {
        XCTAssertNil(author(bio: nil, source: .wikipedia).bioCredit)
        XCTAssertNil(author(source: nil).bioCredit)
    }
}
