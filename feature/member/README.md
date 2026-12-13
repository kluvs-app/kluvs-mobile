# :feature:member

"Me" tab: the signed-in member's profile, stats, shelf, and reading log.

## Purpose

Shared presentation and domain logic for the user's own profile screen: profile header,
statistics, books currently being read across clubs (with progress), the next upcoming
discussion, the reading log, and sign-out.

## Key Components

- **`MeViewModel`**: `state: StateFlow<MeState>`; `loadUserData(userId)`, `refresh()`,
  `onSaveProgress(...)`, `onSignOutDialogConfirmed()`. Its sheets and dialogs are `MeModal`
  cases, opened and closed through the base's `activeModal`.
- **UseCases** (`domain/`):
  - `GetOnYourShelfUseCase`: the member's current readings (active sessions across clubs, with
    their own progress) plus the one with the nearest discussion ("Up next")
  - `GetReadingLogUseCase`: the member's reading history
- **UI models** (`MemberModels.kt`): `UserProfile`, `UserStatistics`, `ShelfItem`, `UpNextItem`,
  and the state helpers that build them from domain models (`Member.toUserProfile()`,
  `ClubReading.toShelfItem()`, …).
- **`MeViewModelHelper`** (iosMain): iOS bridge, consumed by
  `iosApp/iosApp/Helpers/MeViewModelWrapper.swift`.
- `memberFeatureModule`: Koin wiring.

The profile and statistics come from `GetMemberProfileUseCase`, and progress saving from
`SaveProgressUseCase` (both `:core:data`). Sign-out reuses
`SignOutUseCase` (`:core:auth`); sign-out first unregisters the device's push token
(`UnregisterPushTokenUseCase`, `:core:notifications`).

## Dependencies

- `:core:model`
- `:core:presentation`
- `:core:auth`
- `:core:data`
- `:core:notifications`
- `:core:database` (`commonTest` only)

## Usage

```kotlin
@Composable
fun MeScreen(userId: String, viewModel: MeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(userId) { viewModel.loadUserData(userId) }
    // render state.profile, state.statistics, state.shelf, state.upNext
}
```
