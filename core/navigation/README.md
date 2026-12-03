# :core:navigation

Shared navigation: where the app can go, and the queue that carries ViewModels' navigation to
each platform.

## Purpose

ViewModels decide where to navigate; each platform carries it out natively (back stack,
swipe-back, predictive back, saved state). ViewModels only send commands and never read the back
stack, so where the stack lives can change inside this module without touching them. Future
navigation code (deep-link Journeys, a shared back stack) belongs here too. Rules:
`.claude/rules/navigation.md`.

## Key Components

- **`Destination`**: a serializable sealed type, one case per full screen (never sheets). Each case
  carries the IDs needed to rebuild its parent screens.
- **`Placement`**: where a destination opens, computed by each case: `InTab(tab)`, `CurrentTab`
  or `OverTabs`.
- **`Tab`**: the bottom bar's sections, `ME`, `CLUBS`, `BOOKS`.
- **`Navigator`**: Koin singleton with `navigate(destination)` and `back()`. Queues each command as
  a `NavCommand`, delivered once to the platform's root listener through `commands`, and held
  until that listener starts.
- `coreNavigationModule`: Koin wiring.

## Dependencies

- No `project(...)` dependencies (leaf module).
- `kotlinx-coroutines`, `kotlinx-serialization`, `koin` (api)

## Usage

ViewModels navigate through `BaseViewModel`'s helpers (`:core:presentation`), never the
`Navigator` itself:

```kotlin
fun onDiscussionClicked(discussionId: String) {
    navigate(Destination.Discussion(clubId = clubId, discussionId = discussionId))
}
```
