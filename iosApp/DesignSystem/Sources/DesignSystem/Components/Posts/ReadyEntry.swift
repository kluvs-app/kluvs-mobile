import SwiftUI

// design-system tokens.json § component.ready-entry
private let readyAvatarSize: CGFloat = 24
private let readyPaddingV: CGFloat = 12
private let readyCheckSize: CGFloat = 16

/// The one-line notice a member's "I'm ready" toggle adds to a Board (design-system/docs/posts.md
/// § 3): avatar, "{First name} is ready for this discussion" ("You are ready…" for the member's
/// own), a success check and the time. Lighter than a post on purpose, and never has an overflow
/// menu. `isPast` switches it to past tense ("was ready" / "You were ready"). Mirrors Android's
/// `ReadyEntry`.
public struct ReadyEntry: View {
    let author: PostAuthor
    let timeLabel: String?
    let isPast: Bool

    public init(author: PostAuthor, timeLabel: String?, isPast: Bool) {
        self.author = author
        self.timeLabel = timeLabel
        self.isPast = isPast
    }

    /// The sentence with its name highlighted. The name can sit anywhere in a translated sentence.
    private var sentence: Text {
        let text = author.readySentence(isPast: isPast)
        guard let name = text.range(of: author.readyName) else { return muted(text) }
        return muted(text[..<name.lowerBound])
            + Text(text[name])
                .fontWeight(.medium)
                .foregroundColor(KluvsTheme.colors.labelVariant)
            + muted(text[name.upperBound...])
    }

    private func muted(_ text: some StringProtocol) -> Text {
        Text(text)
            .italic()
            .foregroundColor(KluvsTheme.colors.contentMuted)
    }

    public var body: some View {
        HStack(spacing: 8) {
            Avatar(name: author.name, avatarUrl: author.avatarUrl, size: readyAvatarSize, memberId: author.id, isOwn: author.isOwn)
            HStack(spacing: 6) {
                sentence
                    .kluvsStyle(KluvsTheme.typography.caption)
                Icon(type: .check, contentDescription: nil, tint: KluvsTheme.colors.success)
                    .frame(width: readyCheckSize, height: readyCheckSize)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            if let timeLabel {
                Text(timeLabel)
                    .kluvsStyle(KluvsTheme.typography.finePrint)
                    .foregroundColor(KluvsTheme.colors.placeholder)
            }
        }
        .padding(.vertical, readyPaddingV)
        .accessibilityElement(children: .combine)
    }
}

#Preview {
    VStack(spacing: 0) {
        ReadyEntry(author: PostAuthor(id: "2", name: "Ana Ruiz", handle: "ana", avatarUrl: nil), timeLabel: "2h", isPast: false)
        ReadyEntry(author: PostAuthor(id: "1", name: "Me", handle: "me", avatarUrl: nil, isOwn: true), timeLabel: "Just now", isPast: false)
        ReadyEntry(author: PostAuthor(id: "3", name: "Ben Ko", handle: "ben", avatarUrl: nil), timeLabel: "Dec 4", isPast: true)
    }
    .padding(.horizontal, 20)
    .background(KluvsTheme.colors.background)
}
