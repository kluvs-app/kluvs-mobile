import SwiftUI
import Shared
import DesignSystem

/// Navigation value for one discussion's screen. Pushed on the current tab's `NavigationStack`
/// (Clubs or Me), so back returns to wherever the user came from.
struct DiscussionRoute: Hashable {
    let discussionId: String
}

/// SwiftUI bindings over the shared ViewModel's `activeSheet` / `activeDialog`, same as
/// `ClubsView`'s: a sheet the user closes reports back through `onDismissSheet()`.
private extension DiscussionDetailsViewModelWrapper {
    func isShowing(_ sheet: Shared.DiscussionDetailsSheet) -> Binding<Bool> {
        Binding(
            get: { self.activeSheet == sheet },
            set: { if !$0 { self.onDismissSheet() } }
        )
    }

    /// Read-only: Cancel and scrim taps go through `onDismiss`, and confirming closes it itself.
    func isShowing(_ dialog: Shared.DiscussionDetailsDialog) -> Binding<Bool> {
        Binding(get: { self.activeDialog == dialog }, set: { _ in })
    }

    /// The composer, new or editing. Every way of closing it (scrim, drag, Close) goes through
    /// `onCloseComposer`, which keeps a new post's text and switch as its draft.
    func isShowingComposer(content: @escaping () -> (text: String, hasSpoilers: Bool)) -> Binding<Bool> {
        Binding(
            get: { self.activeSheet is Shared.DiscussionDetailsSheet.ComposePost || self.activeSheet is Shared.DiscussionDetailsSheet.EditPost },
            set: {
                if !$0 {
                    let (text, hasSpoilers) = content()
                    self.onCloseComposer(content: text, hasSpoilers: hasSpoilers)
                }
            }
        )
    }

    var isShowingDeletePost: Binding<Bool> {
        Binding(get: { self.activeDialog is Shared.DiscussionDetailsDialog.DeletePost }, set: { _ in })
    }
}

private enum DiscussionTab: Int {
    case board = 0
    case notes = 1
}

/// How many entries before the end of the Board the next page starts loading.
private let boardPrefetchDistance = 5

/// One discussion's own screen (design-system/docs/screens/discussion.md § Phase 2): the header,
/// the Attendance card, then the Board / My Notes tabs, with the Board open. Mirrors Android's
/// `DiscussionScreen`.
struct DiscussionView: View {
    let discussionId: String
    /// The discussion was deleted here. Called before this screen closes, so the screen it returns
    /// to can confirm the delete once it's back on screen.
    var onDeleted: () -> Void = {}

    @StateObject private var viewModel = DiscussionDetailsViewModelWrapper()
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    // What the member is typing stays local so the shared state's echo never moves the cursor;
    // it's refreshed from the ViewModel only while the field isn't focused.
    @State private var noteText = ""
    @State private var isNoteFocused = false

    // Edit sheet form fields; which sheet is open lives in the shared ViewModel.
    @State private var editTitle = ""
    @State private var editLocation = ""
    @State private var editDate = Date()

    // Which tab is open is view state: the Board opens by default
    @State private var selectedTab = DiscussionTab.board.rawValue

    // Composer fields; which sheet is open lives in the shared ViewModel.
    @State private var composerText = ""
    @State private var composerHasSpoilers = false

