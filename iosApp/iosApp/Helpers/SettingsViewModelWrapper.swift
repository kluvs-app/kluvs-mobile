//
//  SettingsViewModelWrapper.swift
//  iosApp
//
import Swift
import Shared

@MainActor
class SettingsViewModelWrapper: ObservableObject {
    @Published var isLoading: Bool = true
    @Published var error: String? = nil
    @Published var profile: Shared.EditableProfile? = nil
    @Published var editedName: String = ""
    @Published var editedHandle: String = ""
    @Published var isSaving: Bool = false
    @Published var saveError: String? = nil
    @Published var handleError: String? = nil
    @Published var hasChanges: Bool = false
    @Published var isUploadingAvatar: Bool = false
    @Published var newPasswordField: String = ""
    @Published var confirmPasswordField: String = ""
    @Published var newPasswordError: String? = nil
    @Published var confirmPasswordError: String? = nil
    @Published var isChangingPassword: Bool = false
    @Published var changePasswordGeneralError: Shared.AuthError? = nil
    // The open sheet or dialog — owned by the shared ViewModel, see BaseViewModel.activeModal
    @Published var activeModal: Shared.SettingsModal? = nil
    @Published var isDeletingAccount: Bool = false
    // Push notification toggles; nil until loaded
    @Published var notificationPreferences: Shared.NotificationPreferences? = nil
    @Published var isLoadingNotificationPreferences: Bool = false
    @Published var notificationPreferencesError: String? = nil
    @Published var isNotificationPermissionDenied: Bool = false

    private let helper: SettingsViewModelHelper
    /// What `.screenEffects(_:)` listens to: this screen's snackbars.
    var screenEffectSource: ScreenEffectSource { helper }
    private var cancellables: [Shared.Closeable] = []

    init() {
        self.helper = SettingsViewModelHelper()
        startObserving()
    }

    private func startObserving() {
        let stateCancellable = helper.observeState { [weak self] state in
            Task { @MainActor [weak self] in
                guard let self else { return }
                self.isLoading = state.isLoading
                self.error = state.error
                self.profile = state.profile
                self.editedName = state.editedName
                self.editedHandle = state.editedHandle
                self.isSaving = state.isSaving
                self.saveError = state.saveError
                self.handleError = state.handleError
                self.hasChanges = state.hasChanges
                self.isUploadingAvatar = state.isUploadingAvatar
                self.newPasswordField = state.newPasswordField
                self.confirmPasswordField = state.confirmPasswordField
                self.newPasswordError = state.newPasswordError
                self.confirmPasswordError = state.confirmPasswordError
                self.isChangingPassword = state.isChangingPassword
                self.changePasswordGeneralError = state.changePasswordGeneralError
                self.isDeletingAccount = state.isDeletingAccount
                self.notificationPreferences = state.notificationPreferences
                self.isLoadingNotificationPreferences = state.isLoadingNotificationPreferences
                self.notificationPreferencesError = state.notificationPreferencesError
                self.isNotificationPermissionDenied = state.isNotificationPermissionDenied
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

    func loadProfile(userId: String) {
        helper.loadProfile(userId: userId)
    }

    func onNameChanged(_ name: String) {
        helper.onNameChanged(name: name)
    }

    func onHandleChanged(_ handle: String) {
        helper.onHandleChanged(handle: handle)
    }

    func onSaveProfile() {
        helper.onSaveProfile()
    }

    func uploadAvatar(imageData: Data) {
        let byteArray = KotlinByteArray(size: Int32(imageData.count))
        imageData.withUnsafeBytes { (bytes: UnsafeRawBufferPointer) in
            if let baseAddress = bytes.baseAddress {
                for i in 0..<imageData.count {
                    byteArray.set(index: Int32(i), value: Int8(bitPattern: baseAddress.load(fromByteOffset: i, as: UInt8.self)))
                }
            }
        }
        helper.uploadAvatar(imageData: byteArray)
    }

    func onAvatarPickFailed(reason: String?) {
        helper.onAvatarPickFailed(reason: reason)
    }

    // Sheets and dialogs
    func onOpenModal(_ modal: Shared.SettingsModal) { helper.onOpenModal(modal: modal) }
    func onDismissModal() { helper.onDismissModal() }
    func onBackClicked() { helper.onBackClicked() }

    func onNewPasswordFieldChanged(_ value: String) {
        helper.onNewPasswordFieldChanged(value: value)
    }

    func onConfirmPasswordFieldChanged(_ value: String) {
        helper.onConfirmPasswordFieldChanged(value: value)
    }

    func onSubmitChangePassword() {
        helper.onSubmitChangePassword()
    }

    func onDeleteAccountConfirmed() {
        helper.onDeleteAccountConfirmed()
    }

    // Notifications
    func loadNotificationPreferences() { helper.loadNotificationPreferences() }
    func refreshNotificationPermission() { helper.refreshNotificationPermission() }
    func onOpenNotificationSettings() { helper.onOpenNotificationSettings() }
    func onNotificationToggleChanged(_ toggle: Shared.NotificationToggle, enabled: Bool) {
        helper.onNotificationToggleChanged(toggle: toggle, enabled: enabled)
    }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}
