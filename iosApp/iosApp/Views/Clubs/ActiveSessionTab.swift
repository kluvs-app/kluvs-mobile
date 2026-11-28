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
    var onOpenNote: (String) -> Void = { _ in }
    var discussionRosters: [String: Shared.AttendanceRoster] = [:]
    var onLoadAttendanceRoster: (String) -> Void = { _ in }
    var onSetAttendance: (String, Shared.AttendanceStatus) -> Void = { _, _ in }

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
                        heading: "No discussions scheduled.",
                        body: "Once a discussion is set, it'll show up here.",
                        illustration: .emptyDiscussions
                    ) {
                        if isAdminOrAbove {
                            SecondaryButton(text: "Add Discussion", action: onCreateDiscussion)
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                } else {
                    ScrollView {
                        VStack(alignment: .leading, spacing: 0) {
                            HStack {
                                Text("\(session.discussions.count) scheduled")
                                    .kluvsStyle(KluvsTheme.typography.title.small, feature: true)
                                    .foregroundColor(KluvsTheme.colors.contentMuted)
                                Spacer()
                                if isAdminOrAbove {
                                    SecondaryButton(text: "+ Add", action: onCreateDiscussion)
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
                                    onOpenNote: { onOpenNote(discussion.id) },
                                    attendanceRoster: discussionRosters[discussion.id],
                                    onLoadRoster: { onLoadAttendanceRoster(discussion.id) },
                                    onSetAttendance: { status in onSetAttendance(discussion.id, status) }
                                )
                            }
                        }
                        .padding(16)
                    }
                }
            } else {
                EmptyState(
                    heading: "Nothing to discuss yet.",
                    body: isOwner
                        ? "Once a session starts, you can schedule discussions and track RSVPs here."
                        : "Once a session starts, its discussions will show up here.",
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
    var onOpenNote: () -> Void = {}
    var attendanceRoster: Shared.AttendanceRoster? = nil
    var onLoadRoster: () -> Void = {}
    var onSetAttendance: (Shared.AttendanceStatus) -> Void = { _ in }

    // A dot/line is "lit" (copper) once its discussion is past or is the current
    // next one — this is what makes the rail read as a continuous copper thread
    // through completed items.
    private var isLit: Bool { discussion.isPast || discussion.isNext }
    private var litLineColor: Color { KluvsTheme.colors.accent.opacity(0.4) }
    private var neutralLineColor: Color { KluvsTheme.colors.cardAlt }

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            // Rail: stretches to the row's actual height (whatever the content
            // column ends up needing, attendance pill included) so the connecting
            // line never falls short.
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
                        Text("UP NEXT")
                            .kluvsStyle(KluvsTheme.typography.eyebrow)
                            .foregroundColor(KluvsTheme.colors.accent)
                    }
                    Text(discussion.title)
                        .kluvsStyle(discussion.isNext ? KluvsTheme.typography.title.medium : KluvsTheme.typography.title.small)
                        .foregroundColor(KluvsTheme.colors.content)

                    HStack(spacing: 2) {
                        IconType.location.image
                            .font(.caption)
                        Text(discussion.location)
                            .kluvsStyle(KluvsTheme.typography.body.medium)
                    }
                    .foregroundColor(KluvsTheme.colors.contentMuted)

                    Text(discussion.date)
                        .kluvsStyle(KluvsTheme.typography.body.medium)
                        .foregroundColor(KluvsTheme.colors.contentMuted)

                    if let attendanceRoster {
                        AttendanceControl(
                            counts: [
                                .yes: attendanceRoster.responses.filter { $0.status == .yes }.count,
                                .maybe: attendanceRoster.responses.filter { $0.status == .maybe }.count,
                                .no: attendanceRoster.responses.filter { $0.status == .no }.count,
                            ],
                            selected: attendanceRoster.myStatus?.toOption,
                            disabled: discussion.isPast,
                            onSelect: { onSetAttendance($0.toDomain) }
                        )
                        .padding(.top, 4)
                    }
                }
                .padding(.vertical, 12)
                .frame(maxWidth: .infinity, alignment: .leading)

                VStack(alignment: .center, spacing: 0) {
                    if showAdminActions {
                        ActionMenu(items: [
                            ActionMenuItem(label: "Edit", action: onEdit),
                            ActionMenuItem(label: "Delete", action: onDelete, isDestructive: true),
                        ])
                    }

                    IconButton(
                        type: .editNote,
                        contentDescription: "Discussion note",
                        action: onOpenNote,
                        tint: KluvsTheme.colors.contentMuted,
                        iconSize: 20
                    )
                }
            }
        }
        .opacity(discussion.isPast ? 0.5 : 1.0)
        .task(id: discussion.id) { onLoadRoster() }
    }

    @ViewBuilder
    private var dot: some View {
        ZStack {
            if discussion.isNext {
                Circle()
                    .fill(Color.brandOrange.opacity(0.10))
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
                    // .checkmark is a custom asset (ic_checkmark), not an SF Symbol — `.font()`
                    // only resizes SF Symbols, so it was a no-op here and the glyph rendered at
                    // its native intrinsic size instead of the intended tiny size. `Icon` is
                    // resizable and matches Android's 10dp mark inside its 16dp dot.
                    Icon(type: .checkmark, contentDescription: nil, tint: KluvsTheme.colors.background)
                        .frame(width: 10, height: 10)
                }
            }
        }
    }

    private var dotFillColor: Color {
        if discussion.isPast { return .avatarStackOverflowBg }
        if discussion.isNext { return .brandOrange }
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

// MARK: - Domain <-> DesignSystem.AttendanceOption translation

private extension Shared.AttendanceStatus {
    var toOption: AttendanceOption? {
        switch self {
        case .yes: .yes
        case .maybe: .maybe
        case .no: .no
        default: nil
        }
    }
}

private extension AttendanceOption {
    var toDomain: Shared.AttendanceStatus {
        switch self {
        case .yes: .yes
        case .maybe: .maybe
        case .no: .no
        }
    }
}
