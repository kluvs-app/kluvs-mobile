---
paths:
  - "shared/src/commonMain/kotlin/com/ivangarzab/kluvs/app/**"
  - "composeApp/src/androidMain/kotlin/com/ivangarzab/kluvs/ui/**"
  - "iosApp/iosApp/**"
  - "feature/*/src/**/presentation/**"
  - "core/navigation/**"
---

# Navigation

## Two layers
- **App-level navigation** is `NavigationState`. `AppCoordinator` (`shared/.../app/AppCoordinator.kt`) observes auth state and emits `Initializing`, `Unauthenticated`, `Authenticated` or `UpdateRequired`. The platforms react: `MainNavHost` on Android, `ContentView` (through `AppCoordinatorWrapper`) on iOS. On these transitions they clear the back stack. Only app-wide states (auth, force update, later onboarding) belong here, never feature screens. It's slated to move into `:core:navigation` and merge with the layer below once that one is in place on both platforms.
- **Screen navigation** inside the signed-in app goes through `:core:navigation`. ViewModels decide where to go; each platform carries it out on its own back stack, keeping native back, swipe-back, predictive back and saved state.

## Rules
- Every screen-to-screen move is decided by a ViewModel, plain taps included. Screens send intents (`onDiscussionClicked(id)`); the ViewModel calls `BaseViewModel`'s protected `navigate(destination)` or `back()`. No Composable or SwiftUI view decides where to go.
- `navigate()` and `back()` close the screen's open modal first: the screen is being left.
- ViewModels only send commands; they never read the back stack. That keeps where the stack lives (today: each platform) an internal detail of `:core:navigation`.
- The `Navigator` (a Koin singleton) queues `NavCommand`s and delivers each one once, holding any sent before the platform listens. Exactly one root listener per platform collects `Navigator.commands`: `MainNavHost` on Android, `ContentView` on iOS (through `NavigatorHelper.observeCommands`). A ViewModel test that navigates starts Koin with a real `Navigator` and collects its commands (see `BaseViewModelTest`).
- Navigation is not a `ScreenEffect`: screen effects are dropped when no screen is listening.
- Sheets and dialogs are modals (`BaseViewModel.activeModal`), never destinations. A sheet that needs a deep link is promoted to a screen.
- Leaving the app (a browser link, the store listing) is not navigation: it's a `PlatformEffect` (see `architecture.md`).
- A screen's own back button calls `BaseViewModel.onBackClicked()`. System back, swipe-back and predictive back stay native to each platform's back stack.
- Back closes the innermost screen that can close: a screen over the tabs first, then the showing tab's top screen. At a tab's first screen, back leaves the app.
- Each platform keeps its stack rules in one plain class that applies `NavCommand`s: `AppBackStacks` on Android (`ui/navigation/AppBackStacks.kt`) and on iOS (`iosApp/iosApp/Navigation/AppBackStacks.swift`). Change both together.
- iOS has exactly one `NavigationStack`, in `ContentView`, showing `AppBackStacks.path` (the showing tab's screens, then those over the tabs) over `MainView`. Never nest another: SwiftUI merges nested stacks into one path, and with typed paths that shows blank screens or crashes (`comparisonTypeMismatch`).

## Destinations and placement
- `Destination` has one case per full screen. Each case carries the IDs needed to rebuild its parent screens, so a predefined back stack (a future deep-link Journey) can be built from destinations alone.
- Each case computes its `Placement`, so ViewModels never pick a tab:
  - `InTab(tab)`: the screen belongs to that section. The platform switches to that tab and pushes it there (`ClubDetails` → Clubs; `BookDetails` → Books). On large screens these become panes of their section.
  - `CurrentTab`: the screen is reached from several sections and is pushed on whichever tab is showing (`Discussion`, opened from Me's Up Next and from a club).
  - `OverTabs`: full screen above the tabs, on no tab's stack (`Settings`, `Join`). A move into a tab (joining from `Join`) leaves the screens over the tabs first.
- Each tab keeps its own back stack across tab switches. After an `InTab` move switched tabs, back pops the new tab's stack; there's no history of the tab you came from.
- The bottom bar shows only on a tab's first screen: it hides on deeper screens and under screens over the tabs.

### Adding a destination
1. **Write its URL first**, as if for web: `/club/<clubId>/discussion/<discussionId>`. The path is its parent chain; if the URL is awkward, the destination's shape usually is too.
2. **Carry every parent ID** in the case, not just its own.
3. **Pick its placement**: does it belong to one section (`InTab`), get reached from several (`CurrentTab`), or cover the tabs (`OverTabs`)? The URL shows parents, not placement.
4. **Check it loads from its IDs alone.** If the screen depends on another screen's state, it isn't a destination yet.

## Snackbars
- Each platform has one snackbar host at its root. A screen's screen-effect listener still listens only while its screen is on screen, but shows snackbars through the root host, so a snackbar sent right before its screen closes ("Club deleted", then `back()`) stays up on the screen below until it times out. A new snackbar replaces the one showing.
- On Android the host sits above the bottom bar while the bar shows (`RootSnackbars`, `ScreenEffectHost`).
- On iOS, `ContentView` shows `RootSnackbars` (an environment object) over everything, above the bottom bar while it shows; `.screenEffects(...)` (`ScreenEffectsModifier`) sends snackbars to it.

## Invite links (`feature/join`)
- The full-screen `JoinScreen`/`JoinView` (`Destination.Join`) is reachable **only** from an invite deep link: an App Link (Android) or Universal Link (iOS) on `app.kluvs.com` / `app.kluvs.xyz`. Typing a code by hand goes through `JoinBottomSheet` inside the authenticated Clubs tab.
- Invite URLs are built and parsed **only** by `InviteLink` in `:shared`. Never hardcode the web origin at a call site. `https://kluvs.com/join/{token}` is **not** a valid invite URL: `kluvs.com` is the marketing domain and has no such route.
