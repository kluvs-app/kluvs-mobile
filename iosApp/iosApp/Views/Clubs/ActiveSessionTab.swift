import SwiftUI
import Shared
import DesignSystem

struct ActiveSessionTab: View {
    let sessionDetails: Shared.ActiveSessionDetails?
    var userRole: Shared.Role? = nil
    var onCreateSession: () -> Void = {}
    var onCreateDiscussion: () -> Void = {}
    var onEditDiscussion: (String) -> Void = { _ in }
    var onDeleteDiscussion: (String) -> Void = { _ in }
    var onOpenDiscussion: (String) -> Void = { _ in }

    private var isOwner: Bool { userRole == .owner }
    private var isAdminOrAbove: Bool { userRole == .owner || userRole == .admin }

    var body: some View {
        // A ScrollView also proposes unbounded height to its content, so it can't be a shared
        // wrapper around these whole-tab EmptyStates without them getting stuck at their own
        // small intrinsic size — only the actual discussion list scrolls.
        Group {
            if let session = sessionDetails {
                if session.discussions.isEmpty {
                    EmptyState(
                        heading: String(localized: "discussions_empty_heading"),
                        body: String(localized: "discussions_empty_body"),
                        illustration: .emptyDiscussions
                    ) {
                        if isAdminOrAbove {
                            SecondaryButton(text: String(localized: "button_add_discussion"), action: onCreateDiscussion)
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                } else {
                    ScrollView {
                        VStack(alignment: .leading, spacing: 0) {
                            HStack {
                                Text(String.localized("discussions_scheduled_x", session.discussions.count))
                                    .kluvsStyle(KluvsTheme.typography.title.small, feature: true)
                                    .foregroundColor(KluvsTheme.colors.contentMuted)
                                Spacer()
                                if isAdminOrAbove {
                                    SecondaryButton(text: String(localized: "add_discussion"), action: onCreateDiscussion)
                                }
                            }
                            .padding(.bottom, 12)

                            ForEach(Array(session.discussions.enumerated()), id: \.offset) { index, discussion in
                                DiscussionTimelineItem(
                                    discussion: discussion,
                                    isFirst: index == 0,
                                    isLast: index == session.discussions.count - 1,
                                    showAdminActions: isAdminOrAbove,
                                    onEdit: { onEditDiscussion(discussion.id) },
                                    onDelete: { onDeleteDiscussion(discussion.id) },
                                    onOpen: { onOpenDiscussion(discussion.id) }
                                )
                            }
                        }
                        .padding(16)
                    }
                }
            } else {
                EmptyState(
                    heading: String(localized: "discussions_no_session_heading"),
                    body: String(localized: isOwner ? "discussions_no_session_body_owner" : "discussions_no_session_body"),
                    illustration: .emptyDiscussions
                )
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
    }
}

// MARK: - Discussion Timeline Item
struct DiscussionTimelineItem: View {
    let discussion: Shared.DiscussionTimelineItemInfo
    let isFirst: Bool
    let isLast: Bool
    var showAdminActions: Bool = false
    var onEdit: () -> Void = {}
    var onDelete: () -> Void = {}
    var onOpen: () -> Void = {}

    // A dot/line is "lit" (copper) once its discussion is past or is the current
    // next one — this is what makes the rail read as a continuous copper thread
    // through completed items.
    private var isLit: Bool { discussion.isPast || discussion.isNext }
    private var litLineColor: Color { KluvsTheme.colors.accent.opacity(0.4) }
    private var neutralLineColor: Color { KluvsTheme.colors.cardAlt }

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            // Rail: stretches to the row's actual height (whatever the content
            // column ends up needing) so the connecting line never falls short.
            VStack(spacing: 0) {
                // Fixed offset down to the dot — lit if this discussion itself is
                // past/next (the line leading in from a completed/current dot above).
                if !isFirst {
                    Rectangle()
                        .fill(isLit ? litLineColor : neutralLineColor)
                        .frame(width: 2, height: 38)
                } else {
                    Spacer().frame(height: 38)
                }

                dot

                // Fills the rest of the row's height, down to the next dot — lit
                // only if this discussion is past; the line out of "next" stays neutral.
                Rectangle()
                    .fill(isLast ? Color.clear : (discussion.isPast ? litLineColor : neutralLineColor))
                    .frame(width: 2)
                    .frame(maxHeight: .infinity)
            }
            .frame(width: 32)
            .frame(maxHeight: .infinity)

            // Discussion content
            HStack(alignment: .top) {
                VStack(alignment: .leading, spacing: 4) {
                    if discussion.isNext {
                        Text(String(localized: "up_next_eyebrow").uppercased())
                            .kluvsStyle(KluvsTheme.typography.eyebrow)
                            .foregroundColor(KluvsTheme.colors.accent)
                    }
                    Text(discussion.title)
                        .kluvsStyle(discussion.isNext ? KluvsTheme.typography.title.medium : KluvsTheme.typography.title.small)
                        .foregroundColor(KluvsTheme.colors.content)

                    HStack(spacing: 2) {
                        IconType.location.image
                        Text(discussion.location ?? String(localized: "discussion_location_tbd"))
                            .kluvsStyle(KluvsTheme.typography.body.medium)
                    }
                    .foregroundColor(KluvsTheme.colors.contentMuted)

                    Text(discussion.date)
                        .kluvsStyle(KluvsTheme.typography.body.medium)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                }
                .padding(.vertical, 12)
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentShape(Rectangle())
                .onTapGesture(perform: onOpen)

                if showAdminActions {
                    ActionMenu(items: [
                        ActionMenuItem(label: String(localized: "button_edit"), action: onEdit),
                        ActionMenuItem(label: String(localized: "button_delete"), action: onDelete, isDestructive: true),
                    ])
                }
            }
        }
        .opacity(discussion.isPast ? 0.5 : 1.0)
    }

    @ViewBuilder
    private var dot: some View {
        ZStack {
            if discussion.isNext {
                Circle()
                    .fill(KluvsTheme.colors.accent.opacity(0.10))
                    .frame(width: 34, height: 34)
            }
            ZStack {
                Circle()
                    .fill(dotFillColor)
                    .frame(width: discussion.isNext ? 24 : 16, height: discussion.isNext ? 24 : 16)
                if !discussion.isPast && !discussion.isNext {
                    Circle()
                        .strokeBorder(KluvsTheme.colors.divider, lineWidth: 1)
                        .frame(width: 16, height: 16)
                }
                if discussion.isPast {
                    // .check is a custom asset (ic_check), not an SF Symbol — `.font()`
                    // only resizes SF Symbols, so it was a no-op here and the glyph rendered at
                    // its native intrinsic size instead of the intended tiny size. `Icon` is
                    // resizable and matches Android's 10dp mark inside its 16dp dot.
                    Icon(type: .check, contentDescription: nil, tint: KluvsTheme.colors.background)
                        .frame(width: 10, height: 10)
                }
            }
        }
    }

    private var dotFillColor: Color {
        if discussion.isPast { return KluvsTheme.colors.disabled }
        if discussion.isNext { return KluvsTheme.colors.accent }
        return .clear
    }
}

#Preview("No session — owner") {
    ActiveSessionTab(sessionDetails: nil, userRole: .owner)
        .background(KluvsTheme.colors.background)
}

#Preview("No session — member") {
    ActiveSessionTab(sessionDetails: nil, userRole: .member)
        .background(KluvsTheme.colors.background)
}

#Preview("No discussions — admin") {
    ActiveSessionTab(sessionDetails: previewSessionWithoutDiscussions, userRole: .admin)
        .background(KluvsTheme.colors.background)
}

#Preview("No discussions — member") {
    ActiveSessionTab(sessionDetails: previewSessionWithoutDiscussions, userRole: .member)
        .background(KluvsTheme.colors.background)
}

private let previewSessionWithoutDiscussions = Shared.ActiveSessionDetails(
    sessionId: "0",
    book: Shared.BookInfo(title: "1984", author: "George Orwell", year: "1948", pageCount: nil, imageUrl: nil),
    dueDate: "January 1st, 2030",
    rawDueDate: nil,
    discussions: [],
    bookId: "b0",
    participants: []
)
