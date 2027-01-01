import SwiftUI
import Shared
import DesignSystem

private struct IDWrapper: Identifiable {
    let id: String
}

/// SwiftUI bindings over the shared ViewModel's `activeModal`. The ViewModel
/// decides what's open; a sheet the user closes (Cancel, drag, scrim tap) reports back through
/// `onDismissModal()`.
private extension ClubDetailsViewModelWrapper {
    /// Shown while `sheet` is the open one.
    func isShowing(_ sheet: Shared.ClubDetailsSheet) -> Binding<Bool> {
        Binding(
            get: { self.activeModal == sheet },
            set: { if !$0 { self.onDismissModal() } }
        )
    }

    /// For sheets that carry an ID (Edit Discussion, Change Role): the ID while one of type
    /// `T` is open.
    func sheetItem<T: Shared.ClubDetailsSheet>(_ type: T.Type, id: @escaping (T) -> String) -> Binding<IDWrapper?> {
        Binding(
            get: { (self.activeModal as? T).map { IDWrapper(id: id($0)) } },
            set: { if $0 == nil { self.onDismissModal() } }
        )
    }

    /// Shown while a dialog of type `T` is open. Read-only: Cancel and scrim taps go through
    /// `onDismiss`, and confirming calls an action that closes the dialog itself.
    func isShowing<T: Shared.ClubDetailsDialog>(_ type: T.Type) -> Binding<Bool> {
        Binding(get: { self.activeModal is T }, set: { _ in })
    }
}

private extension ClubsViewModelWrapper {
    /// Shown while `sheet` is the open one.
    func isShowing(_ sheet: Shared.ClubsSheet) -> Binding<Bool> {
        Binding(
            get: { self.activeModal == sheet },
            set: { if !$0 { self.onDismissModal() } }
        )
    }
}

/// Shared by both Clubs and Me's Reading Progress sheet call sites.
func formatPercent(_ value: Float) -> String {
    value == value.rounded() ? String(Int(value)) : String(value)
}

/// The Clubs tab's first screen: the club list, matching Android's `ClubsScreen`. Runs on
/// `ClubsViewModelWrapper`; a club opens through its ViewModel, on the Clubs tab's stack.
struct ClubsView: View {
    let userId: String
    @StateObject private var viewModel = ClubsViewModelWrapper()
    @State private var newClubName = ""

    private var isEmptyScreenState: Bool {
        if case .empty = viewModel.screenState { return true }
        return false
    }

    var body: some View {
        VStack(spacing: 0) {
            // Always rendered, matching Android's ClubsListScreen - the header must not
            // disappear during loading/error/empty, only the content below it changes.
            TopAppBar(header: String(localized: "your_eyebrow"), title: String(localized: "clubs")) {
                // Empty state already shows its own "Join with a code" button.
                if !isEmptyScreenState {
                    OutlinedButton(text: String(localized: "clubs_join_with_code"), action: { viewModel.onJoinWithCodeClicked() })
                }
            }

            Group {
                switch viewModel.screenState {
                case .loading:
                    ClubsListSkeleton()
                case .error(let error):
                    ErrorView(error: error, onRetry: {
                        viewModel.loadUserClubs(userId: userId)
                    })
                case .empty:
                    ZStack(alignment: .bottomTrailing) {
                        EmptyState(
                            heading: String(localized: "clubs_empty_heading"),
                            body: String(localized: "clubs_empty_body"),
                            illustration: .emptyClubs
                        ) {
                            SecondaryButton(text: String(localized: "clubs_join_with_code"), action: { viewModel.onJoinWithCodeClicked() })
                        }
                        .frame(maxWidth: .infinity, maxHeight: .infinity)

                        ClubsFAB(action: {
                            newClubName = ""
                            viewModel.onOpenModal(ClubsSheet.CreateClub.shared)
                        })
                    }
                case .content:
                    ClubsListView(
                        clubs: viewModel.clubs,
                        onClubSelected: { clubId in viewModel.onClubClicked(clubId) },
                        onAddClub: {
                            newClubName = ""
                            viewModel.onOpenModal(ClubsSheet.CreateClub.shared)
                        },
                        isRefreshing: viewModel.isLoading,
                        onRefresh: { viewModel.loadUserClubs(userId: userId, forceRefresh: true) }
                    )
                }
            }
        }
        // Runs each time the list comes back on screen, so a club renamed, deleted or left on
        // its detail screen is up to date here
        .onAppear {
            viewModel.loadUserClubs(userId: userId)
        }
        .screenEffects(viewModel.screenEffectSource)
        .kluvsBottomSheet(isPresented: viewModel.isShowing(ClubsSheet.CreateClub.shared), header: String(localized: "create_club_title")) {
            CreateClubFields(name: $newClubName)
        } footer: {
            let trimmedName = newClubName.trimmingCharacters(in: .whitespaces)
            BottomSheetFooter(
                actionLabel: String(localized: "button_create"),
                onAction: { viewModel.onCreateClub(userId: userId, name: trimmedName) },
                onCancel: { viewModel.onDismissModal() },
                actionEnabled: !trimmedName.isEmpty
            )
        }
    }
}

