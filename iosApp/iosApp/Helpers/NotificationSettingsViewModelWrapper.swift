//
//  NotificationSettingsViewModelWrapper.swift
//  iosApp
//
import Foundation
import Shared

@MainActor
class NotificationSettingsViewModelWrapper: ObservableObject {
    /// Nil until the shared ViewModel sends its first state
    @Published var state: Shared.NotificationSettingsState? = nil

    private let helper: NotificationSettingsViewModelHelper
    /// What `.screenEffects(_:)` listens to: this screen's snackbars.
    var screenEffectSource: ScreenEffectSource { helper }
    private var cancellables: [Shared.Closeable] = []

    init() {
        self.helper = NotificationSettingsViewModelHelper()
        cancellables.append(helper.observeState { [weak self] state in
            Task { @MainActor [weak self] in self?.state = state }
        })
    }

    func load(userId: String) { helper.load(userId: userId) }
    func refreshPermission() { helper.refreshPermission() }
    func onBackClicked() { helper.onBackClicked() }
    func onOpenNotificationSettings() { helper.onOpenNotificationSettings() }

    /// The system permission prompt, whose answer goes back to the ViewModel.
    func requestPermission() {
        PushNotificationDelegate.shared.requestAuthorization { [helper] granted in
            helper.onNotificationPermissionAnswered(granted: granted)
        }
    }

    func onToggleChanged(_ toggle: Shared.NotificationToggle, enabled: Bool) {
        helper.onNotificationToggleChanged(toggle: toggle, enabled: enabled)
    }

    deinit {
        cancellables.forEach { $0.close() }
        helper.close()
    }
}
