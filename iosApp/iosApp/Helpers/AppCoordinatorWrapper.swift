//
//  AppCoordinatorWrapper.swift
//  iosApp
//
//  iOS wrapper for shared AppCoordinator
//
import SwiftUI
import Shared

@MainActor
class AppCoordinatorWrapper: ObservableObject {
    /// The signed-in user's ID, or nil when signed out. Where the app shows comes from the
    /// shared Navigator instead.
    @Published var userId: String?
    /// The theme picked in Settings; nil follows the system
    @Published var colorScheme: ColorScheme?

    private let helper: AppCoordinatorHelper
    private var cancellable: Shared.Closeable?
    private var themeCancellable: Shared.Closeable?

    init() {
        self.helper = AppCoordinatorHelper()
        startObserving()
    }

    private func startObserving() {
        cancellable = helper.observeUserId { [weak self] userId in
            Task { @MainActor [weak self] in
                self?.userId = userId
            }
        }
        themeCancellable = helper.observeThemePreference { [weak self] theme in
            Task { @MainActor [weak self] in
                self?.colorScheme = switch theme {
                case .dark: .dark
                case .light: .light
                default: nil
                }
            }
        }
    }

    func onUpdateApp() {
        helper.onUpdateApp()
    }

    deinit {
        cancellable?.close()
        themeCancellable?.close()
    }
}
