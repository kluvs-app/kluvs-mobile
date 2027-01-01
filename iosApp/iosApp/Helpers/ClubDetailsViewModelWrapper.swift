//
//  ClubDetailsViewModelWrapper.swift
//  iosApp
//
//  Created by Ivan Garza Bermea on 12/4/25.
//
import Swift
import Shared

@MainActor
class ClubDetailsViewModelWrapper: ObservableObject {
    @Published var isLoading: Bool = false
    /// A failure loading the club's own data.
    @Published var error: Shared.DisplayError? = nil
    @Published var clubDetails: Shared.ClubDetails? = nil
    @Published var activeSession: Shared.ActiveSessionDetails? = nil
    @Published var ownProgress: Shared.OwnProgressInfo? = nil
    @Published var members: [Shared.MemberListItemInfo] = []
    @Published var currentMemberId: String? = nil
    @Published var userRole: Shared.Role? = nil
    @Published var isOperationInProgress: Bool = false
    /// ISO-8601 string for the active session's due date, or nil if none.
    @Published var sessionDueDateIso: String? = nil

    // Book search — Create Session's book-selection field
    @Published var bookSearchQuery: String = ""
    @Published var bookSearchResults: [Shared.BookSearchResult] = []
    /// Whether the query has no answer yet: it's being searched for, or about to be.
    @Published var isBookSearchPending: Bool = false
    @Published var bookSearchError: String? = nil
    @Published var selectedBook: Shared.Book? = nil
    /// Key of the search result being added to Kluvs, to select it afterwards.
    @Published var importingBookKey: String? = nil

    // The open sheet or dialog — owned by the shared ViewModel, see BaseViewModel.activeModal
    @Published var activeModal: Shared.ClubDetailsModal? = nil

    private let helper: ClubDetailsViewModelHelper
    /// What `.screenEffects(_:)` listens to: this screen's snackbars.
    var screenEffectSource: ScreenEffectSource { helper }
    private var cancellables: [Shared.Closeable] = []

    init() {
        self.helper = ClubDetailsViewModelHelper()
        startObserving()
    }

    private func startObserving() {
        let stateCancellable = helper.observeState { [weak self] state in
            Task { @MainActor [weak self] in
                guard let self else { return }
                self.isLoading = state.isLoading
                self.error = state.error
                self.clubDetails = state.currentClubDetails
                self.activeSession = state.activeSession
                self.ownProgress = state.ownProgress
                self.members = state.members
                self.currentMemberId = state.currentMemberId
                self.userRole = state.userRole
                self.isOperationInProgress = state.isOperationInProgress
                self.sessionDueDateIso = self.helper.localDateTimeToIso(dateTime: state.activeSession?.dueDate)
                self.bookSearchQuery = state.bookSearchQuery
                self.bookSearchResults = state.bookSearchResults
                self.isBookSearchPending = state.isBookSearchPending
                self.bookSearchError = state.bookSearchError?.resolve()
                self.selectedBook = state.selectedBook
                self.importingBookKey = state.importingBookKey
            }
        }
        cancellables.append(stateCancellable)

        let modalCancellable = helper.observeModal { [weak self] modal in
            Task { @MainActor [weak self] in
                self?.activeModal = modal
            }
        }
        cancellables.append(modalCancellable)
    }

    func load(clubId: String) { helper.load(clubId: clubId) }
    func refresh(forceRefresh: Bool = false) { helper.refresh(forceRefresh: forceRefresh) }
    func onDiscussionClicked(_ discussionId: String) { helper.onDiscussionClicked(discussionId: discussionId) }