    var body: some View {
        VStack(spacing: 0) {
            if viewModel.isOperationInProgress {
                ProgressView()
                    .progressViewStyle(LinearProgressViewStyle())
                    .tint(KluvsTheme.colors.accent)
            }

            // Detail-screen top bar (design-system/docs/navigation.md § Detail screens)
            TopAppBar(
                header: viewModel.header?.isPast == true ? "Past Discussion" : "Discussion",
                onNavigateBack: { dismiss() }
            ) {
                if viewModel.canManage {
                    ActionMenu(items: [
                        ActionMenuItem(label: "Edit", action: { openEdit() }),
                        ActionMenuItem(label: "Delete", action: { viewModel.onOpenDialog(Shared.DiscussionDetailsDialog.DeleteDiscussion.shared) }, isDestructive: true),
                    ], contentDescription: "Discussion options")
                }
            }

            if let error = viewModel.error {
                ErrorView(error: error, onRetry: { viewModel.onRefresh() })
            } else if let header = viewModel.header {
                ScrollView {
                    LazyVStack(alignment: .leading, spacing: 0) {
                        DiscussionHeaderView(header: header)

                        if let attendance = viewModel.attendance {
                            AttendanceCard(
                                selected: attendance.myStatus?.toOption,
                                attendees: attendance.attendees.compactMap { $0.toAttendee },
                                isPast: header.isPast,
                                onSelect: { viewModel.onSetAttendance($0.toDomain) },
                                onOpenRoster: { viewModel.onOpenSheet(Shared.DiscussionDetailsSheet.Roster.shared) }
                            )
                            .padding(.top, 20)

                            // Tab Strip (design-system/docs/navigation.md § 4), with its hairline
                            VStack(spacing: 0) {
                                TabRow(selectedIndex: $selectedTab, titles: ["Board", "My Notes"])
                                Rectangle().fill(KluvsTheme.colors.divider).frame(height: 1)
                            }
                            .padding(.top, 20)
                            .padding(.bottom, 16)

                            if selectedTab == DiscussionTab.board.rawValue {
                                boardSection(isPast: header.isPast)
                            } else {
                                myNotesSection
                            }
                        }
                    }
                    .padding(.horizontal, 20)
                    .padding(.bottom, 32)
                }
                .kluvsPullToRefresh(isRefreshing: viewModel.isRefreshing) {
                    viewModel.onRefresh()
                }
            } else {
                // Not known yet, from the cache or the server: the whole screen waits
                LoadingSpinner()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .background(Color.kluvsBackground)
        .toolbar(.hidden, for: .navigationBar)
        .onAppear { viewModel.load(discussionId: discussionId) }
        .screenEffects(viewModel.screenEffectSource)
        .onChange(of: viewModel.note) { _, newValue in
            if !isNoteFocused { noteText = newValue }
        }
        // Deleted here: consume the signal, report it, and pop back out
        .onChange(of: viewModel.deletedDiscussionId) { _, newValue in
            if newValue != nil {
                viewModel.onConsumeDeletedDiscussionId()
                onDeleted()
                dismiss()
            }
        }
        // Gone on the server: just pop back out
        .onChange(of: viewModel.isNotFound) { _, newValue in
            if newValue { dismiss() }
        }
        .kluvsBottomSheet(isPresented: viewModel.isShowing(Shared.DiscussionDetailsSheet.EditDiscussion.shared), header: "Edit Discussion") {
            DiscussionFields(
                title: $editTitle,
                location: $editLocation,
                selectedDate: $editDate,
                bookTitle: viewModel.header?.bookTitle
            )
        } footer: {
            let trimmedTitle = editTitle.trimmingCharacters(in: .whitespaces)
            let trimmedLocation = editLocation.trimmingCharacters(in: .whitespaces)
            let hasChanges = trimmedTitle != (viewModel.header?.title ?? "") ||
                trimmedLocation != (viewModel.header?.location ?? "") ||
                editDate != (viewModel.discussionDateIso?.toSwiftDate() ?? Date())
            BottomSheetFooter(
                actionLabel: "Update Discussion",
                onAction: {
                    viewModel.onUpdateDiscussion(title: trimmedTitle, location: trimmedLocation, dateIso: editDate.toIsoString())
                },
                onCancel: { viewModel.onDismissSheet() },
                actionEnabled: !trimmedTitle.isEmpty && hasChanges
            )
        }
        .attendanceRosterSheet(
            isPresented: viewModel.isShowing(Shared.DiscussionDetailsSheet.Roster.shared),
            attendees: viewModel.attendance?.attendees.compactMap { $0.toAttendee } ?? []
        )
        .kluvsBottomSheet(
            isPresented: viewModel.isShowingComposer(content: { (composerText, composerHasSpoilers) }),
            header: viewModel.activeSheet is Shared.DiscussionDetailsSheet.EditPost ? "Edit Post" : "New Post"
        ) {
            PostComposerFields(content: $composerText, hasSpoilers: $composerHasSpoilers, maxLength: viewModel.postMaxLength)
        } footer: {
            BottomSheetFooter(
                actionLabel: viewModel.activeSheet is Shared.DiscussionDetailsSheet.EditPost ? "Save" : "Post",
                onAction: { viewModel.onSubmitPost(content: composerText, hasSpoilers: composerHasSpoilers) },
                onCancel: { viewModel.onCloseComposer(content: composerText, hasSpoilers: composerHasSpoilers) },
                cancelLabel: "Close",
                actionEnabled: !viewModel.isOperationInProgress && viewModel.canPost(composerText)
            )
        }
        // Applied after the sheets so the dialog draws on top
        .kluvsConfirmationDialog(
            isPresented: viewModel.isShowing(Shared.DiscussionDetailsDialog.DeleteDiscussion.shared),
            title: "Delete Discussion",
            message: "Are you sure you want to delete this discussion?",
            confirmLabel: "Delete",
            isDestructive: true,
            onDismiss: { viewModel.onDismissDialog() },
            onConfirm: { viewModel.onDeleteDiscussion() }
        )
        .kluvsConfirmationDialog(
            isPresented: viewModel.isShowingDeletePost,
            title: "Delete Post",
            message: "Are you sure you want to delete this post?",
            confirmLabel: "Delete",
            isDestructive: true,
            onDismiss: { viewModel.onDismissDialog() },
            onConfirm: { viewModel.onDeletePost() }
        )
    }

    private func openEdit() {
        editTitle = viewModel.header?.title ?? ""
        editLocation = viewModel.header?.location ?? ""
        editDate = viewModel.discussionDateIso?.toSwiftDate() ?? Date()
        viewModel.onOpenSheet(Shared.DiscussionDetailsSheet.EditDiscussion.shared)
    }

    /// Opens a new post with the draft kept from the last time it closed, if any.
    private func openComposer() {
        composerText = viewModel.postDraft
        composerHasSpoilers = viewModel.postDraftHasSpoilers
        viewModel.onOpenSheet(Shared.DiscussionDetailsSheet.ComposePost.shared)
    }

    private func openEdit(_ post: Shared.BoardPostInfo) {
        composerText = post.content ?? ""
        composerHasSpoilers = post.hasSpoilers
        viewModel.onOpenSheet(Shared.DiscussionDetailsSheet.EditPost(postId: post.id))
    }

    /// The Board tab (design-system/docs/screens/discussion.md § Phase 2): the composer trigger, the
    /// Ready row (gone once the discussion is past), then the feed, newest first. Only this tab
    /// waits for the Board, with the spinner in its place; a failure shows a section-level error
    /// with the composer and Ready row hidden.
    @ViewBuilder
    private func boardSection(isPast: Bool) -> some View {
        if viewModel.isLoadingBoard {
            boardSpinner
        } else if let boardError = viewModel.boardError {
            ErrorView(error: boardError, inline: true, onRetry: { viewModel.onRetryBoard() })
        } else {
            ComposerTrigger(author: viewModel.me?.toPostAuthor(isOwn: true), draft: viewModel.postDraft, onTap: { openComposer() })

            if !isPast {
                HStack(spacing: 12) {
                    Text("Done the reading? Let the club know.")
                        .kluvsStyle(KluvsTheme.typography.caption, feature: true)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    TogglePill(checked: viewModel.myReady, onToggle: { viewModel.onToggleReady() }, label: "I'm ready", checkedLabel: "Ready")
                }
                .padding(.top, 4)
            }

            boardFeed(isPast: isPast)
        }
    }

    /// The feed, or its empty state. Entries the reader adds or removes fade in or out while their
    /// neighbours slide (design-system/docs/posts.md § Motion); loads, refreshes, paging and edits
    /// in place change at once, and so does everything under reduced motion.
    private func boardFeed(isPast: Bool) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            if viewModel.posts.isEmpty {
                EmptyState(
                    heading: "Start the conversation.",
                    body: "Nobody has posted yet.",
                    illustration: .emptyBoard,
                    inline: true
                )
            } else {
                // Re-renders every 30s so the entries' ages stay current while the screen is open.
                TimelineView(.periodic(from: .now, by: 30)) { context in
                    LazyVStack(alignment: .leading, spacing: 0) {
                        ForEach(Array(viewModel.posts.enumerated()), id: \.element.id) { index, post in
                            VStack(spacing: 0) {
                                // A divider between entries, not above the first one
                                if index > 0 {
                                    Rectangle().fill(KluvsTheme.colors.divider).frame(height: 1)
                                }
                                boardEntry(post, isPast: isPast, now: context.date)
                            }
                            .transition(.opacity)
                            .onAppear {
                                if index >= viewModel.posts.count - boardPrefetchDistance { viewModel.onLoadMoreBoard() }
                            }
                        }
                        if viewModel.isLoadingMore {
                            boardSpinner
                        }
                    }
                }
                .padding(.top, 8)
            }
        }
        .animation(
            reduceMotion ? nil : KluvsTheme.motion.easingDefault(duration: KluvsTheme.motion.durationScreen),
            value: viewModel.animatedBoardChanges
        )
    }

