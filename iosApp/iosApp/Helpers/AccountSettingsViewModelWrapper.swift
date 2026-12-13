//
//  AccountSettingsViewModelWrapper.swift
//  iosApp
//
import Foundation
import AuthenticationServices
import Shared

@MainActor
class AccountSettingsViewModelWrapper: ObservableObject {
    /// Nil until the shared ViewModel sends its first state
    @Published var state: Shared.AccountSettingsState? = nil
    // The open sheet or dialog — owned by the shared ViewModel, see BaseViewModel.activeModal
    @Published var activeModal: Shared.AccountSettingsModal? = nil

    private let helper: AccountSettingsViewModelHelper
    /// What `.screenEffects(_:)` listens to: this screen's snackbars.
    var screenEffectSource: ScreenEffectSource { helper }
    private var cancellables: [Shared.Closeable] = []

    init() {
        self.helper = AccountSettingsViewModelHelper()
        cancellables.append(helper.observeState { [weak self] state in
            Task { @MainActor [weak self] in self?.state = state }
        })
        cancellables.append(helper.observeModal { [weak self] modal in
            Task { @MainActor [weak self] in self?.activeModal = modal }
        })
    }

    func load(userId: String) { helper.load(userId: userId) }
    func onBackClicked() { helper.onBackClicked() }
    func onOAuthCallback(_ url: URL) { helper.onOAuthCallback(callbackUrl: url.absoluteString) }

    /// Apple links natively, with Sign in with Apple; the others link through the browser.
    func onLinkClicked(_ provider: Shared.AuthProvider) {
        guard provider == .apple else {
            helper.onLinkClicked(provider: provider)
            return
        }
        AppleSignInHandler.shared.signIn { [helper] result in
            switch result {
            case .success(let idToken):
                helper.onAppleIdTokenReceived(idToken: idToken)
            case .failure(let error):
                // Cancelling the Apple sheet isn't a failure
                if let authError = error as? ASAuthorizationError, authError.code == .canceled { return }
                helper.onAppleSignInFailed(reason: error.localizedDescription)
            }
        }
    }

    func onUnlinkConfirmed(_ provider: Shared.AuthProvider) { helper.onUnlinkConfirmed(provider: provider) }

    // Password sheet
    func onNewPasswordChanged(_ value: String) { helper.onNewPasswordChanged(value: value) }
    func onConfirmPasswordChanged(_ value: String) { helper.onConfirmPasswordChanged(value: value) }
    func onSubmitPassword() { helper.onSubmitPassword() }

    // Sheets and dialogs
    func onOpenModal(_ modal: Shared.AccountSettingsModal) { helper.onOpenModal(modal: modal) }
    func onDismissModal() { helper.onDismissModal() }
    func onDeleteAccountConfirmed() { helper.onDeleteAccountConfirmed() }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}
