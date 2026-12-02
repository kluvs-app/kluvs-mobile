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
    [handle.map { "@\($0)" }, timeLabel, isEdited ? "edited" : nil]
        .compactMap { $0 }
        .joined(separator: " · ")
}

/// A Ready entry's sentence, split around the name: "{First name}" + " is ready for this
/// discussion", "You" + " are ready…", and the past tense once the discussion has happened.
func readyEntryText(author: PostAuthor, isPast: Bool) -> (name: String, rest: String) {
    let name = author.isOwn
        ? "You"
        : String(author.name.trimmingCharacters(in: .whitespaces).split(separator: " ").first ?? "")
    let verb: String
    switch (author.isOwn, isPast) {
    case (true, true): verb = "were"
    case (true, false): verb = "are"
    case (false, true): verb = "was"
    case (false, false): verb = "is"
    }
    return (name, " \(verb) ready for this discussion")
}
