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
- **App-level navigation** is `NavigationState`. `AppCoordinator` (`shared/.../app/AppCoordinator.kt`) observes auth state and emits `Initializing`, `Unauthenticated`, `Authenticated` or `UpdateRequired`. The platforms react: `MainActivity` on Android, `AppCoordinatorWrapper` on iOS. On these transitions they clear the back stack. Only app-wide states (auth, force update, later onboarding) belong here, never feature screens. It's slated to move into `:core:navigation` and merge with the layer below once that one is in place on both platforms.
- **Screen navigation** inside the signed-in app goes through `:core:navigation`. ViewModels decide where to go; each platform carries it out on its own back stack, keeping native back, swipe-back, predictive back and saved state.

## Rules
- Every screen-to-screen move is decided by a ViewModel, plain taps included. Screens send intents (`onDiscussionClicked(id)`); the ViewModel calls `BaseViewModel`'s protected `navigate(destination)` or `back()`. No Composable or SwiftUI view decides where to go.
- `navigate()` and `back()` close the screen's open modal first: the screen is being left.
- ViewModels only send commands; they never read the back stack. That keeps where the stack lives (today: each platform) an internal detail of `:core:navigation`.
- The `Navigator` (a Koin singleton) queues `NavCommand`s and delivers each one once, holding any sent before the platform listens. Exactly one root listener per platform collects `Navigator.commands`. A ViewModel test that navigates starts Koin with a real `Navigator` and collects its commands (see `BaseViewModelTest`).
- Navigation is not a `ScreenEffect`: screen effects are dropped when no screen is listening.
- Sheets and dialogs are modals (`BaseViewModel.activeModal`), never destinations. A sheet that needs a deep link is promoted to a screen.
- Leaving the app (a browser link, the store listing) is not navigation: it's a `PlatformEffect` (see `architecture.md`).
- Screens that haven't migrated yet (until the Android and iOS navigation reworks land) still take `onNavigateTo…` callbacks and navigate per platform. Don't add new ones.

## Destinations and placement
- `Destination` has one case per full screen. Each case carries the IDs needed to rebuild its parent screens, so a predefined back stack (a future deep-link Journey) can be built from destinations alone.
- Each case computes its `Placement`, so ViewModels never pick a tab:
  - `InTab(tab)`: the screen belongs to that section. The platform switches to that tab and pushes it there (`ClubDetails`, `Discussion` → Clubs; `BookDetails` → Books). On large screens these become panes of their section.
  - `CurrentTab`: the screen has no section of its own (e.g. a future member profile). It's pushed on whichever tab is showing.
  - `OverTabs`: full screen above the tabs, on no tab's stack (`Settings`, `Join`).
- Open question for the platform reworks: what back does after an `InTab` move switched tabs (return to the previous tab, or pop the new tab's stack).

### Adding a destination
1. **Write its URL first**, as if for web: `/club/<clubId>/discussion/<discussionId>`. The path is its parent chain; if the URL is awkward, the destination's shape usually is too.
2. **Carry every parent ID** in the case, not just its own.
3. **Pick its placement**: does it belong to one section (`InTab`), get reached from several (`CurrentTab`), or cover the tabs (`OverTabs`)? The URL shows parents, not placement.
4. **Check it loads from its IDs alone.** If the screen depends on another screen's state, it isn't a destination yet.

## Invite links (`feature/join`)
- The full-screen `JoinScreen`/`JoinView` (`NavDestinations.JOIN`) is reachable **only** from an invite deep link: an App Link (Android) or Universal Link (iOS) on `app.kluvs.com` / `app.kluvs.xyz`. Typing a code by hand goes through `JoinBottomSheet` inside the authenticated Clubs tab.
- Invite URLs are built and parsed **only** by `InviteLink` in `:shared`. Never hardcode the web origin at a call site. `https://kluvs.com/join/{token}` is **not** a valid invite URL: `kluvs.com` is the marketing domain and has no such route.
