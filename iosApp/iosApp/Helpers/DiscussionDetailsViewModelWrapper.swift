//
//  DiscussionDetailsViewModelWrapper.swift
//  iosApp
//
import Swift
import Shared

@MainActor
class DiscussionDetailsViewModelWrapper: ObservableObject {
    @Published var isLoading: Bool = true
    @Published var isRefreshing: Bool = false
    @Published var error: Shared.DisplayError? = nil
    @Published var header: Shared.DiscussionHeaderInfo? = nil
    @Published var attendance: Shared.DiscussionAttendanceInfo? = nil
    @Published var canManage: Bool = false
    // Board
    @Published var posts: [Shared.BoardPostInfo] = []
    @Published var nextCursor: String? = nil
    @Published var isLoadingBoard: Bool = true
    @Published var isLoadingMore: Bool = false
    @Published var boardError: Shared.DisplayError? = nil
    @Published var myReady: Bool = false
    @Published var me: Shared.BoardAuthorInfo? = nil
    @Published var revealedSpoilerIds: Set<String> = []
    @Published var expandedPostIds: Set<String> = []
    /// Counts the Board changes that animate (the reader's own adds and removes); the view
    /// animates the feed whenever it changes, and nothing else does.
    @Published var animatedBoardChanges: Int = 0
    @Published var postDraft: String = ""
    @Published var postDraftHasSpoilers: Bool = false
    @Published var note: String = ""
    @Published var noteStatus: Shared.NoteSaveStatus = Shared.NoteSaveStatus.Idle.shared
    @Published var isOperationInProgress: Bool = false

    // The open sheet or dialog — owned by the shared ViewModel, see BaseViewModel.activeModal
    @Published var activeModal: Shared.DiscussionDetailsModal? = nil

    private let helper: DiscussionDetailsViewModelHelper
    /// What `.screenEffects(_:)` listens to: this screen's snackbars.
    var screenEffectSource: ScreenEffectSource { helper }
    private var cancellables: [Shared.Closeable] = []

    init() {
        self.helper = DiscussionDetailsViewModelHelper()
        startObserving()
    }

    private func startObserving() {
        let stateCancellable = helper.observeState { [weak self] state in
            Task { @MainActor [weak self] in
                guard let self else { return }
                self.isLoading = state.isLoading
                self.isRefreshing = state.isRefreshing
                self.error = state.error
                self.header = state.header
                self.attendance = state.attendance
                self.canManage = state.canManage
                if state.animatesBoardChange(from: self.posts) { self.animatedBoardChanges += 1 }
                self.posts = state.posts
                self.nextCursor = state.nextCursor
                self.isLoadingBoard = state.isLoadingBoard
                self.isLoadingMore = state.isLoadingMore
                self.boardError = state.boardError
                self.myReady = state.myReady
                self.me = state.me
                self.revealedSpoilerIds = state.revealedSpoilerIds
                self.expandedPostIds = state.expandedPostIds
                self.postDraft = state.postDraft
                self.postDraftHasSpoilers = state.postDraftHasSpoilers
                self.note = state.note
                self.noteStatus = state.noteStatus
                self.isOperationInProgress = state.isOperationInProgress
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

    func load(discussionId: String) { helper.load(discussionId: discussionId) }
    func onRefresh() { helper.onRefresh() }

    func onSetAttendance(_ status: Shared.AttendanceStatus) { helper.onSetAttendance(status: status) }

    /// "Yes" on the notification pre-prompt, then the system permission prompt, whose answer goes
    /// back to the ViewModel.
    func onAcceptNotificationPrompt() {
        helper.onAcceptNotificationPrompt()
        PushNotificationDelegate.shared.requestAuthorization { [helper] granted in
            helper.onNotificationPermissionAnswered(granted: granted)
        }
    }

    /// "Not now" on the notification pre-prompt, or closing it.
    func onDeclineNotificationPrompt() { helper.onDeclineNotificationPrompt() }

    // Board
    func onRetryBoard() { helper.onRetryBoard() }
    func onLoadMoreBoard() { helper.onLoadMoreBoard() }
    func onSubmitPost(content: String, hasSpoilers: Bool) { helper.onSubmitPost(content: content, hasSpoilers: hasSpoilers) }
    func onCloseComposer(content: String, hasSpoilers: Bool) { helper.onCloseComposer(content: content, hasSpoilers: hasSpoilers) }
    func onDeletePost() { helper.onDeletePost() }
    func onToggleReady() { helper.onToggleReady() }
    func onRevealSpoiler(_ postId: String) { helper.onRevealSpoiler(postId: postId) }
    func onHideSpoiler(_ postId: String) { helper.onHideSpoiler(postId: postId) }
    func onExpandPost(_ postId: String) { helper.onExpandPost(postId: postId) }

    /// "Just now", "5m", … for a Board entry added at `createdAtEpochMillis`.
    func postTimeLabel(createdAtEpochMillis: Int64, now: Date) -> String {
        helper.postTimeLabel(createdAtEpochMillis: createdAtEpochMillis, nowEpochMillis: Int64(now.timeIntervalSince1970 * 1000))
    }

    /// Whether the composer's text can be posted: not empty after trimming, and within the limit.
    func canPost(_ text: String) -> Bool { helper.canPost(text: text) }

    /// The most characters a post may have.
    var postMaxLength: Int { Int(helper.postMaxLength()) }

    func onNoteChange(_ text: String) { helper.onNoteChange(text: text) }
    func onNoteFocusLost() { helper.onNoteFocusLost() }

    func onUpdateDiscussion(title: String, location: String, dateIso: String) {
        helper.onUpdateDiscussion(title: title, location: location, dateIso: dateIso)
    }
    func onDeleteDiscussion() { helper.onDeleteDiscussion() }

    /// The discussion's date as an ISO-8601 string, for the Edit sheet's date picker.
    var discussionDateIso: String? { helper.discussionDateIso() }

    /// "just now", "5m", … for the autosave status line.
    func savedAgeLabel(savedAtEpochMillis: Int64, now: Date) -> String {
        helper.savedAgeLabel(savedAtEpochMillis: savedAtEpochMillis, nowEpochMillis: Int64(now.timeIntervalSince1970 * 1000))
    }

    // Sheets and dialogs
    func onOpenModal(_ modal: Shared.DiscussionDetailsModal) { helper.onOpenModal(modal: modal) }
    func onDismissModal() { helper.onDismissModal() }
    func onBackClicked() { helper.onBackClicked() }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}
