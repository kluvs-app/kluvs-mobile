//
//  JoinViewModelWrapper.swift
//  iosApp
//
import Swift
import Shared

@MainActor
class JoinViewModelWrapper: ObservableObject {
    @Published var isAuthenticated: Bool = false
    /// The invite-code form, shared with the Join sheet on the Clubs list.
    @Published var form: Shared.JoinFormState = .empty

    private let helper: JoinViewModelHelper
    private var cancellables: [Shared.Closeable] = []

    init() {
        self.helper = JoinViewModelHelper()
        startObserving()
    }

    private func startObserving() {
        let stateCancellable = helper.observeState { [weak self] state in
            Task { @MainActor [weak self] in
                guard let self else { return }
                self.isAuthenticated = state.isAuthenticated
                self.form = state.form
            }
        }
        cancellables.append(stateCancellable)
    }

    func onTokenChanged(_ token: String) { helper.onTokenChanged(token: token) }
    func previewInvite() { helper.previewInvite() }
    func onJoinClicked() { helper.onJoinClicked() }
    func onBackClicked() { helper.onBackClicked() }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}

extension Shared.JoinFormState {
    /// A blank form, before anything is typed. Kotlin's default arguments don't reach Swift.
    static let empty = Shared.JoinFormState(
        tokenInput: "",
        isLoadingPreview: false,
        preview: nil,
        previewError: nil,
        isJoining: false,
        joinError: nil
    )
}
