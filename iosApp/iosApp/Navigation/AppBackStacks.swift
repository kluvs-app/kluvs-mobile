import SwiftUI
import Shared

/// A `Destination` on a back stack. `id` makes each push its own entry, so the same destination
/// twice (on one stack or two tabs) gets its own view and ViewModel.
struct ScreenRoute: Hashable {
    let id = UUID()
    let destination: any Shared.Destination

    static func == (lhs: ScreenRoute, rhs: ScreenRoute) -> Bool { lhs.id == rhs.id }
    func hash(into hasher: inout Hasher) { hasher.combine(id) }
}

/// iOS's back stacks, mirroring Android's `AppBackStacks`: one per `Tab`, and the `OverTabs`
/// screens (Settings, Join) above them, or above sign-in. Applies the shared Navigator's commands
/// and the app-level resets.
///
/// SwiftUI shows them all in the app's one `NavigationStack` (nested stacks aren't supported), as
/// `path`: the showing tab's screens, then the screens over the tabs.
///
/// Every tab keeps its own stack across tab switches. An `InTab` move switches to its tab and
/// pushes there; back then pops that tab's stack. A move into a tab leaves any `OverTabs` screen
/// (Join, Settings) first.
@MainActor
final class AppBackStacks: ObservableObject {
    /// Screens over the tabs (or over sign-in).
    @Published private var overTabs: [ScreenRoute] = []
    @Published private var tabs: [Shared.Tab: [ScreenRoute]] = [.me: [], .clubs: [], .books: []]
    /// The tab showing inside `MainView`.
    @Published private(set) var currentTab: Shared.Tab = .me
    /// The tabs are the root screen: signed in.
    @Published private(set) var showsTabs = false

    // Moves into a tab sent before the tabs show (an auto-join landing mid sign-in)
    private var pending: [any Shared.Destination] = []

    /// The bottom bar shows only on the first screen of the tab showing.
    var showsBottomBar: Bool { showsTabs && path.isEmpty }

    /// What the app's `NavigationStack` shows over its root screen. Swipe-back and the system back
    /// write through it, only ever popping.
    var path: [ScreenRoute] {
        get { (showsTabs ? stack(currentTab) : []) + overTabs }
        set {
            let tabCount = showsTabs ? stack(currentTab).count : 0
            if newValue.count > tabCount {
                overTabs = Array(newValue.dropFirst(tabCount))
            } else {
                overTabs = []
                if showsTabs { tabs[currentTab] = newValue }
            }
        }
    }

    func onTabSelected(_ tab: Shared.Tab) {
        currentTab = tab
    }

    func apply(_ command: any Shared.NavCommand) {
        if let navigate = command as? Shared.NavCommandNavigate {
            self.navigate(navigate.destination)
        } else if command is Shared.NavCommandBack {
            back()
        }
    }

    /// Opens `destination` where its placement says.
    func navigate(_ destination: any Shared.Destination) {
        switch destination.placement {
        case is Shared.PlacementOverTabs:
            if !isOnTop(overTabs.last, destination) {
                overTabs.append(ScreenRoute(destination: destination))
            }
        case let inTab as Shared.PlacementInTab:
            intoTab(destination, inTab.tab)
        case is Shared.PlacementCurrentTab:
            intoTab(destination, currentTab)
        default:
            Bark.e("Unknown placement for \(destination)")
        }
    }

    /// Closes the innermost screen that can close. Returns false when there was none.
    @discardableResult
    func back() -> Bool {
        if !overTabs.isEmpty {
            overTabs.removeLast()
            return true
        }
        if showsTabs, !stack(currentTab).isEmpty {
            tabs[currentTab]?.removeLast()
            return true
        }
        Bark.w("Nothing to go back from")
        return false
    }

    /// Signed in: starts every tab fresh, on Me, then applies any move into a tab sent before the
    /// tabs showed (an auto-join after sign-in).
    func showTabs() {
        overTabs = []
        tabs = [.me: [], .clubs: [], .books: []]
        currentTab = .me
        showsTabs = true
        Bark.d("Navigation reset to the tabs")
        let held = pending
        pending = []
        held.forEach(navigate)
    }

    /// Signed out or an update required: clears every screen pushed over the root and drops any
    /// held move into a tab.
    func leaveTabs() {
        overTabs = []
        showsTabs = false
        pending = []
    }

    private func stack(_ tab: Shared.Tab) -> [ScreenRoute] { tabs[tab] ?? [] }

    private func intoTab(_ destination: any Shared.Destination, _ tab: Shared.Tab) {
        guard showsTabs else {
            Bark.d("Holding a move into a tab until the tabs show")
            pending.append(destination)
            return
        }
        // Leave any screen over the tabs (e.g. Join, after joining)
        overTabs = []
        currentTab = tab
        if !isOnTop(stack(tab).last, destination) {
            tabs[tab, default: []].append(ScreenRoute(destination: destination))
        }
    }

    // A double tap sends the same move twice: open it once
    private func isOnTop(_ top: ScreenRoute?, _ destination: any Shared.Destination) -> Bool {
        guard let top = top?.destination as? NSObject else { return false }
        return top.isEqual(destination)
    }
}
