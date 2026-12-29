import SwiftUI
import Shared
import DesignSystem

/// SwiftUI bindings over the shared ViewModel's `activeModal`, same as
/// `ClubsView`'s: a sheet the user closes reports back through `onDismissModal()`.
private extension DiscussionDetailsViewModelWrapper {
    func isShowing(_ sheet: Shared.DiscussionDetailsSheet) -> Binding<Bool> {
        Binding(
            get: { self.activeModal == sheet },
            set: { if !$0 { self.onDismissModal() } }
        )
    }

    /// Read-only: Cancel and scrim taps go through `onDismiss`, and confirming closes it itself.
    func isShowing(_ dialog: Shared.DiscussionDetailsDialog) -> Binding<Bool> {
        Binding(get: { self.activeModal == dialog }, set: { _ in })
    }

    /// The composer, new or editing. Every way of closing it (scrim, drag, Close) goes through
    /// `onCloseComposer`, which keeps a new post's text and switch as its draft.
    func isShowingComposer(content: @escaping () -> (text: String, hasSpoilers: Bool)) -> Binding<Bool> {
        Binding(
            get: { self.activeModal is Shared.DiscussionDetailsSheet.ComposePost || self.activeModal is Shared.DiscussionDetailsSheet.EditPost },
            set: {
                if !$0 {
                    let (text, hasSpoilers) = content()
                    self.onCloseComposer(content: text, hasSpoilers: hasSpoilers)
                }
            }
        )
    }

    var isShowingDeletePost: Binding<Bool> {
        Binding(get: { self.activeModal is Shared.DiscussionDetailsDialog.DeletePost }, set: { _ in })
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

    @StateObject private var viewModel = DiscussionDetailsViewModelWrapper()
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
                header: String(localized: viewModel.header?.isPast == true ? "discussion_past_title" : "discussion_title"),
                onNavigateBack: { viewModel.onBackClicked() }
            ) {
                if viewModel.canManage {
                    ActionMenu(items: [
                        ActionMenuItem(label: String(localized: "button_edit"), action: { openEdit() }),
                        ActionMenuItem(label: String(localized: "button_delete"), action: { viewModel.onOpenModal(Shared.DiscussionDetailsDialog.DeleteDiscussion.shared) }, isDestructive: true),
                    ], contentDescription: String(localized: "discussion_options"))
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
                                onOpenRoster: { viewModel.onOpenModal(Shared.DiscussionDetailsSheet.Roster.shared) }
                            )
                            .padding(.top, 20)

                            // Tab Strip (design-system/docs/navigation.md § 4), with its hairline
                            VStack(spacing: 0) {
                                TabRow(selectedIndex: $selectedTab, titles: [String(localized: "discussion_tab_board"), String(localized: "discussion_tab_notes")])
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
        .background(KluvsTheme.colors.background)
        .toolbar(.hidden, for: .navigationBar)
        .onAppear { viewModel.load(discussionId: discussionId) }
        .screenEffects(viewModel.screenEffectSource)
        .onChange(of: viewModel.note) { _, newValue in
            if !isNoteFocused { noteText = newValue }
        }
        .kluvsBottomSheet(isPresented: viewModel.isShowing(Shared.DiscussionDetailsSheet.EditDiscussion.shared), header: String(localized: "discussion_edit_title")) {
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
                actionLabel: String(localized: "discussion_update"),
                onAction: {
                    viewModel.onUpdateDiscussion(title: trimmedTitle, location: trimmedLocation, dateIso: editDate.toIsoString())
                },
                onCancel: { viewModel.onDismissModal() },
                actionEnabled: !trimmedTitle.isEmpty && hasChanges
            )
        }
        .attendanceRosterSheet(
            isPresented: viewModel.isShowing(Shared.DiscussionDetailsSheet.Roster.shared),
            attendees: viewModel.attendance?.attendees.compactMap { $0.toAttendee } ?? []
        )
        .kluvsBottomSheet(
            isPresented: viewModel.isShowingComposer(content: { (composerText, composerHasSpoilers) }),
            header: String(localized: viewModel.activeModal is Shared.DiscussionDetailsSheet.EditPost ? "post_edit_title" : "post_new_title")
        ) {
            PostComposerFields(content: $composerText, hasSpoilers: $composerHasSpoilers, maxLength: viewModel.postMaxLength)
        } footer: {
            BottomSheetFooter(
                actionLabel: String(localized: viewModel.activeModal is Shared.DiscussionDetailsSheet.EditPost ? "button_save" : "post_submit"),
                onAction: { viewModel.onSubmitPost(content: composerText, hasSpoilers: composerHasSpoilers) },
                onCancel: { viewModel.onCloseComposer(content: composerText, hasSpoilers: composerHasSpoilers) },
                cancelLabel: String(localized: "button_close"),
                actionEnabled: !viewModel.isOperationInProgress && viewModel.canPost(composerText)
            )
        }
        // Applied after the sheets so the dialog draws on top
        .kluvsConfirmationDialog(
            isPresented: viewModel.isShowing(Shared.DiscussionDetailsDialog.DeleteDiscussion.shared),
            title: String(localized: "delete_discussion_title"),
            message: String(localized: "delete_discussion_message"),
            confirmLabel: String(localized: "button_delete"),
            isDestructive: true,
            onDismiss: { viewModel.onDismissModal() },
            onConfirm: { viewModel.onDeleteDiscussion() }
        )
        .kluvsConfirmationDialog(
            isPresented: viewModel.isShowingDeletePost,
            title: String(localized: "delete_post_title"),
            message: String(localized: "delete_post_message"),
            confirmLabel: String(localized: "button_delete"),
            isDestructive: true,
            onDismiss: { viewModel.onDismissModal() },
            onConfirm: { viewModel.onDeletePost() }
        )
        // Notification pre-prompt, after an RSVP. Scrim taps count as "Not now".
        .kluvsConfirmationDialog(
            isPresented: viewModel.isShowing(Shared.DiscussionDetailsDialog.NotificationPrompt.shared),
            title: String(localized: "notification_prompt_title"),
            message: String(localized: "notification_prompt_message"),
            confirmLabel: String(localized: "notification_prompt_accept"),
            dismissLabel: String(localized: "notification_prompt_decline"),
            onDismiss: { viewModel.onDeclineNotificationPrompt() },
            onConfirm: { viewModel.onAcceptNotificationPrompt() }
        )
    }