    // General tab
    func onUpdateClubName(_ newName: String) { helper.onUpdateClubName(newName: newName) }
    func onDeleteClub() { helper.onDeleteClub() }
    func onUpdateJoinPolicy(_ joinPolicy: Shared.JoinPolicy) { helper.onUpdateJoinPolicy(joinPolicy: joinPolicy) }
    func onRotateInviteLink() { helper.onRotateInviteLink() }
    func onCopyInviteLink(_ inviteUrl: String) { helper.onCopyInviteLink(inviteUrl: inviteUrl) }
    func onShareInviteLink(_ inviteUrl: String) { helper.onShareInviteLink(inviteUrl: inviteUrl) }

    // Session tab — book search
    func onBookSearchQueryChange(_ newQuery: String) {
        let kept = helper.onBookSearchQueryChange(query: newQuery)
        guard kept != newQuery else { return }
        // The field only drops the text past the limit if it sees the query change
        bookSearchQuery = newQuery
        Task { if bookSearchQuery == newQuery { bookSearchQuery = kept } }
    }
    func onSearchBooks(_ query: String) { helper.onSearchBooks(query: query) }
    func onSelectBook(_ result: Shared.BookSearchResult) { helper.onSelectBook(result: result) }
    func onClearSelectedBook() { helper.onClearSelectedBook() }
    func onResetBookSearch() { helper.onResetBookSearch() }

    // Session tab — dates passed as ISO strings
    func onCreateSession(book: Shared.Book, dueDateIso: String?) {
        helper.onCreateSession(book: book, dueDateIso: dueDateIso)
    }
    func onChangeBook(book: Shared.Book, dueDateIso: String?) {
        helper.onChangeBook(book: book, dueDateIso: dueDateIso)
    }
    func onUpdateSession(dueDateIso: String?) {
        helper.onUpdateSession(dueDateIso: dueDateIso)
    }
    func onDeleteSession() { helper.onDeleteSession() }
    func onEndSession() { helper.onEndSession() }
    func onToggleParticipation(memberId: String, isReading: Bool) {
        helper.onToggleParticipation(memberId: memberId, isReading: isReading)
    }
    /// `percentComplete` is a plain Int (0-100) — the KMP helper converts it to Float internally.
    func onSaveProgress(type: Shared.ProgressType, currentPage: Int32?, percentComplete: Int32?, markFinished: Bool) {
        helper.onSaveProgress(
            type: type,
            currentPage: currentPage.map { KotlinInt(int: $0) },
            percentComplete: percentComplete.map { KotlinInt(int: $0) },
            markFinished: markFinished
        )
    }

    // Discussion operations — dates passed as ISO strings
    func onCreateDiscussion(title: String, location: String, dateIso: String) {
        helper.onCreateDiscussion(title: title, location: location, dateIso: dateIso)
    }
    func onUpdateDiscussion(discussionId: String, title: String?, location: String?, dateIso: String?) {
        helper.onUpdateDiscussion(discussionId: discussionId, title: title, location: location, dateIso: dateIso)
    }
    func onDeleteDiscussion(discussionId: String) { helper.onDeleteDiscussion(discussionId: discussionId) }

    /// Returns the ISO-8601 date string for a specific discussion, read from current KMP state.
    func discussionDateIso(for discussionId: String) -> String? {
        helper.getDiscussionDateIso(discussionId: discussionId)
    }

    // Member operations
    func onUpdateMemberRole(memberId: String, currentMemberId: String, newRole: Shared.Role) {
        helper.onUpdateMemberRole(memberId: memberId, currentMemberId: currentMemberId, newRole: newRole)
    }
    func onRemoveMember(memberId: String, currentMemberId: String) {
        helper.onRemoveMember(memberId: memberId, currentMemberId: currentMemberId)
    }
    func onLeaveClub() { helper.onLeaveClub() }
    func onTransferOwnership(newOwnerId: String) { helper.onTransferOwnership(newOwnerId: newOwnerId) }

    // Sheets and dialogs
    func onOpenModal(_ modal: Shared.ClubDetailsModal) { helper.onOpenModal(modal: modal) }
    func onDismissModal() { helper.onDismissModal() }
    func onBackClicked() { helper.onBackClicked() }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}
