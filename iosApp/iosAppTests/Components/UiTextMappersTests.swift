import XCTest
import Shared
@testable import Kluvs

/// Swift can't tell when `TextKey.resolve()` misses a key, so a new `TextKey` is added here too.
final class UiTextMappersTests: XCTestCase {
    private let keys: [Shared.TextKey] = [
        Shared.TextKey.ProfileUpdated.shared,
        Shared.TextKey.PasswordUpdated.shared,
        Shared.TextKey.ClubCreated.shared,
        Shared.TextKey.ClubNameUpdated.shared,
        Shared.TextKey.ClubDeleted.shared,
        Shared.TextKey.ClubLeft.shared,
        Shared.TextKey.WelcomeToClub(clubName: "Trifecta"),
        Shared.TextKey.JoinPolicyUpdated.shared,
        Shared.TextKey.InviteLinkRotated.shared,
        Shared.TextKey.MemberRoleUpdated.shared,
        Shared.TextKey.MemberRemoved.shared,
        Shared.TextKey.OwnershipTransferred.shared,
        Shared.TextKey.SessionCreated.shared,
        Shared.TextKey.SessionUpdated.shared,
        Shared.TextKey.SessionDeleted.shared,
        Shared.TextKey.SessionEnded(creditedCount: nil),
        Shared.TextKey.ProgressUpdated.shared,
        Shared.TextKey.ReadJoined.shared,
        Shared.TextKey.ReadOptedOut.shared,
        Shared.TextKey.DiscussionCreated.shared,
        Shared.TextKey.DiscussionUpdated.shared,
        Shared.TextKey.DiscussionDeleted.shared,
        Shared.TextKey.AuthInvalidCredentials.shared,
        Shared.TextKey.AuthEmailNotConfirmed.shared,
        Shared.TextKey.AuthNoConnection.shared,
        Shared.TextKey.AuthRateLimitExceeded.shared,
        Shared.TextKey.AuthUserNotFound.shared,
        Shared.TextKey.AuthWeakPassword.shared,
        Shared.TextKey.AuthUserAlreadyExists.shared,
        Shared.TextKey.AuthAuthenticationFailed.shared,
        Shared.TextKey.AuthUnexpectedError.shared,
    ]

    func testEveryKeyResolvesToCopy() {
        for key in keys {
            let text = key.resolve()
            XCTAssertFalse(text.isEmpty, "\(key) has no branch in resolve()")
            // A key missing from the catalog comes back as the key itself
            XCTAssertNil(text.wholeMatch(of: /[a-z]+(_[a-z]+)+/), "\(text) is not in Localizable.xcstrings")
        }
    }

    func testRawIsShownAsIs() {
        XCTAssertEqual(Shared.UiText.Raw(text: "Out of %d stars").resolve(), "Out of %d stars")
    }

    func testValuesAreFilledIn() {
        XCTAssertEqual(Shared.TextKey.WelcomeToClub(clubName: "Trifecta").resolve(), "Welcome to Trifecta")
    }

    func testCountsPickTheirPluralForm() {
        XCTAssertEqual(Shared.TextKey.SessionEnded(creditedCount: 1).resolve(), "Session ended — 1 member credited")
        XCTAssertEqual(Shared.TextKey.SessionEnded(creditedCount: 3).resolve(), "Session ended — 3 members credited")
        XCTAssertEqual(String.localized("members_x", 1), "1 member")
        XCTAssertEqual(String.localized("members_x", 1200), "1200 members")
    }

    /// "0 of 1 discussion": the plural follows the total, not the first number.
    func testTwoCountsFollowTheTotal() {
        XCTAssertEqual(String.localized("discussions_x_of_y", 0, 1), "0 of 1 discussion")
        XCTAssertEqual(String.localized("discussions_x_of_y", 1, 2), "1 of 2 discussions")
        XCTAssertEqual(Shared.ProgressLabel.Pages(current: 42, total: 169).text, "42 of 169 pages")
    }
}
