import SwiftUI
import Shared
import DesignSystem

/// The signed-in app: the showing tab's stack, and the bottom bar, which shows at every depth.
/// The tab's `NavigationStack` lives here, under the bar, so the screens a tab pushes keep it.
struct HomeView: View {
    let userId: String
    @EnvironmentObject private var stacks: AppBackStacks
    // Tells the user when the app is offline and showing saved data (see OfflineBanner).
    @StateObject private var connectivity = ConnectivityCoordinatorWrapper()

    var body: some View {
        // On a tab's own screen, this app shell (tab content + its own bottom nav) manages its own
        // layout end to end, so it should never resize/reposition when a text field somewhere
        // inside focuses and the keyboard appears. Without this, whichever ancestor above
        // GeometryReader still respects the keyboard safe area shrinks the space *it* proposes to
        // GeometryReader, and everything below — including tab bars positioned well away from the
        // keyboard, like Books' search bar at the very top — shifts to compensate, which is what
        // was making the search bar jump up toward (and partly under) the status bar the moment
        // the keyboard opened.
        // Screens a tab pushes (a discussion's composer, Settings' fields) need the keyboard
        // avoided instead, so there the shell respects it and the bar rides above the keyboard.
        GeometryReader { _ in
            VStack(spacing: 0) {
                OfflineBanner(
                    visible: connectivity.isOffline,
                    text: "You're offline. Showing saved data.",
                    // Wine fill carries up under the status bar (as on Android); the icons are
                    // forced light below so they stay readable on it in both themes.
                    extendsUnderStatusBar: true
                )

                NavigationStack(path: $stacks.tabPath) {
                    DestinationView(destination: stacks.currentTab.destination, userId: userId)
                        // Every screen owns its top bar; the system one is unused
                        .toolbar(.hidden, for: .navigationBar)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .background(KluvsTheme.colors.background)
                        .navigationDestination(for: ScreenRoute.self) { route in
                            DestinationView(destination: route.destination, userId: userId)
                        }
                }
                // Each tab's stack is its own: switching tabs swaps the whole stack
                .id(stacks.currentTab)

                MaterialBottomNavBar(selectedTab: stacks.currentTab, onTabSelected: stacks.onTabSelected)
            }
            .background(KluvsTheme.colors.background)
            .ignoresSafeArea(.container, edges: .bottom)
        }
        .ignoresSafeArea(stacks.tabPath.isEmpty ? .keyboard : [], edges: .all)
        .lightStatusBar(connectivity.isOffline)
    }
}

// Helper to access safe area insets
private struct SafeAreaInsetsKey: EnvironmentKey {
    static var defaultValue: EdgeInsets {
        EdgeInsets()
    }
}

extension EnvironmentValues {
    var safeAreaInsets: EdgeInsets {
        self[SafeAreaInsetsKey.self]
    }
}

#Preview {
    HomeView(userId: "1")
        .environmentObject(AppBackStacks())
        .environmentObject(RootSnackbars())
}
