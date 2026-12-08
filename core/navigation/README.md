# :core:navigation

Shared navigation: where the app can go, and the queue that carries ViewModels' navigation to
each platform.

## Purpose

The `Navigator` is the app's only navigation channel: ViewModels and the app-level coordinators
decide where to go, and each platform carries it out natively (back stacks, swipe-back,
predictive back, saved state). Senders never read the back stacks, so where they live can change
inside this module without touching them. Future navigation code (deep-link Journeys, a shared
back stack) belongs here too. Rules:
`.claude/rules/navigation.md`.

## Key Components

- **`Destination`**: a serializable sealed type, one case per full screen (never sheets), all in one
  file. Each case's optional `parent` places it in one tree: the app root's children (Splash,
  Update, Login, Home), Home's tabs (Me, Clubs, Books), and the screens pushed on their stacks. The
  parent chain is the default journey for a deep link, and follows the destination's URL. Each
  case carries its own IDs plus its parents', so the chain can be rebuilt from it alone.
- **`NavCommand`**: one move for the platform: `Navigate`, `Back`, `Exit`, `Present`, `Open`,
  `SwitchTo`.
- **`Navigator`**: Koin singleton with one function per move (`navigate`, `back`, `exit`,
  `present`, `open`, `switchTo`). Queues each command, delivered once to the platform's root
  listener through `commands`, and held until that listener starts.
- **`HomeNavigation`**: whether Home shows (`isHomeShown`), for senders outside `:shared` that
  must wait for it before `open`ing a destination (a tapped notification). `AppCoordinator`
  implements it.
- `coreNavigationModule`: Koin wiring.

## Dependencies

- No `project(...)` dependencies (leaf module).
- `kotlinx-coroutines`, `kotlinx-serialization`, `koin` (api)

## Usage

ViewModels navigate through `BaseViewModel`'s helpers (`:core:presentation`), never the
`Navigator` itself; the app-level coordinators in `:shared` use the `Navigator` directly:

```kotlin
fun onDiscussionClicked(discussionId: String) {
    navigate(Destination.Discussion(clubId = clubId, discussionId = discussionId))
}
```