#Preview {
    ClubsView(userId: "1")
        .environmentObject(RootSnackbars())
}

// MARK: - Club Detail View

/// The tabbed club detail screen (masthead + Overview/Discussions/Members), loaded from
/// `clubId` alone. Deleting or leaving the club confirms it and closes the screen.
struct ClubDetailView: View {
    let clubId: String
    @StateObject private var viewModel = ClubDetailsViewModelWrapper()
    @State private var selectedTab = 0

    // Sheet form fields. Which sheet or dialog is open lives in the shared ViewModel
    // (`viewModel.activeModal` / `activeModal`); only what the user is typing stays here.
    @State private var editClubName = ""
    @State private var createSessionHasDueDate = false
    @State private var createSessionDueDate = Date()
    @State private var editSessionHasDueDate = false
    @State private var editSessionDueDate = Date()
    @State private var changeBookHasDueDate = false
    @State private var changeBookDueDate = Date()
    @State private var progressType: Shared.ProgressType = .page
    @State private var progressCurrentPageText = ""
    @State private var progressPercentText = ""
    @State private var progressMarkFinished = false
    @State private var progressLastAutoTriggerValue: String? = nil
    @State private var discussionTitle = ""
    @State private var discussionLocation = ""
    @State private var discussionDate = Date()
    @State private var selectedRole: Shared.Role = .member

    /// The current user's own memberId (needed for role/remove calls and the Overview tab's
    /// participation toggle) — resolved independently of the club's member roster, see
    /// GetCurrentMemberIdUseCase's doc for why.
    private var currentMemberId: String? { viewModel.currentMemberId }

    /// Resets Create Session's fields fresh each time it opens — since the sheet is now a
    /// persistent overlay rather than a re-instantiated `.sheet()` presentation, its `@State`
    /// wouldn't otherwise reset between opens the way it used to for free. The ViewModel resets
    /// the book search itself when the sheet opens.
    private func openCreateSession() {
        createSessionHasDueDate = false
        createSessionDueDate = Date()
        viewModel.onOpenModal(ClubDetailsSheet.CreateSession.shared)
    }

    private func openChangeBook() {
        changeBookHasDueDate = false
        changeBookDueDate = Date()
        viewModel.onOpenModal(ClubDetailsSheet.ChangeBook.shared)
    }

    private func openProgressSheet() {
        let ownProgress = viewModel.ownProgress
        progressType = ownProgress?.type ?? .page
        let currentPage: Int32? = ownProgress?.currentPage?.int32Value
        progressCurrentPageText = currentPage.map { String($0) } ?? ""
        let percentComplete: Float? = ownProgress?.percentComplete?.floatValue
        progressPercentText = percentComplete.map { formatPercent($0) } ?? ""
        progressMarkFinished = ownProgress?.isCompleted ?? false
        progressLastAutoTriggerValue = nil
        viewModel.onOpenModal(ClubDetailsSheet.UpdateProgress.shared)
    }

