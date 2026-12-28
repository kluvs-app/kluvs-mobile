import SwiftUI
import Shared
import DesignSystem

/// The app's root: the app root's child showing (see `AppBackStacks.root`), any flow presented
/// over it, and the one listener that applies the shared Navigator's commands.
///
/// Each stack is its own `NavigationStack`, and only one shows per presentation: Login's, or the
/// showing tab's inside `HomeView`, plus the presented flow's in its full-screen cover. Never nest
/// one inside another: SwiftUI merges nested stacks into one path.
struct ContentView: View {
    @StateObject private var appCoordinator = AppCoordinatorWrapper()
    @StateObject private var pendingJoinCoordinator = PendingJoinCoordinatorWrapper()
    @StateObject private var stacks = AppBackStacks()
    @StateObject private var snackbars = RootSnackbars()
    @State private var navigatorSubscription: Shared.Closeable?

    var body: some View {
        Group {
            switch stacks.root {
            case is Shared.DestinationUpdate:
                ForceUpdateView(onUpdate: appCoordinator.onUpdateApp)
            case is Shared.DestinationLogin:
                NavigationStack(path: $stacks.authPath) {
                    DestinationView(destination: Shared.DestinationLogin.shared, userId: nil)
                        .navigationDestination(for: ScreenRoute.self) { route in
                            DestinationView(destination: route.destination, userId: nil)
                        }
                }
            case is Shared.DestinationHome:
                if let userId = appCoordinator.userId {
                    HomeView(userId: userId)
                }
            default:
                // Session restore and the update check
                LoadingView()
            }
        }
        .fullScreenCover(item: presentedBinding) { route in
            NavigationStack(path: $stacks.presentedPath) {
                DestinationView(destination: route.destination, userId: appCoordinator.userId)
                    .navigationDestination(for: ScreenRoute.self) { pushed in
                        DestinationView(destination: pushed.destination, userId: appCoordinator.userId)
                    }
            }
            .environmentObject(stacks)
            .environmentObject(snackbars)
            // The cover hides the root's snackbar host, so it shows its own
            .modifier(SnackbarHost(snackbars: snackbars, aboveBottomBar: false))
            .kluvsDismissKeyboardOnTap()
        }
        .environmentObject(stacks)
        .environmentObject(snackbars)
        // The app's one snackbar host: above the bottom bar while it shows
        .modifier(SnackbarHost(snackbars: snackbars, aboveBottomBar: stacks.showsBottomBar))
        // Every move, the app root's switches included
        .onAppear {
            navigatorSubscription?.close()
            navigatorSubscription = NavigatorHelper().observeCommands { command in
                // Delivered on the main thread (see NavigatorHelper)
                MainActor.assumeIsolated { stacks.apply(command) }
            }
            pendingJoinCoordinator.onAutoJoinFailed = { message in
                snackbars.show(SnackbarData(message: message ?? String(localized: "join_failed"), variant: .danger))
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
        .kluvsDismissKeyboardOnTap()
        .preferredColorScheme(appCoordinator.colorScheme)
    }

    /// Dismissing the cover (it has no swipe-down, but the system can) closes the flow.
    private var presentedBinding: Binding<ScreenRoute?> {
        Binding(
            get: { stacks.presented },
            set: { if $0 == nil { stacks.exit() } }
        )
    }

    /// Invite links are checked first; anything else falls through to the OAuth handler, which
    /// is what received every URL before deep links existed. The two can't collide — invite
    /// links are https, OAuth callbacks use the `kluvs` scheme.
    private func handleIncomingURL(_ url: URL) {
        if pendingJoinCoordinator.onInviteLinkOpened(url) { return }
        OAuthCallbackHandler.shared.handleCallback(url)
    }
}

/// Shows `RootSnackbars` at the bottom, above the bottom bar when `aboveBottomBar`.
private struct SnackbarHost: ViewModifier {
    @ObservedObject var snackbars: RootSnackbars
    let aboveBottomBar: Bool

    func body(content: Content) -> some View {
        content.overlay {
            GeometryReader { geometry in
                Color.clear
                    .snackbar($snackbars.current)
                    .padding(.bottom, aboveBottomBar ? max(0, MaterialBottomNavBar.height - geometry.safeAreaInsets.bottom) : 0)
            }
            // Snackbars have no actions: taps go through to the screen
            .allowsHitTesting(false)
        }
    }
}

struct ContentView_Previews: PreviewProvider {
    static var previews: some View {
        ContentView()
    }
}
