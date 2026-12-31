import SwiftUI

// design-system tokens.json § component.post
private let postAvatarSize: CGFloat = 40
private let postGap: CGFloat = 12
private let postPaddingV: CGFloat = 16

/// A member's post on a Board (design-system/docs/posts.md § 1): the author's avatar, then their
/// name, the sub line (handle · time · "edited") and the body. A body over six lines collapses
/// with "Read more", which expands it in place for good.
///
/// A post flagged `hasSpoilers` shows the `SpoilerCover` in place of its body until
/// `isSpoilerRevealed`; the name row stays visible either way. `menuItems` is the overflow
/// menu's actions; empty for no overflow at all. Mirrors Android's `Post`.
public struct Post: View {
    let author: PostAuthor
    let bodyText: String
    let timeLabel: String?
    let isEdited: Bool
    var hasSpoilers: Bool
    var isSpoilerRevealed: Bool
    var onRevealSpoiler: () -> Void
    var onHideSpoiler: () -> Void
    var isExpanded: Bool
    var onExpand: () -> Void
    var menuItems: [ActionMenuItem]

    public init(
        author: PostAuthor,
        body: String,
        timeLabel: String?,
        isEdited: Bool,
        hasSpoilers: Bool = false,
        isSpoilerRevealed: Bool = false,
        onRevealSpoiler: @escaping () -> Void = {},
        onHideSpoiler: @escaping () -> Void = {},
        isExpanded: Bool = false,
        onExpand: @escaping () -> Void = {},
        menuItems: [ActionMenuItem] = []
    ) {
        self.author = author
        self.bodyText = body
        self.timeLabel = timeLabel
        self.isEdited = isEdited
        self.hasSpoilers = hasSpoilers
        self.isSpoilerRevealed = isSpoilerRevealed
        self.onRevealSpoiler = onRevealSpoiler
        self.onHideSpoiler = onHideSpoiler
        self.isExpanded = isExpanded
        self.onExpand = onExpand
        self.menuItems = menuItems
    }

    public var body: some View {
        HStack(alignment: .top, spacing: postGap) {
            Avatar(name: author.name, avatarUrl: author.avatarUrl, size: postAvatarSize, memberId: author.id, isOwn: author.isOwn)
            VStack(alignment: .leading, spacing: 8) {
                HStack(alignment: .top) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(author.name)
                            .kluvsStyle(KluvsTheme.typography.label)
                            .foregroundColor(KluvsTheme.colors.content)
                        let subLine = postSubLine(handle: author.handle, timeLabel: timeLabel, isEdited: isEdited)
                        if !subLine.isEmpty {
                            Text(subLine)
                                .kluvsStyle(KluvsTheme.typography.caption)
                                .foregroundColor(KluvsTheme.colors.contentMuted)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    if !menuItems.isEmpty {
                        ActionMenu(items: menuItems, contentDescription: .ds("ds_post_options"))
                    }
                }

                if hasSpoilers && !isSpoilerRevealed {
                    SpoilerCover(onReveal: onRevealSpoiler)
                } else if hasSpoilers {
                    RevealedSpoiler(onHide: onHideSpoiler) {
                        ClampedText(text: bodyText, isExpanded: isExpanded, onExpand: onExpand)
                    }
                } else {
                    ClampedText(text: bodyText, isExpanded: isExpanded, onExpand: onExpand)
                }
            }
        }
        .padding(.vertical, postPaddingV)
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

#Preview {
    StatefulPostPreview()
}

private struct StatefulPostPreview: View {
    @State private var revealed = false
    @State private var expanded = false

    var body: some View {
        let ana = PostAuthor(id: "2", name: "Ana Ruiz", handle: "ana", avatarUrl: nil)
        ScrollView {
            VStack(spacing: 0) {
                Post(
                    author: PostAuthor(id: "1", name: "Me", handle: "me", avatarUrl: nil, isOwn: true),
                    body: "The desert chapters are the best part.",
                    timeLabel: "5m",
                    isEdited: true,
                    menuItems: [
                        ActionMenuItem(label: "Edit", action: { expanded = false }),
                        ActionMenuItem(label: "Delete", action: { expanded = false }, isDestructive: true),
                    ]
                )
                Rectangle().fill(KluvsTheme.colors.divider).frame(height: 1)
                Post(
                    author: ana,
                    body: (1...10).map { "Line \($0) of a long post about Arrakis." }.joined(separator: "\n"),
                    timeLabel: "3h",
                    isEdited: false,
                    isExpanded: expanded,
                    onExpand: { expanded = true }
                )
                Rectangle().fill(KluvsTheme.colors.divider).frame(height: 1)
                Post(
                    author: ana,
                    body: "Paul drinks the Water of Life.",
                    timeLabel: "Yesterday",
                    isEdited: false,
                    hasSpoilers: true,
                    isSpoilerRevealed: revealed,
                    onRevealSpoiler: { revealed = true },
                    onHideSpoiler: { revealed = false }
                )
            }
            .padding(.horizontal, 20)
        }
        .background(KluvsTheme.colors.background)
    }
}
