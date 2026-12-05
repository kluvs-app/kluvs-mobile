//
//  AppCoordinatorWrapper.swift
//  iosApp
//
//  iOS wrapper for shared AppCoordinator
//
import Swift
import Shared

@MainActor
class AppCoordinatorWrapper: ObservableObject {
    /// The signed-in user's ID, or nil when signed out. Where the app shows comes from the
    /// shared Navigator instead.
    @Published var userId: String?

    private let helper: AppCoordinatorHelper
    private var cancellable: Shared.Closeable?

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
    }

    func onUpdateApp() {
        helper.onUpdateApp()
    }

    deinit {
        cancellable?.close()
    }
}
