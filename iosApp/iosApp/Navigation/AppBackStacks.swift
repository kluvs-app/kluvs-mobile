import SwiftUI
import Shared

/// A `Destination` on a back stack. `id` makes each push its own entry, so the same destination
/// twice (on two tabs, or opened again after leaving it) gets its own view and ViewModel.
struct ScreenRoute: Hashable, Identifiable {
    let id = UUID()
    let destination: any Shared.Destination

    static func == (lhs: ScreenRoute, rhs: ScreenRoute) -> Bool { lhs.id == rhs.id }
    func hash(into hasher: inout Hasher) { hasher.combine(id) }
}

/// `Destination.Home`'s children, in bottom bar order.
enum HomeTab: CaseIterable {
    case me, clubs, books

    var destination: any Shared.Destination {
        switch self {
        case .me: Shared.DestinationMe.shared
        case .clubs: Shared.DestinationClubs.shared
        case .books: Shared.DestinationBooks.shared
        }
    }

    init?(_ destination: any Shared.Destination) {
        guard let tab = HomeTab.allCases.first(where: { isSame($0.destination, destination) }) else { return nil }
        self = tab
    }
}

/// Whether two destinations are equal (Kotlin's `equals`).
func isSame(_ lhs: (any Shared.Destination)?, _ rhs: any Shared.Destination) -> Bool {
    guard let lhs = lhs as? NSObject else { return false }
    return lhs.isEqual(rhs)
}

/// iOS's navigation state, mirroring Android's `AppBackStacks`. Applies the shared Navigator's
/// commands:
/// - `root`: the app root's child showing (Splash, Update, Login or Home). Switching it clears
///   every stack.
/// - `authPath`: Login's stack. Each of Home's tabs keeps its own, across tab switches.
/// - `presented`: a flow shown full screen over everything (Join), with its own stack.
///
/// Moves push on the stack the user is in: the presented one when it shows, otherwise the root
/// child's (Home's: the tab showing). A `NavigationStack`'s path holds the screens above its
/// first one, so each stack's first screen (Login, a tab's own screen, the presented one) isn't
/// in its path.
@MainActor
final class AppBackStacks: ObservableObject {
    @Published private(set) var root: any Shared.Destination = Shared.DestinationSplash.shared
    /// Screens above Login.
    @Published var authPath: [ScreenRoute] = []
    @Published private var tabs: [HomeTab: [ScreenRoute]] = [:]
    /// The tab showing inside Home.
    @Published private(set) var currentTab: HomeTab = .me
    /// The first screen of the flow presented over everything, if any.
    @Published private(set) var presented: ScreenRoute?
    /// Screens above `presented`.
    @Published var presentedPath: [ScreenRoute] = []

    var showsHome: Bool { isSame(root, Shared.DestinationHome.shared) }

    /// The bottom bar shows at every depth of Home, unless a flow is presented over it.
    var showsBottomBar: Bool { showsHome && presented == nil }

    /// The screens above the showing tab's own, for Home's `NavigationStack`. Swipe-back and the
    /// system back write through it.
    var tabPath: [ScreenRoute] {
        get { tabs[currentTab] ?? [] }
        set { tabs[currentTab] = newValue }
    }

    /// A bottom bar tap. Tapping the tab showing goes back to its first screen.
    func onTabSelected(_ tab: HomeTab) {
        if tab == currentTab { tabs[tab] = [] } else { currentTab = tab }
    }

    func apply(_ command: any Shared.NavCommand) {
        switch command {
        case let navigate as Shared.NavCommandNavigate: self.navigate(navigate.destination)
        case is Shared.NavCommandBack: back()
        case is Shared.NavCommandExit: exit()
        case let present as Shared.NavCommandPresent: self.present(present.destination)
        case let open as Shared.NavCommandOpen: self.open(open.destination)
        case let switchTo as Shared.NavCommandSwitchTo: self.switchTo(switchTo.destination)
        default: Bark.e("Unknown navigation command: \(command)")
        }
    }

