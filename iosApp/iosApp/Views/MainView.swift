import SwiftUI
import Shared
import DesignSystem

/// The signed-in app: the first screen of the tab showing, and the bottom bar. It's the root of
/// the app's one `NavigationStack` (`ContentView`), so the screens a tab pushes cover it, bar
/// included.
struct MainView: View {
    let userId: String
    @EnvironmentObject private var stacks: AppBackStacks
    // Tells the user when the app is offline and showing saved data (see OfflineBanner).
    @StateObject private var connectivity = ConnectivityCoordinatorWrapper()

    var body: some View {
        // This app shell (tab content + its own bottom nav) manages its own layout end to end,
        // so it should never resize/reposition when a text field somewhere inside focuses and
        // the keyboard appears. Without this, whichever ancestor above GeometryReader still
        // respects the keyboard safe area shrinks the space *it* proposes to GeometryReader,
        // and everything below — including tab bars positioned well away from the keyboard,
        // like Books' search bar at the very top — shifts to compensate, which is what was
        // making the search bar jump up toward (and partly under) the status bar the moment
        // the keyboard opened.
        GeometryReader { geometry in
            VStack(spacing: 0) {
                // Clubs, Books, and Me each own their own top bar/heading UI (ClubsListView's
                // masthead, BooksTopBar, MeTopBar), so the shared Material-style TopAppBar
                // is unused for all tabs now.

                OfflineBanner(
                    visible: connectivity.isOffline,
                    text: "You're offline. Showing saved data.",
                    // Wine fill carries up under the status bar (as on Android); the icons are
                    // forced light below so they stay readable on it in both themes.
                    extendsUnderStatusBar: true
                )

                // Content area
                Group {
                    switch stacks.currentTab {
                    case .clubs: ClubsView(userId: userId)
                    case .books: BooksView()
                    default: MeView(userId: userId)
                    }
                }
                // Every screen owns its top bar; the system one is unused
                .toolbar(.hidden, for: .navigationBar)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color.kluvsBackground)

                MaterialBottomNavBar(selectedTab: stacks.currentTab, onTabSelected: stacks.onTabSelected)
            }
            .background(Color.kluvsBackground)
            .ignoresSafeArea(edges: .bottom)
        }
        .ignoresSafeArea(.keyboard, edges: .all)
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
    MainView(userId: "1")
        .environmentObject(AppBackStacks())
        .environmentObject(RootSnackbars())
}
