import SwiftUI

/// The Composer trigger at the top of a Board (design-system/docs/posts.md § 4): the member's own
/// avatar and "Share a thought about this discussion…" on a card block. Tapping it opens the
/// composer sheet. `author` is nil while the member isn't known (the avatar is left out).
/// Mirrors Android's `ComposerTrigger`.
public struct ComposerTrigger: View {
    let author: PostAuthor?
    let onTap: () -> Void

    public init(author: PostAuthor?, onTap: @escaping () -> Void) {
        self.author = author
        self.onTap = onTap
    }

    public var body: some View {
        Button(action: onTap) {
            HStack(spacing: 12) {
                if let author {
                    // avatar md
                    Avatar(name: author.name, avatarUrl: author.avatarUrl, size: 24, memberId: author.id, isOwn: true)
                }
                Text("Share a thought about this discussion…")
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.placeholder)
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
        }
        .padding(20)
        .background(KluvsTheme.colors.background)
    }
}
