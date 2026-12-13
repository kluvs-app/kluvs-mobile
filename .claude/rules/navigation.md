---
paths:
  - "shared/src/commonMain/kotlin/com/ivangarzab/kluvs/app/**"
  - "composeApp/src/androidMain/kotlin/com/ivangarzab/kluvs/ui/**"
  - "iosApp/iosApp/**"
  - "feature/*/src/**/presentation/**"
  - "core/navigation/**"
---

# Navigation

## One tree of destinations
- `Destination` (`:core:navigation`) is one flat sealed list, one case per full screen, in one file. Each case's optional `parent` places it in one tree:
  - **Switchers** show one child at a time. The **app root** (no parent: Splash, Update, Login, Home) clears every stack when it switches. **`Home`** (parent of Me, Clubs, Books: the bottom bar) keeps each tab's stack.
  - **Stacks** push and pop: Login's (Login → Signup | ForgotPassword), each tab's, and a presented flow's (Join → Login).
  - **Presented flows** show full screen over everything with their own stack (Join, from an invite link). They have no parent; the command says how they open.
- A screen pushed on a stack (ClubDetails, Discussion, BookDetails, Settings) still has a parent: the screen it opens on from outside. The **parent chain** is what `open()` rebuilds, the default journey for a deep link: `Discussion` opens as Clubs → the club → the discussion. It follows the destination's URL (`/club/<clubId>/discussion/<discussionId>`).
- The **Navigator** is the only navigation channel. `AppCoordinator` picks the app root's child (Update, then auth state) and switches to it through the Navigator like any other move. Only app-wide conditions (auth, force update, later onboarding) pick the root's child, never feature screens.

