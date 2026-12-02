import SwiftUI

/// The Composer trigger at the top of a Board (design-system/docs/posts.md § 4): the member's own
/// avatar and "Share a thought about this discussion…" on a card block. Tapping it opens the
/// composer sheet. `author` is nil while the member isn't known (the avatar is left out). While a
/// `draft` exists, it shows the start of the draft in place of the placeholder: one line,
/// truncated with an ellipsis. Mirrors Android's `ComposerTrigger`.
public struct ComposerTrigger: View {
    let author: PostAuthor?
    let draft: String
    let onTap: () -> Void

    public init(author: PostAuthor?, draft: String = "", onTap: @escaping () -> Void) {
        self.author = author
        self.draft = draft
        self.onTap = onTap
    }

    /// The draft on one line: line breaks become spaces, so the ellipsis shows there's more.
    private var draftLine: String {
        draft.split(whereSeparator: \.isWhitespace).joined(separator: " ")
    }

    public var body: some View {
        Button(action: onTap) {
            HStack(spacing: 12) {
                if let author {
                    // avatar md
                    Avatar(name: author.name, avatarUrl: author.avatarUrl, size: 24, memberId: author.id, isOwn: true)
                }
                Group {
                    if draftLine.isEmpty {
                        Text("Share a thought about this discussion…")
                    } else {
                        Text(draftLine)
                    }
                }
                .kluvsStyle(KluvsTheme.typography.body.medium)
                .foregroundColor(KluvsTheme.colors.placeholder)
                .lineLimit(1)
                .truncationMode(.tail)
                Spacer(minLength: 0)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .background(KluvsTheme.colors.card)
            .clipShape(RoundedRectangle(cornerRadius: 12))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

#Preview {
    StatefulComposerTriggerPreview()
}

private struct StatefulComposerTriggerPreview: View {
    @State private var taps = 0

    var body: some View {
        VStack(spacing: 12) {
            ComposerTrigger(author: PostAuthor(id: "1", name: "Me", handle: "me", avatarUrl: nil, isOwn: true), onTap: { taps += 1 })
            ComposerTrigger(author: nil, onTap: { taps += 1 })
            ComposerTrigger(
                author: PostAuthor(id: "1", name: "Me", handle: "me", avatarUrl: nil, isOwn: true),
                draft: "The desert chapters are the best part of the whole book,\nand here's why.",
                onTap: { taps += 1 }
            )
        }
        .padding(20)
        .background(KluvsTheme.colors.background)
    }
}
