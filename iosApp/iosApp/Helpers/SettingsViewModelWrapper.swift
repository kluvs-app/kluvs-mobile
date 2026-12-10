//
//  SettingsViewModelWrapper.swift
//  iosApp
//
import Foundation
import Shared

@MainActor
class SettingsViewModelWrapper: ObservableObject {
    /// Nil until the shared ViewModel sends its first state
    @Published var state: Shared.SettingsState? = nil
    // The open sheet or dialog — owned by the shared ViewModel, see BaseViewModel.activeModal
    @Published var activeModal: Shared.SettingsModal? = nil

    private let helper: SettingsViewModelHelper
    /// What `.screenEffects(_:)` listens to: this screen's snackbars.
    var screenEffectSource: ScreenEffectSource { helper }
    private var cancellables: [Shared.Closeable] = []

    init() {
        self.helper = SettingsViewModelHelper()
        cancellables.append(helper.observeState { [weak self] state in
            Task { @MainActor [weak self] in self?.state = state }
        })
        cancellables.append(helper.observeModal { [weak self] modal in
            Task { @MainActor [weak self] in self?.activeModal = modal }
        })
    }

    func loadProfile(userId: String) { helper.loadProfile(userId: userId) }
    func refreshSummaries() { helper.refreshSummaries() }
    func onThemeSelected(_ theme: Shared.ThemePreference) { helper.onThemeSelected(theme: theme) }
    func onNotificationsClicked() { helper.onNotificationsClicked() }
    func onAccountClicked() { helper.onAccountClicked() }

    // Edit Profile
    func onNameChanged(_ name: String) { helper.onNameChanged(name: name) }
    func onHandleChanged(_ handle: String) { helper.onHandleChanged(handle: handle) }
    func onSaveProfile() { helper.onSaveProfile() }

    func uploadAvatar(imageData: Data) {
        let bytes = [UInt8](imageData)
        let byteArray = KotlinByteArray(size: Int32(bytes.count))
        for (i, byte) in bytes.enumerated() {
            byteArray.set(index: Int32(i), value: Int8(bitPattern: byte))
        }
        helper.uploadAvatar(imageData: byteArray)
    }

    func onAvatarPickFailed(reason: String?) { helper.onAvatarPickFailed(reason: reason) }

    // Sheets and dialogs
    func onOpenModal(_ modal: Shared.SettingsModal) { helper.onOpenModal(modal: modal) }
    func onDismissModal() { helper.onDismissModal() }
    func onBackClicked() { helper.onBackClicked() }
    func onSignOutConfirmed() { helper.onSignOutConfirmed() }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}
