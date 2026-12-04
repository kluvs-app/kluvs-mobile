//
//  MeViewModelWrapper.swift
//  iosApp
//
//  Created by Ivan Garza Bermea on 12/4/25.
//
import Swift
import Shared

@MainActor
class MeViewModelWrapper: ObservableObject {
    @Published var isLoading: Bool = false
    @Published var isRefreshing: Bool = false
    @Published var error: Shared.DisplayError? = nil
    @Published var profile: Shared.UserProfile? = nil
    @Published var statistics: Shared.UserStatistics? = nil
    @Published var shelf: [Shared.ShelfItem] = []
    @Published var upNext: Shared.UpNextItem? = nil
    @Published var readingLog: Shared.ReadingLog? = nil
    @Published var isReadingLogLoading: Bool = false
    // The open sheet or dialog — owned by the shared ViewModel, see BaseViewModel.activeModal
    @Published var activeModal: Shared.MeModal? = nil

    private let helper: MeViewModelHelper
    /// What `.screenEffects(_:)` listens to: this screen's snackbars.
    var screenEffectSource: ScreenEffectSource { helper }
    private var cancellables: [Shared.Closeable] = []

    init() {
        self.helper = MeViewModelHelper()
        startObserving()
    }

    private func startObserving() {
        let stateCancellable = helper.observeState { [weak self] state in
            Task { @MainActor [weak self] in
                guard let self else { return }
                self.isLoading = state.isLoading
                self.isRefreshing = state.isRefreshing
                self.error = state.error
                self.profile = state.profile
                self.statistics = state.statistics
                self.shelf = state.shelf
                self.upNext = state.upNext
                self.readingLog = state.readingLog
                self.isReadingLogLoading = state.isReadingLogLoading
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

    func loadUserData(userId: String) {
        helper.loadUserData(userId: userId)
    }

    func refresh(forceRefresh: Bool = false) {
        helper.refresh(forceRefresh: forceRefresh)
    }

    func onUpNextClicked() { helper.onUpNextClicked() }
    func onSettingsClicked() { helper.onSettingsClicked() }

    func onSignOutDialogConfirmed() {
        helper.confirmLogout()
    }

    /// `percentComplete` is a plain Int (0-100) — the KMP helper converts it to Float internally.
    func onSaveProgress(sessionId: String, type: Shared.ProgressType, currentPage: Int32?, percentComplete: Int32?, markFinished: Bool) {
        helper.onSaveProgress(
            sessionId: sessionId,
            type: type,
            currentPage: currentPage.map { KotlinInt(int: $0) },
            percentComplete: percentComplete.map { KotlinInt(int: $0) },
            markFinished: markFinished
        )
    }

    // Sheets and dialogs
    func onOpenModal(_ modal: Shared.MeModal) { helper.onOpenModal(modal: modal) }
    func onDismissModal() { helper.onDismissModal() }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}