## Moves
`BaseViewModel` has a protected helper for each `NavCommand`; `AppCoordinator`, `PendingJoinCoordinator` and `PushNotificationManager` use the `Navigator` directly.
- `navigate(destination)`: push on the stack the user is in (the presented flow's when one shows, otherwise the root child's: the showing tab's on Home). If it's already on that stack, go back to it instead, so no destination shows twice. A screen reached from several sections (Discussion from Me's Up Next and from a club) is pushed on whichever tab is showing.
- `back()`: close the screen on top. On a presented flow's first screen, close the flow.
- `exit()`: close the presented flow.
- `present(destination)`: show its flow over everything, in place of any flow presented already.
- `open(destination)`: from outside any stack (an auto-join, later deep links). Dismiss any presented flow, switch Home to the tab the chain leads through, and reset that tab's stack to the chain, keeping the tab's own first screen. Requires a parent. Never switches the app root.
- `switchTo(destination)`: show it as its parent switcher's child (the app root when it has no parent). Does nothing if it already shows, so a re-sent switch after process death leaves the restored stacks alone. Splash is never sent: a cold start begins on it. Android starts a new Activity on `AppCoordinator.currentRoot`, since Back can destroy the Activity while the process lives on and the switch isn't sent again.

## Rules
- Every screen-to-screen move is decided by a ViewModel, plain taps included. Screens send intents (`onDiscussionClicked(id)`); the ViewModel calls one of the moves. No Composable or SwiftUI view decides where to go. The bottom bar is the one exception: tab taps are platform chrome.
- The moves close the screen's open modal first: the screen is being left.
- ViewModels only send commands; they never read the back stack. That keeps where the stack lives (today: each platform) an internal detail of `:core:navigation`.
- The `Navigator` (a Koin singleton) queues `NavCommand`s and delivers each one once, holding any sent before the platform listens. Exactly one root listener per platform collects `Navigator.commands`: `MainNavHost` on Android, `ContentView` on iOS (through `NavigatorHelper.observeCommands`). A ViewModel test that navigates starts Koin with a real `Navigator` and collects its commands (see `BaseViewModelTest`).
- Navigation is not a `ScreenEffect`: screen effects are dropped when no screen is listening.
- Sheets and dialogs are modals (`BaseViewModel.activeModal`), never destinations. A sheet that needs a deep link is promoted to a screen.
- Leaving the app (a browser link, the store listing) is not navigation: it's a `PlatformEffect` (see `architecture.md`).
- A screen's own back button calls `BaseViewModel.onBackClicked()`. System back, swipe-back and predictive back stay native to each platform's stacks.
- Each tab keeps its own stack across tab switches. Tapping the tab showing goes back to its first screen. At a tab's first screen, back leaves the app.
- The bottom bar shows at every depth of Home, and hides only under a presented flow.

## Platforms
- Each platform keeps its stack rules in one plain class that applies `NavCommand`s: `AppBackStacks` on Android (`ui/navigation/AppBackStacks.kt`) and on iOS (`iosApp/iosApp/Navigation/AppBackStacks.swift`). Change both together; `AppBackStacksTest` covers Android's.
- Each platform maps a destination to its screen in one place: `DestinationScreen` on Android, `DestinationView` on iOS. Every stack renders through it. A new destination adds a case to both.
- Android: `MainNavHost` gets the app-level coordinators with `koinInject()`, never `koinViewModel()`: they're singletons, and an Activity that owned them would cancel their scopes for good when Back destroys it. It switches on `AppBackStacks.root` and shows the presented flow over it. Each stack is its own `NavDisplay` (Navigation 3), keyed by `ScreenKey(destination)`.
- iOS: `ContentView` switches on `AppBackStacks.root`. Login's stack and the showing tab's stack (inside `HomeView`, above the bottom bar) are each a `NavigationStack`; a presented flow gets its own in a `fullScreenCover`. Only one `NavigationStack` per presentation: never nest one inside another, since SwiftUI merges nested stacks into one path, and with typed paths that shows blank screens or crashes (`comparisonTypeMismatch`). A `NavigationStack`'s path holds the screens above its first one.

### Adding a destination
1. **Write its URL first**, as if for web: `/club/<clubId>/discussion/<discussionId>`. The path is its parent chain; if the URL is awkward, the destination's shape usually is too.
2. **Set its `parent`** to the last screen of that URL path, and **carry every parent ID** in the case, not just its own, so `open()` can rebuild the chain from the destination alone.
3. **Pick how it's reached**: pushed (`navigate`), presented over everything (`present`, no parent), or a switcher's child (`switchTo`).
4. **Check it loads from its IDs alone.** If the screen depends on another screen's state, it isn't a destination yet.
5. **Map it** in `DestinationScreen` and `DestinationView`.

## Snackbars
- Each platform has one snackbar host at its root. A screen's screen-effect listener still listens only while its screen is on screen, but shows snackbars through the root host, so a snackbar sent right before its screen closes ("Club deleted", then `back()`) stays up on the screen below until it times out. A new snackbar replaces the one showing.
- On Android the host sits above the bottom bar while the bar shows (`RootSnackbars`, `ScreenEffectHost`).
- On iOS, `ContentView` shows `RootSnackbars` (an environment object) over everything, above the bottom bar while it shows; `.screenEffects(...)` (`ScreenEffectsModifier`) sends snackbars to it. A presented flow's full-screen cover hides that host, so the cover shows its own.

## Invite links (`feature/join`)
- `JoinScreen`/`JoinView` (`Destination.Join`) is the only place to join a club. It's presented from an invite deep link (an App Link on Android, a Universal Link on iOS, on `app.kluvs.com` / `app.kluvs.xyz`) with the code pre-filled and previewed, and from "Join with a code" on the Clubs list (`ClubsViewModel.onJoinWithCodeClicked()` → `present(Destination.Join())`) with an empty field. A successful join `open`s the club in the Clubs tab.
- The platform hands the URL to `PendingJoinCoordinator.onInviteLinkOpened`, which holds the token until the app shows Login or Home (a link can arrive during the splash or the update screen), then presents the Join flow.
- Joining signed out: `JoinViewModel` keeps the invite (`JoinAfterSignInUseCase` → `JoinRepository.setPendingInvite`) and pushes Login on the Join flow. Signing in switches the app root to Home, which closes the flow; `PendingJoinCoordinator` then joins the club and `open`s it in the Clubs tab.
- Invite URLs are built **only** by `BuildInviteLinkUseCase` and parsed **only** by `ParseInviteLinkUseCase`, both in `:core:data` (`ClubDetailsViewModel` puts the built URL in its state; `PendingJoinCoordinator` injects the parser; the Join screen's `ParseInviteCodeUseCase` wraps it for pasted links). Views never build or parse them. The web origin is `WEB_APP_URL` in `:core:network`'s BuildKonfig. Never hardcode the web origin at a call site. `https://kluvs.com/join/{token}` is **not** a valid invite URL: `kluvs.com` is the marketing domain and has no such route.

## Tapped notifications (`core/notifications`)
- Each platform hands the tap's data to `PushNotificationManager`, which maps it to a `Destination` and holds it until `HomeNavigation.isHomeShown` (implemented by `AppCoordinator`), then `open`s it. A tap during the splash or signed out waits for Home the same way an invite link does.
