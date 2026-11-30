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
    @Published var note: String = ""
    @Published var noteStatus: Shared.NoteSaveStatus = Shared.NoteSaveStatus.Idle.shared
    @Published var isOperationInProgress: Bool = false
    @Published var deletedDiscussionId: String? = nil
    @Published var isNotFound: Bool = false

    // Sheets and dialogs — owned by the shared ViewModel, see DiscussionDetailsState.activeSheet
    @Published var activeSheet: Shared.DiscussionDetailsSheet? = nil
    @Published var activeDialog: Shared.DiscussionDetailsDialog? = nil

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
                self.note = state.note
                self.noteStatus = state.noteStatus
                self.isOperationInProgress = state.isOperationInProgress
                self.deletedDiscussionId = state.deletedDiscussionId
                self.isNotFound = state.isNotFound
                self.activeSheet = state.activeSheet
                self.activeDialog = state.activeDialog
            }
        }
        cancellables.append(stateCancellable)
    }

    func load(discussionId: String) { helper.load(discussionId: discussionId) }
    func onRefresh() { helper.onRefresh() }

    func onSetAttendance(_ status: Shared.AttendanceStatus) { helper.onSetAttendance(status: status) }

    func onNoteChange(_ text: String) { helper.onNoteChange(text: text) }
    func onNoteFocusLost() { helper.onNoteFocusLost() }

    func onUpdateDiscussion(title: String, location: String, dateIso: String) {
        helper.onUpdateDiscussion(title: title, location: location, dateIso: dateIso)
    }
    func onDeleteDiscussion() { helper.onDeleteDiscussion() }
    func onConsumeDeletedDiscussionId() { helper.onConsumeDeletedDiscussionId() }

    /// The discussion's date as an ISO-8601 string, for the Edit sheet's date picker.
    var discussionDateIso: String? { helper.discussionDateIso() }

    /// "just now", "5m", … for the autosave status line.
    func savedAgeLabel(savedAtEpochMillis: Int64, now: Date) -> String {
        helper.savedAgeLabel(savedAtEpochMillis: savedAtEpochMillis, nowEpochMillis: Int64(now.timeIntervalSince1970 * 1000))
    }

    // Sheets and dialogs
    func onOpenSheet(_ sheet: Shared.DiscussionDetailsSheet) { helper.onOpenSheet(sheet: sheet) }
    func onDismissSheet() { helper.onDismissSheet() }
    func onOpenDialog(_ dialog: Shared.DiscussionDetailsDialog) { helper.onOpenDialog(dialog: dialog) }
    func onDismissDialog() { helper.onDismissDialog() }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}