    private func openEdit() {
        editTitle = viewModel.header?.title ?? ""
        editLocation = viewModel.header?.location ?? ""
        editDate = viewModel.discussionDateIso?.toSwiftDate() ?? Date()
        viewModel.onOpenModal(Shared.DiscussionDetailsSheet.EditDiscussion.shared)
    }

    /// Opens a new post with the draft kept from the last time it closed, if any.
    private func openComposer() {
        composerText = viewModel.postDraft
        composerHasSpoilers = viewModel.postDraftHasSpoilers
        viewModel.onOpenModal(Shared.DiscussionDetailsSheet.ComposePost.shared)
    }

    private func openEdit(_ post: Shared.BoardPostInfo) {
        composerText = post.content ?? ""
        composerHasSpoilers = post.hasSpoilers
        viewModel.onOpenModal(Shared.DiscussionDetailsSheet.EditPost(postId: post.id))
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
                    Text("board_ready_prompt")
                        .kluvsStyle(KluvsTheme.typography.caption, feature: true)
                        .foregroundColor(KluvsTheme.colors.contentMuted)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    TogglePill(checked: viewModel.myReady, onToggle: { viewModel.onToggleReady() }, label: String(localized: "board_ready_action"), checkedLabel: String(localized: "board_ready_done"))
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
                    heading: String(localized: "board_empty_heading"),
                    body: String(localized: "board_empty_body"),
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
            viewModel.savedAge(savedAtEpochMillis: $0.int64Value, now: now).postTime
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
            items.append(ActionMenuItem(label: String(localized: "button_edit"), action: { openEdit(post) }))
        }
        if post.canDelete {
            items.append(ActionMenuItem(
                label: String(localized: "button_delete"),
                action: { viewModel.onOpenModal(Shared.DiscussionDetailsDialog.DeletePost(postId: post.id)) },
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
                    Text("discussion_notes_private")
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
            .saved(age: viewModel.savedAge(savedAtEpochMillis: saved.atEpochMillis, now: now).noteAge)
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
                row(icon: .check, text: .localized("discussion_held_on_x", header.date.dateTimeText))
            } else {
                row(icon: .schedule, text: header.date.dateTimeText)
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