    private var boardSpinner: some View {
        LoadingSpinner()
            .frame(maxWidth: .infinity)
            .padding(.vertical, 24)
    }

    /// One feed entry: a `Post` with the overflow the member is allowed, or a `ReadyEntry`.
    @ViewBuilder
    private func boardEntry(_ post: Shared.BoardPostInfo, isPast: Bool, now: Date) -> some View {
        let timeLabel = post.createdAtEpochMillis.map {
            viewModel.postTimeLabel(createdAtEpochMillis: $0.int64Value, now: now)
        }
        if post.kind == Shared.BoardPostKind.ready {
            ReadyEntry(author: post.toPostAuthor, timeLabel: timeLabel, isPast: isPast)
        } else {
            Post(
                author: post.toPostAuthor,
                body: post.content ?? "",
                timeLabel: timeLabel,
                isEdited: post.isEdited,
                hasSpoilers: post.hasSpoilers,
                isSpoilerRevealed: viewModel.revealedSpoilerIds.contains(post.id),
                onRevealSpoiler: { viewModel.onRevealSpoiler(post.id) },
                onHideSpoiler: { viewModel.onHideSpoiler(post.id) },
                isExpanded: viewModel.expandedPostIds.contains(post.id),
                onExpand: { viewModel.onExpandPost(post.id) },
                menuItems: menuItems(for: post)
            )
        }
    }