    private func openCreateDiscussion() {
        discussionTitle = ""
        discussionLocation = ""
        discussionDate = Date()
        viewModel.onOpenModal(ClubDetailsSheet.CreateDiscussion.shared)
    }

    private func openEditDiscussion(discussionId: String) {
        let discussion = viewModel.activeSession?.discussions.first { $0.id == discussionId }
        discussionTitle = discussion?.title ?? ""
        discussionLocation = discussion?.location ?? ""
        discussionDate = viewModel.discussionDateIso(for: discussionId)?.toSwiftDate() ?? Date()
        viewModel.onOpenModal(ClubDetailsSheet.EditDiscussion(discussionId: discussionId))
    }

    private func openEditSession() {
        editSessionHasDueDate = viewModel.sessionDueDateIso != nil
        editSessionDueDate = viewModel.sessionDueDateIso?.toSwiftDate() ?? Date()
        viewModel.onOpenModal(ClubDetailsSheet.EditSession.shared)
    }

    var body: some View {
        VStack(spacing: 0) {
            // Operation in-progress indicator
            if viewModel.isOperationInProgress {
                ProgressView()
                    .progressViewStyle(LinearProgressViewStyle())
                    .tint(KluvsTheme.colors.accent)
            }

            // Masthead: eyebrow + back + club name + owner overflow, mirrors Android's TopAppBar
            TopAppBar(
                header: String(localized: "club_eyebrow"),
                title: viewModel.clubDetails?.clubName,
                onNavigateBack: { viewModel.onBackClicked() }
            ) {
                if viewModel.userRole != nil {
                    ActionMenu(items: {
                        var items: [ActionMenuItem] = []
                        if viewModel.userRole == .owner || viewModel.userRole == .admin {
                            items.append(ActionMenuItem(label: String(localized: "button_share"), action: { viewModel.onOpenModal(ClubDetailsSheet.ShareClub.shared) }))
                        }
                        if viewModel.userRole == .owner {
                            items.append(ActionMenuItem(label: String(localized: "button_edit"), action: {
                                editClubName = viewModel.clubDetails?.clubName ?? ""
                                viewModel.onOpenModal(ClubDetailsSheet.EditClub.shared)
                            }))
                            items.append(ActionMenuItem(label: String(localized: "button_delete"), action: { viewModel.onOpenModal(ClubDetailsDialog.DeleteClub.shared) }, isDestructive: true))
                        } else {
                            items.append(ActionMenuItem(label: String(localized: "club_leave"), action: { viewModel.onOpenModal(ClubDetailsDialog.LeaveClub.shared) }, isDestructive: true))
                        }
                        return items
                    }())
                }
            }

            // Meta row + tab row + tab content are gated together, so the tab row doesn't
            // sit there statically while the rest of the screen is still loading. Gated on
            // clubDetails alone (not isLoading) - load's isLoading=true reset runs inside a
            // coroutine dispatched from onAppear, so there's a brief window right after
            // navigating in where isLoading can still read false with nil data;
            // "do we have this club's data yet" is the more robust question to ask.
            if viewModel.clubDetails == nil {
                // A failed load takes over the content area instead of an endless skeleton.
                if !viewModel.isLoading, let error = viewModel.error {
                    ErrorView(error: error, onRetry: { viewModel.refresh() })
                } else {
                    ClubDetailsSkeleton()
                        .padding(.top, 16)
                }
            } else {
                if let clubDetails = viewModel.clubDetails {
                    ClubMetaRow(
                        userRole: viewModel.userRole,
                        foundedYear: clubDetails.foundedYear,
                        memberCount: Int(clubDetails.memberCount)
                    )
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, 16)
                    .padding(.bottom, 8)
                }

                TabRow(
                    selectedIndex: $selectedTab,
                    titles: [
                        String(localized: "general"),
                        String(localized: "active_session"),
                        String(localized: "members")
                    ]
                )
                .padding(.horizontal, 8)

                TabView(selection: $selectedTab) {
                    OverviewTab(
                        clubDetails: viewModel.clubDetails,
                        sessionDetails: viewModel.activeSession,
                        ownProgress: viewModel.ownProgress,
                        userRole: viewModel.userRole,
                        members: viewModel.members,
                        currentMemberId: viewModel.currentMemberId,
                        onEditSession: { openEditSession() },
                        onEndSession: { viewModel.onOpenModal(ClubDetailsDialog.EndSession.shared) },
                        onUpdateProgress: { openProgressSheet() },
                        onCreateSession: { openCreateSession() },
                        onToggleParticipation: { isReading in
                            if let memberId = currentMemberId {
                                viewModel.onToggleParticipation(memberId: memberId, isReading: isReading)
                            }
                        },
                        onOpenDiscussion: { viewModel.onDiscussionClicked($0) }
                    )
                    .tag(0)

                    ActiveSessionTab(
                        sessionDetails: viewModel.activeSession,
                        userRole: viewModel.userRole,
                        onCreateSession: { openCreateSession() },
                        onCreateDiscussion: { openCreateDiscussion() },
                        onEditDiscussion: { id in openEditDiscussion(discussionId: id) },
                        onDeleteDiscussion: { id in viewModel.onOpenModal(ClubDetailsDialog.DeleteDiscussion(discussionId: id)) },
                        onOpenDiscussion: { viewModel.onDiscussionClicked($0) }
                    )
                    .tag(1)

                    MembersTab(
                        members: viewModel.members,
                        participants: viewModel.activeSession?.participants ?? [],
                        currentMemberId: viewModel.currentMemberId,
                        userRole: viewModel.userRole,
                        onChangeRole: { memberId in
                            let member = viewModel.members.first { $0.memberId == memberId }
                            let assignable: [Shared.Role] = [.admin, .member]
                            selectedRole = assignable.contains(member?.role ?? .member) ? (member?.role ?? .member) : .member
                            viewModel.onOpenModal(ClubDetailsSheet.ChangeRole(memberId: memberId))
                        },
                        onRemoveMember: { memberId in viewModel.onOpenModal(ClubDetailsDialog.RemoveMember(memberId: memberId)) },
                        onTransferOwnership: { memberId in viewModel.onOpenModal(ClubDetailsDialog.TransferOwnership(memberId: memberId)) },
                        onInviteMember: { viewModel.onOpenModal(ClubDetailsSheet.ShareClub.shared) }
                    )
                    .tag(2)
                }
                .tabViewStyle(PageTabViewStyle(indexDisplayMode: .never))
                .background(KluvsTheme.colors.background)
                .kluvsPullToRefresh(isRefreshing: viewModel.isLoading) {
                    viewModel.refresh(forceRefresh: true)
                }
            }
        }
        .background(KluvsTheme.colors.background)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar(.hidden, for: .navigationBar)
        .screenEffects(viewModel.screenEffectSource)
        // Runs each time the club comes back on screen, so a discussion deleted on its screen
        // is gone here
        .onAppear {
            viewModel.load(clubId: clubId)
        }
        // Share club invite link
        .kluvsBottomSheet(isPresented: viewModel.isShowing(ClubDetailsSheet.ShareClub.shared), header: String(localized: "share_club_title")) {
            ShareClubFields(
                joinPolicy: viewModel.clubDetails?.joinPolicy,
                inviteUrl: viewModel.clubDetails?.inviteUrl,
                canManage: viewModel.userRole == .owner,
                isLoading: viewModel.isLoading,
                isOperationInProgress: viewModel.isOperationInProgress,
                onRetry: { viewModel.refresh(forceRefresh: true) },
                onTogglePolicy: { viewModel.onUpdateJoinPolicy($0) },
                onRotate: { viewModel.onRotateInviteLink() },
                onCopy: { viewModel.onCopyInviteLink($0) },
                onShare: { viewModel.onShareInviteLink($0) }
            )
        }
        // Edit club name
        .kluvsBottomSheet(isPresented: viewModel.isShowing(ClubDetailsSheet.EditClub.shared), header: String(localized: "edit_club_title")) {
            EditClubFields(
                currentName: viewModel.clubDetails?.clubName ?? "",
                name: $editClubName,
                onDeleteClub: {
                    viewModel.onDismissModal()
                    viewModel.onOpenModal(ClubDetailsDialog.DeleteClub.shared)
                }
            )
        } footer: {
            BottomSheetFooter(
                actionLabel: String(localized: "button_save"),
                onAction: { viewModel.onUpdateClubName(editClubName.trimmingCharacters(in: .whitespaces)) },
                onCancel: { viewModel.onDismissModal() },
                actionEnabled: {
                    let trimmed = editClubName.trimmingCharacters(in: .whitespaces)
                    return !trimmed.isEmpty && trimmed != (viewModel.clubDetails?.clubName ?? "")
                }()
            )
        }
        // Create session
        .kluvsBottomSheet(isPresented: viewModel.isShowing(ClubDetailsSheet.CreateSession.shared), header: String(localized: "session_create")) {
            CreateSessionFields(
                bookSearchQuery: Binding(
                    get: { viewModel.bookSearchQuery },
                    set: { viewModel.onBookSearchQueryChange($0) }
                ),
                bookSearchResults: viewModel.bookSearchResults,
                selectedBook: viewModel.selectedBook,
                isBookSearchPending: viewModel.isBookSearchPending,
                importingBookKey: viewModel.importingBookKey,
                bookSearchError: viewModel.bookSearchError,
                onSearchBooks: { viewModel.onSearchBooks($0) },
                onSelectBook: { viewModel.onSelectBook($0) },
                onClearBook: { viewModel.onClearSelectedBook() },
                hasDueDate: $createSessionHasDueDate,
                dueDate: $createSessionDueDate
            )
        } footer: {
            BottomSheetFooter(
                actionLabel: String(localized: "button_create"),
                onAction: {
                    guard let book = viewModel.selectedBook else { return }
                    let resolvedDueDateIso = createSessionHasDueDate ? createSessionDueDate.toIsoString() : nil
                    viewModel.onCreateSession(book: book, dueDateIso: resolvedDueDateIso)
                },
                onCancel: { viewModel.onDismissModal() },
                actionEnabled: viewModel.selectedBook != nil
            )
        }
        // Edit session
        .kluvsBottomSheet(isPresented: viewModel.isShowing(ClubDetailsSheet.EditSession.shared), header: String(localized: "session_edit")) {
            EditSessionFields(
                hasDueDate: $editSessionHasDueDate,
                dueDate: $editSessionDueDate,
                onChangeBook: { openChangeBook() }
            )
        } footer: {
            let hasChanges = editSessionHasDueDate != (viewModel.sessionDueDateIso != nil) ||
                (editSessionHasDueDate && editSessionDueDate != (viewModel.sessionDueDateIso?.toSwiftDate() ?? Date()))
            BottomSheetFooter(
                actionLabel: String(localized: "button_save"),
                onAction: {
                    let resolvedDueDateIso = editSessionHasDueDate ? editSessionDueDate.toIsoString() : nil
                    viewModel.onUpdateSession(dueDateIso: resolvedDueDateIso)
                },
                onCancel: { viewModel.onDismissModal() },
                actionEnabled: hasChanges
            )
        }
        // Change book: replaces the session, so the sheet says what's lost first
        .kluvsBottomSheet(isPresented: viewModel.isShowing(ClubDetailsSheet.ChangeBook.shared), header: String(localized: "session_change_book")) {
            VStack(alignment: .leading, spacing: 20) {
                Text(String.localized("change_book_message_x", viewModel.activeSession?.book.title ?? ""))
                    .kluvsStyle(KluvsTheme.typography.body.medium)
                    .foregroundColor(KluvsTheme.colors.content)
                    .fixedSize(horizontal: false, vertical: true)
                CreateSessionFields(
                    bookSearchQuery: Binding(
                        get: { viewModel.bookSearchQuery },
                        set: { viewModel.onBookSearchQueryChange($0) }
                    ),
                    bookSearchResults: viewModel.bookSearchResults,
                    selectedBook: viewModel.selectedBook,
                    isBookSearchPending: viewModel.isBookSearchPending,
                    importingBookKey: viewModel.importingBookKey,
                    bookSearchError: viewModel.bookSearchError,
                    onSearchBooks: { viewModel.onSearchBooks($0) },
                    onSelectBook: { viewModel.onSelectBook($0) },
                    onClearBook: { viewModel.onClearSelectedBook() },
                    hasDueDate: $changeBookHasDueDate,
                    dueDate: $changeBookDueDate
                )
            }
        } footer: {
            BottomSheetFooter(
                actionLabel: String(localized: "change_book_confirm"),
                onAction: {
                    guard let book = viewModel.selectedBook else { return }
                    let resolvedDueDateIso = changeBookHasDueDate ? changeBookDueDate.toIsoString() : nil
                    viewModel.onChangeBook(book: book, dueDateIso: resolvedDueDateIso)
                },
                onCancel: { viewModel.onDismissModal() },
                actionEnabled: viewModel.selectedBook != nil
            )
        }
        // Update reading progress
        .kluvsBottomSheet(
            isPresented: viewModel.isShowing(ClubDetailsSheet.UpdateProgress.shared),
            header: String(localized: viewModel.ownProgress != nil ? "progress_update_title" : "progress_track")
        ) {
            if let session = viewModel.activeSession {
                ReadingProgressFields(
                    bookTitle: session.book.title,
                    pageCount: session.book.pageCount?.int32Value,
                    progressType: $progressType,
                    currentPageText: $progressCurrentPageText,
                    percentText: $progressPercentText,
                    markFinished: $progressMarkFinished,
                    lastAutoTriggerValue: $progressLastAutoTriggerValue
                )
            }
        } footer: {
            let canSave: Bool = {
                switch progressType {
                case .page: return Int32(progressCurrentPageText) != nil
                case .percent: return Float(progressPercentText) != nil
                default: return false
                }
            }()
            BottomSheetFooter(
                actionLabel: String(localized: "progress_save"),
                onAction: {
                    let page = progressType == .page ? Int32(progressCurrentPageText) : nil
                    let percent: Int32? = progressType == .percent
                        ? Float(progressPercentText).map { Int32(Swift.min(100, Swift.max(0, $0.rounded()))) }
                        : nil
                    viewModel.onSaveProgress(type: progressType, currentPage: page, percentComplete: percent, markFinished: progressMarkFinished)
                },
                onCancel: { viewModel.onDismissModal() },
                actionEnabled: canSave
            )
        }
        // Create discussion
        .kluvsBottomSheet(isPresented: viewModel.isShowing(ClubDetailsSheet.CreateDiscussion.shared), header: String(localized: "button_add_discussion")) {
            DiscussionFields(
                title: $discussionTitle,
                location: $discussionLocation,
                selectedDate: $discussionDate,
                bookTitle: viewModel.activeSession?.book.title
            )
        } footer: {
            let trimmedTitle = discussionTitle.trimmingCharacters(in: .whitespaces)
            BottomSheetFooter(
                actionLabel: String(localized: "button_add_discussion"),
                onAction: {
                    viewModel.onCreateDiscussion(
                        title: trimmedTitle,
                        location: discussionLocation.trimmingCharacters(in: .whitespaces),
                        dateIso: discussionDate.toIsoString()
                    )
                },
                onCancel: { viewModel.onDismissModal() },
                actionEnabled: !trimmedTitle.isEmpty
            )
        }
        // Edit discussion
        .kluvsBottomSheet(
            item: viewModel.sheetItem(ClubDetailsSheet.EditDiscussion.self) { $0.discussionId },
            header: String(localized: "discussion_edit_title")
        ) { _ in
            DiscussionFields(
                title: $discussionTitle,
                location: $discussionLocation,
                selectedDate: $discussionDate,
                bookTitle: viewModel.activeSession?.book.title
            )
        } footer: { wrapper in
            let discussionId = wrapper.id
            let discussion = viewModel.activeSession?.discussions.first { $0.id == discussionId }
            let trimmedTitle = discussionTitle.trimmingCharacters(in: .whitespaces)
            let trimmedLocation = discussionLocation.trimmingCharacters(in: .whitespaces)
            let hasChanges = trimmedTitle != (discussion?.title ?? "") ||
                trimmedLocation != (discussion?.location ?? "") ||
                discussionDate != (viewModel.discussionDateIso(for: discussionId)?.toSwiftDate() ?? Date())
            BottomSheetFooter(
                actionLabel: String(localized: "discussion_update"),
                onAction: {
                    viewModel.onUpdateDiscussion(
                        discussionId: discussionId,
                        title: trimmedTitle,
                        location: trimmedLocation,
                        dateIso: discussionDate.toIsoString()
                    )
                },
                onCancel: { viewModel.onDismissModal() },
                actionEnabled: !trimmedTitle.isEmpty && hasChanges
            )
        }
        // Change role
        .kluvsBottomSheet(
            item: viewModel.sheetItem(ClubDetailsSheet.ChangeRole.self) { $0.memberId },
            header: String(localized: "member_change_role")
        ) { wrapper in
            let member = viewModel.members.first { $0.memberId == wrapper.id }
            ChangeRoleFields(memberName: member?.name ?? "", selectedRole: $selectedRole)
        } footer: { wrapper in
            let memberId = wrapper.id
            let member = viewModel.members.first { $0.memberId == memberId }
            BottomSheetFooter(
                actionLabel: String(localized: "button_save"),
                onAction: {
                    if let mid = currentMemberId {
                        viewModel.onUpdateMemberRole(memberId: memberId, currentMemberId: mid, newRole: selectedRole)
                    }
                },
                onCancel: { viewModel.onDismissModal() },
                actionEnabled: selectedRole != (member?.role ?? .member)
            )
        }
        // ---- Dialogs: applied after every sheet so a dialog opened over a sheet (delete club) draws on top ----
        // Delete club confirmation
        .kluvsConfirmationDialog(
            isPresented: viewModel.isShowing(ClubDetailsDialog.DeleteClub.self),
            title: String(localized: "delete_club_title"),
            message: .localized("delete_club_message", viewModel.clubDetails?.clubName ?? String(localized: "club_unknown")),
            confirmLabel: String(localized: "button_delete"),
            isDestructive: true,
            onDismiss: { viewModel.onDismissModal() },
            onConfirm: { viewModel.onDeleteClub() }
        )
        // End session confirmation
        .kluvsConfirmationDialog(
            isPresented: viewModel.isShowing(ClubDetailsDialog.EndSession.self),
            title: String(localized: "session_end"),
            message: {
                let readingCount = viewModel.activeSession?.participants.filter { $0.isReading }.count ?? 0
                let creditMessage = readingCount > 0
                    ? String.localized("end_session_credit_x", readingCount)
                    : String(localized: "end_session_no_credit")
                return .localized("end_session_message", viewModel.activeSession?.book.title ?? "", creditMessage)
            }(),
            confirmLabel: String(localized: "end_session_confirm"),
            isDestructive: true,
            onDismiss: { viewModel.onDismissModal() },
            onConfirm: { viewModel.onEndSession() }
        )
        // Delete discussion confirmation
        .kluvsConfirmationDialog(
            isPresented: viewModel.isShowing(ClubDetailsDialog.DeleteDiscussion.self),
            title: String(localized: "delete_discussion_title"),
            message: String(localized: "delete_discussion_message"),
            confirmLabel: String(localized: "button_delete"),
            isDestructive: true,
            onDismiss: { viewModel.onDismissModal() },
            onConfirm: {
                if let dialog = viewModel.activeModal as? ClubDetailsDialog.DeleteDiscussion {
                    viewModel.onDeleteDiscussion(discussionId: dialog.discussionId)
                }
            }
        )
        // Remove member confirmation
        .kluvsConfirmationDialog(
            isPresented: viewModel.isShowing(ClubDetailsDialog.RemoveMember.self),
            title: String(localized: "remove_member_title"),
            message: {
                let memberId = (viewModel.activeModal as? ClubDetailsDialog.RemoveMember)?.memberId
                let memberName = viewModel.members.first { $0.memberId == memberId }?.name ?? String(localized: "member_unknown")
                return .localized("remove_member_message", memberName)
            }(),
            confirmLabel: String(localized: "button_remove"),
            isDestructive: true,
            onDismiss: { viewModel.onDismissModal() },
            onConfirm: {
                // Without our own member ID there's nothing to send; just close the dialog
                if let dialog = viewModel.activeModal as? ClubDetailsDialog.RemoveMember, let mid = currentMemberId {
                    viewModel.onRemoveMember(memberId: dialog.memberId, currentMemberId: mid)
                } else {
                    viewModel.onDismissModal()
                }
            }
        )
        // Leave club confirmation
        .kluvsConfirmationDialog(
            isPresented: viewModel.isShowing(ClubDetailsDialog.LeaveClub.self),
            title: String(localized: "club_leave"),
            message: .localized("leave_club_message", viewModel.clubDetails?.clubName ?? String(localized: "club_unknown")),
            confirmLabel: String(localized: "button_leave"),
            isDestructive: true,
            onDismiss: { viewModel.onDismissModal() },
            onConfirm: { viewModel.onLeaveClub() }
        )
        // Transfer ownership confirmation
        .kluvsConfirmationDialog(
            isPresented: viewModel.isShowing(ClubDetailsDialog.TransferOwnership.self),
            title: String(localized: "transfer_ownership_title"),
            message: {
                let memberId = (viewModel.activeModal as? ClubDetailsDialog.TransferOwnership)?.memberId
                let memberName = viewModel.members.first { $0.memberId == memberId }?.name ?? String(localized: "member_unknown")
                let clubName = viewModel.clubDetails?.clubName ?? String(localized: "club_unknown")
                return .localized("transfer_ownership_message", memberName, clubName)
            }(),
            confirmLabel: String(localized: "transfer_ownership_confirm"),
            isDestructive: true,
            onDismiss: { viewModel.onDismissModal() },
            onConfirm: {
                if let dialog = viewModel.activeModal as? ClubDetailsDialog.TransferOwnership {
                    viewModel.onTransferOwnership(newOwnerId: dialog.memberId)
                }
            }
        )
    }
}

// MARK: - Club Meta Row
private struct ClubMetaRow: View {
    let userRole: Shared.Role?
    let foundedYear: KotlinInt?
    let memberCount: Int

    var body: some View {
        HStack(spacing: 8) {
            if let userRole {
                RoleEyebrow(role: userRole)
                metaDot
            }
            if let foundedYear {
                Text(String.localized("founded_x", String(foundedYear.intValue)).uppercased())
                    .kluvsStyle(KluvsTheme.typography.eyebrow)
                    .foregroundColor(KluvsTheme.colors.contentMuted)
                metaDot
            }
            Text(String.localized("members_x", memberCount).uppercased())
                .kluvsStyle(KluvsTheme.typography.eyebrow)
                .foregroundColor(KluvsTheme.colors.contentMuted)
        }
    }

    private var metaDot: some View {
        Circle()
            .fill(KluvsTheme.colors.contentMuted)
            .frame(width: 3, height: 3)
    }
}
