import Foundation

/// The member behind a Board entry, for `Post`, `ReadyEntry` and `ComposerTrigger`. Hollow: no
/// domain types. `isOwn` is the signed-in member: the avatar uses the own-user color, and a Ready
/// entry reads "You are ready…". Mirrors Android's `PostAuthor`.
public struct PostAuthor: Equatable {
    public let id: String
    public let name: String
    public let handle: String?
    public let avatarUrl: String?
    public let isOwn: Bool

    public init(id: String, name: String, handle: String?, avatarUrl: String?, isOwn: Bool = false) {
        self.id = id
        self.name = name
        self.handle = handle
        self.avatarUrl = avatarUrl
        self.isOwn = isOwn
    }
}

/// `component.post.clamp-lines`: body lines shown before "Read more".
let postClampLines = 6

/// A post's sub line: handle · time · "edited", leaving out what's missing.
func postSubLine(handle: String?, timeLabel: String?, isEdited: Bool) -> String {
    [handle.map { "@\($0)" }, timeLabel, isEdited ? .ds("ds_post_edited") : nil]
        .compactMap { $0 }
        .joined(separator: " · ")
}

extension PostAuthor {
    /// Who a Ready entry is about: "You", or the member's first name.
    var readyName: String {
        if isOwn { return .ds("ds_ready_you") }
        return String(name.trimmingCharacters(in: .whitespaces).split(separator: " ").first ?? "")
    }

    /// A Ready entry's sentence about `readyName`, in the past tense once the discussion has happened.
    func readySentence(isPast: Bool) -> String {
        switch (isOwn, isPast) {
        case (true, true): .ds("ds_ready_own_past", readyName)
        case (true, false): .ds("ds_ready_own", readyName)
        case (false, true): .ds("ds_ready_other_past", readyName)
        case (false, false): .ds("ds_ready_other", readyName)
        }
    }
}