    private func menuItems(for post: Shared.BoardPostInfo) -> [ActionMenuItem] {
        var items: [ActionMenuItem] = []
        if post.canEdit {
            items.append(ActionMenuItem(label: "Edit", action: { openEdit(post) }))
        }
        if post.canDelete {
            items.append(ActionMenuItem(
                label: "Delete",
                action: { viewModel.onOpenDialog(Shared.DiscussionDetailsDialog.DeletePost(postId: post.id)) },
                isDestructive: true
            ))
        }
        return items
    }

    /// The My Notes tab: the privacy line, then the autosaving notes field.
    private var myNotesSection: some View {
        VStack(alignment: .leading, spacing: 0) {
            VStack(alignment: .leading, spacing: 12) {
                HStack(spacing: 6) {
                    Icon(type: .lock, contentDescription: nil, tint: KluvsTheme.colors.contentMuted)
                        .frame(width: 14, height: 14) // screen.discussion.lock-icon
                    Text("Only you can see your notes.")
                        .kluvsStyle(KluvsTheme.typography.caption)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                }

                // Re-renders every 30s so "Saved · 5m" ages while the screen stays open.
                TimelineView(.periodic(from: .now, by: 30)) { context in
                    InputField(
                        label: nil,
                        value: Binding(
                            get: { noteText },
                            set: { newValue in
                                noteText = newValue
                                viewModel.onNoteChange(newValue)
                            }
                        ),
                        singleLine: false,
                        textStyle: KluvsTheme.typography.body.large,
                        autosaveStatus: autosaveStatus(at: context.date),
                        onFocusChange: { focused in
                            isNoteFocused = focused
                            if !focused { viewModel.onNoteFocusLost() }
                        }
                    )
                }
            }
        }
        .onAppear { noteText = viewModel.note }
    }

    private func autosaveStatus(at now: Date) -> AutosaveStatus {
        switch viewModel.noteStatus {
        case let saved as Shared.NoteSaveStatus.Saved:
            .saved(age: viewModel.savedAgeLabel(savedAtEpochMillis: saved.atEpochMillis, now: now))
        case is Shared.NoteSaveStatus.Saving: .saving
        case is Shared.NoteSaveStatus.Failed: .failed
        default: .idle
        }
    }
}

/// Title, then one row each for the date, the location (left out when there is none) and the book.
private struct DiscussionHeaderView: View {
    let header: Shared.DiscussionHeaderInfo

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(header.title)
                .kluvsStyle(KluvsTheme.typography.headline.small)
                .foregroundColor(KluvsTheme.colors.content)
            if header.isPast {
                row(icon: .check, text: "Held on \(header.formattedDate)")
            } else {
                row(icon: .schedule, text: header.formattedDate)
            }
            if let location = header.location {
                row(icon: .location, text: location)
            }
            HStack(spacing: 8) {
                headerIcon(.book)
                Text(header.bookTitle)
                    .kluvsStyle(KluvsTheme.typography.title.small, feature: true)
                    .foregroundColor(KluvsTheme.colors.content)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func row(icon: IconType, text: String) -> some View {
        HStack(spacing: 8) {
            headerIcon(icon)
            Text(text)
                .kluvsStyle(KluvsTheme.typography.body.medium)
                .foregroundColor(KluvsTheme.colors.content)
        }
    }

    private func headerIcon(_ icon: IconType) -> some View {
        Icon(type: icon, contentDescription: nil, tint: KluvsTheme.colors.contentMuted)
            .frame(width: 18, height: 18) // screen.discussion.meta-icon
    }
}

// MARK: - Domain <-> DesignSystem translation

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

private extension Shared.BoardAuthorInfo {
    func toPostAuthor(isOwn: Bool) -> PostAuthor {
        PostAuthor(id: memberId, name: name, handle: handle, avatarUrl: avatarUrl, isOwn: isOwn)
    }
}

private extension Shared.BoardPostInfo {
    var toPostAuthor: PostAuthor { author.toPostAuthor(isOwn: isMine) }
}

private extension Shared.AttendeeInfo {
    var toAttendee: Attendee? {
        guard let option = status.toOption else { return nil }
        return Attendee(id: memberId, name: name, handle: handle, avatarUrl: avatarUrl, option: option, isOwn: isMe)
    }
}