    /// Closes the presented flow.
    func exit() {
        presented = nil
        presentedPath = []
    }

    // MARK: - Commands

    /// Pushes `destination` where the user is, or goes back to it if it's already there.
    private func navigate(_ destination: any Shared.Destination) {
        guard let stack = currentStack else {
            Bark.w("Nowhere to push \(destination) on \(root)")
            return
        }
        if isSame(firstScreen(of: stack), destination) {
            setPath(of: stack, to: [])
            return
        }
        var path = path(of: stack)
        if let index = path.firstIndex(where: { isSame($0.destination, destination) }) {
            setPath(of: stack, to: Array(path.prefix(through: index)))
        } else {
            path.append(ScreenRoute(destination: destination))
            setPath(of: stack, to: path)
        }
    }

    /// Closes the screen on top, or the presented flow on its first screen.
    private func back() {
        if let stack = currentStack, !path(of: stack).isEmpty {
            var path = path(of: stack)
            path.removeLast()
            setPath(of: stack, to: path)
        } else if presented != nil {
            exit()
        } else {
            Bark.w("Nothing to go back from")
        }
    }

    /// Shows `destination`'s flow over everything, in place of any flow presented already.
    private func present(_ destination: any Shared.Destination) {
        presentedPath = []
        presented = ScreenRoute(destination: destination)
    }

    /// Dismisses any presented flow and rebuilds `destination`'s parent chain under the root
    /// child showing: switches Home to the tab it leads through, and resets that stack to the
    /// chain. Never switches the root itself, which is the AppCoordinator's call.
    private func open(_ destination: any Shared.Destination) {
        var chain: [any Shared.Destination] = []
        var next: (any Shared.Destination)? = destination
        while let current = next {
            chain.insert(current, at: 0)
            next = current.parent
        }
        guard isSame(chain.first, root) else {
            Bark.w("Can't open \(destination) while showing \(root)")
            return
        }
        exit()
        if showsHome {
            // Home is a switcher, so its stacks start at the tab
            guard chain.count > 1, let tab = HomeTab(chain[1]) else {
                Bark.e("\(destination) isn't under one of Home's tabs")
                return
            }
            currentTab = tab
            tabs[tab] = chain.dropFirst(2).map { ScreenRoute(destination: $0) }
        } else {
            // Login's stack starts at Login
            authPath = chain.dropFirst().map { ScreenRoute(destination: $0) }
        }
    }

    /// Shows `destination` as its parent switcher's child. Nothing happens if it already shows.
    private func switchTo(_ destination: any Shared.Destination) {
        if destination.parent == nil {
            guard !isSame(root, destination) else { return }
            Bark.d("Navigation switched to \(destination)")
            root = destination
            reset()
        } else if let tab = HomeTab(destination) {
            currentTab = tab
        } else {
            Bark.e("\(destination) isn't a switcher's child")
        }
    }

    // The app root switched: every stack starts fresh
    private func reset() {
        exit()
        authPath = []
        tabs = [:]
        currentTab = .me
    }

    // MARK: - Stacks

    private enum Stack {
        case presented, auth, tab(HomeTab)
    }

    /// The stack moves push on, or nil when the root child has none (Splash, Update).
    private var currentStack: Stack? {
        if presented != nil { return .presented }
        if showsHome { return .tab(currentTab) }
        if isSame(root, Shared.DestinationLogin.shared) { return .auth }
        return nil
    }

    private func firstScreen(of stack: Stack) -> (any Shared.Destination)? {
        switch stack {
        case .presented: presented?.destination
        case .auth: Shared.DestinationLogin.shared
        case .tab(let tab): tab.destination
        }
    }

    private func path(of stack: Stack) -> [ScreenRoute] {
        switch stack {
        case .presented: presentedPath
        case .auth: authPath
        case .tab(let tab): tabs[tab] ?? []
        }
    }

    private func setPath(of stack: Stack, to path: [ScreenRoute]) {
        switch stack {
        case .presented: presentedPath = path
        case .auth: authPath = path
        case .tab(let tab): tabs[tab] = path
        }
    }
}
