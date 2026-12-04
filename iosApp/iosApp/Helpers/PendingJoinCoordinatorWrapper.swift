//
//  PendingJoinCoordinatorWrapper.swift
//  iosApp
//
//  iOS wrapper for shared PendingJoinCoordinator
//
import Swift
import Shared

@MainActor
class PendingJoinCoordinatorWrapper: ObservableObject {
    /// Called with the message of a failed auto-join after sign-in. A successful one navigates
    /// through the shared Navigator instead.
    var onAutoJoinFailed: (String?) -> Void = { _ in }

    /// Token from an invite Universal Link awaiting navigation to the Join screen.
    /// Consumed via `onConsumeIncomingInviteToken()` once the view has routed.
    @Published var incomingInviteToken: String? = nil

    private let helper: PendingJoinCoordinatorHelper
    private var cancellable: Shared.Closeable?
    private var inviteCancellable: Shared.Closeable?

    init() {
        self.helper = PendingJoinCoordinatorHelper()
        startObserving()
    }

    private func startObserving() {
        cancellable = helper.observeAutoJoinFailures { [weak self] message in
            Task { @MainActor [weak self] in
                self?.onAutoJoinFailed(message)
            }
        }
        inviteCancellable = helper.observeIncomingInviteToken { [weak self] token in
            Task { @MainActor [weak self] in
                guard let self else { return }
                self.incomingInviteToken = token
            }
        }
    }

    func setPendingToken(_ token: String) { helper.setPendingToken(token: token) }

    /// Returns true when `url` was a recognized invite link, so the caller can fall through
    /// to other URL handlers when it wasn't.
    @discardableResult
    func onInviteLinkOpened(_ url: URL) -> Bool {
        helper.onInviteLinkOpened(url: url.absoluteString)
    }

    func onConsumeIncomingInviteToken() {
        helper.onConsumeIncomingInviteToken()
        incomingInviteToken = nil
    }

    deinit {
        cancellable?.close()
        inviteCancellable?.close()
    }
}
