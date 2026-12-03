import Swift
import Shared

enum ClubScreenState {
    case loading
    case error(Shared.DisplayError)
    case empty
    case content
}

/// The Clubs list screen's bridge to the shared `ClubsViewModel`.
@MainActor
class ClubsViewModelWrapper: ObservableObject {
    @Published var screenState: ClubScreenState = .loading
    @Published var isLoading: Bool = false
    @Published var clubs: [Shared.ClubListItem] = []
    @Published var createdClubId: String? = nil

    // The open sheet — owned by the shared ViewModel, see BaseViewModel.activeModal
    @Published var activeModal: Shared.ClubsModal? = nil

    private let helper: ClubsViewModelHelper
    /// What `.screenEffects(_:)` listens to: this screen's snackbars.
    var screenEffectSource: ScreenEffectSource { helper }
    private var cancellables: [Shared.Closeable] = []

    init() {
        self.helper = ClubsViewModelHelper()
        startObserving()
    }

    private func startObserving() {
        let stateCancellable = helper.observeState { [weak self] state in
            Task { @MainActor [weak self] in
                guard let self else { return }
                self.screenState = {
                    if !state.clubs.isEmpty { return .content }
                    if state.isLoading { return .loading }
                    if let error = state.error { return .error(error) }
                    return .empty
                }()
                self.isLoading = state.isLoading
                self.clubs = state.clubs
                self.createdClubId = state.createdClubId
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

    func loadUserClubs(userId: String, forceRefresh: Bool = false) { helper.loadUserClubs(userId: userId, forceRefresh: forceRefresh) }
    func onCreateClub(userId: String, name: String) { helper.onCreateClub(userId: userId, name: name) }
    func onConsumeCreatedClubId() { helper.onConsumeCreatedClubId() }
    func onClubDeleted() { helper.onClubDeleted() }
    func onClubLeft() { helper.onClubLeft() }

    // Sheets
    func onOpenModal(_ modal: Shared.ClubsModal) { helper.onOpenModal(modal: modal) }
    func onDismissModal() { helper.onDismissModal() }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}
