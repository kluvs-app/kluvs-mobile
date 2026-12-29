//
//  JoinViewModelWrapper.swift
//  iosApp
//
import Swift
import Shared

/// The Join screen's bridge to the shared `JoinViewModel`. Mirrors `JoinState`, derived values
/// included; join outcomes arrive as screen effects (`screenEffectSource`).
@MainActor
class JoinViewModelWrapper: ObservableObject {
    @Published var codeInput: String = ""
    @Published var codeError: String? = nil
    @Published var invitation: Shared.InvitationStatus = Shared.InvitationStatus.Idle.shared
    @Published var showsCodeField: Bool = true
    @Published var isCodeFieldEnabled: Bool = true
    @Published var showsCodeLine: Bool = false
    @Published var shortCode: String? = nil
    @Published var showsJoin: Bool = true
    @Published var canJoin: Bool = false
    @Published var isJoining: Bool = false

    private let helper: JoinViewModelHelper
    /// What `.screenEffects(_:)` listens to: this screen's snackbars.
    var screenEffectSource: ScreenEffectSource { helper }
    private var cancellables: [Shared.Closeable] = []

    init() {
        self.helper = JoinViewModelHelper()
        startObserving()
    }

    private func startObserving() {
        let stateCancellable = helper.observeState { [weak self] state in
            Task { @MainActor [weak self] in
                guard let self else { return }
                self.codeInput = state.codeInput
                self.codeError = state.codeError?.resolve()
                self.invitation = state.invitation
                self.showsCodeField = state.showsCodeField
                self.isCodeFieldEnabled = state.isCodeFieldEnabled
                self.showsCodeLine = state.showsCodeLine
                self.shortCode = state.shortCode
                self.showsJoin = state.showsJoin
                self.canJoin = state.canJoin
                self.isJoining = state.isJoining
            }
        }
        cancellables.append(stateCancellable)
    }

    func onStart(initialToken: String?) { helper.onStart(initialToken: initialToken) }
    func onCodeChanged(_ text: String) { helper.onCodeChanged(text: text) }
    func onRetry() { helper.onRetry() }
    func onChangeCode() { helper.onChangeCode() }
    func onTryAnotherCode() { helper.onTryAnotherCode() }
    func onJoinClicked() { helper.onJoinClicked() }
    func onBackClicked() { helper.onBackClicked() }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}
