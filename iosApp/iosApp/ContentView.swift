import SwiftUI
import Shared
import DesignSystem

struct ContentView: View {
    @StateObject private var appCoordinator = AppCoordinatorWrapper()
    @StateObject private var pendingJoinCoordinator = PendingJoinCoordinatorWrapper()
    @StateObject private var stacks = AppBackStacks()
    @StateObject private var snackbars = RootSnackbars()
    @State private var navigatorSubscription: Shared.Closeable?

    var body: some View {
        // The app's one stack: the showing tab's screens, then those over the tabs (Settings,
        // Join) or over sign-in (Join). SwiftUI doesn't support nesting stacks.
        NavigationStack(path: $stacks.path) {
            Group {
                switch appCoordinator.navigationState {
                case .initializing:
                    LoadingView()
                case .unauthenticated:
                    AuthView()
                case .authenticated(let userId):
                    MainView(userId: userId)
                case .updateRequired:
                    ForceUpdateView(onUpdate: appCoordinator.onUpdateApp)
                }
            }
            .navigationDestination(for: ScreenRoute.self) { route in
                screen(route.destination)
            }
        }
        .environmentObject(stacks)
        .environmentObject(snackbars)
        // The app's one snackbar host: above the bottom bar while it shows
        .overlay {
            GeometryReader { geometry in
                Color.clear
                    .snackbar($snackbars.current)
                    .padding(.bottom, stacks.showsBottomBar ? max(0, MaterialBottomNavBar.height - geometry.safeAreaInsets.bottom) : 0)
            }
            // Snackbars have no actions: taps go through to the screen
            .allowsHitTesting(false)
        }
        // Every screen-to-screen move the ViewModels decide. Signed out too: the Join screen
        // opened from an invite link has a back button.
        .onAppear {
            navigatorSubscription?.close()
            navigatorSubscription = NavigatorHelper().observeCommands { command in
                // Delivered on the main thread (see NavigatorHelper)
                MainActor.assumeIsolated { stacks.apply(command) }
            }
            pendingJoinCoordinator.onAutoJoinFailed = { message in
                snackbars.show(SnackbarData(message: message ?? "Failed to join club", variant: .danger))
            }
        }
        .onOpenURL { url in
            handleIncomingURL(url)
        }
        .onContinueUserActivity(NSUserActivityTypeBrowsingWeb) { activity in
            // Universal Links normally surface through onOpenURL, but arrive as a browsing
            // user activity in some launch paths — handle both so neither is missed.
            if let url = activity.webpageURL {
                handleIncomingURL(url)
            }
        }
        .onChange(of: appCoordinator.navigationState) { _, newState in
            switch newState {
            case .authenticated:
                stacks.showTabs()
            case .unauthenticated, .updateRequired:
                // An outdated app is hard-blocked: nothing stays pushed over the update screen
                stacks.leaveTabs()
            case .initializing:
                break
            }
            // Re-route afterwards: a deep link that landed before auth resolved would
            // otherwise be wiped by the reset above.
            routePendingInviteIfNeeded()
        }
        .onChange(of: pendingJoinCoordinator.incomingInviteToken) { _, _ in
            routePendingInviteIfNeeded()
        }
        .kluvsDismissKeyboardOnTap()
    }

    @ViewBuilder
    private func screen(_ destination: any Shared.Destination) -> some View {
        let userId: String? = {
            if case .authenticated(let userId) = appCoordinator.navigationState { return userId }
            return nil
        }()
        switch destination {
        case let club as Shared.DestinationClubDetails:
            if let userId { ClubDetailView(userId: userId, clubId: club.clubId) }
        case let discussion as Shared.DestinationDiscussion:
            DiscussionView(discussionId: discussion.discussionId)
        case let book as Shared.DestinationBookDetails:
            BookDetailView(bookId: book.bookId)
        case is Shared.DestinationSettings:
            if let userId { SettingsView(userId: userId) }
        // Reached only from an invite Universal Link. "Join with a code" inside the Clubs tab
        // opens a bottom sheet in place instead: a deep link needs a full screen it can land on
        // before auth resolves, plus the hand-off to sign-in below.
        case let join as Shared.DestinationJoin:
            JoinView(
                initialToken: join.token,
                onNeedsSignIn: { token in
                    pendingJoinCoordinator.setPendingToken(token)
                    stacks.leaveTabs()
                }
            )
        default:
            let _ = Bark.e("Unknown screen: \(destination)")
            EmptyView()
        }
    }

    /// Invite links are checked first; anything else falls through to the OAuth handler, which
    /// is what received every URL before deep links existed. The two can't collide — invite
    /// links are https, OAuth callbacks use the `kluvs` scheme.
    private func handleIncomingURL(_ url: URL) {
        if pendingJoinCoordinator.onInviteLinkOpened(url) { return }
        OAuthCallbackHandler.shared.handleCallback(url)
    }

    /// Opens the Join screen for a deep-linked invite once auth has resolved. Works signed in
    /// or out — JoinView handles both, handing off to auth itself when the user taps Join.
    private func routePendingInviteIfNeeded() {
        guard let token = pendingJoinCoordinator.incomingInviteToken else { return }
        if case .initializing = appCoordinator.navigationState { return }
        // Leave the token pending: an outdated app can't open Join
        if case .updateRequired = appCoordinator.navigationState { return }

        stacks.navigate(Shared.DestinationJoin(token: token))
        pendingJoinCoordinator.onConsumeIncomingInviteToken()
    }
}

struct ContentView_Previews: PreviewProvider {
    static var previews: some View {
        ContentView()
    }
}
