# :feature:join

Join a club from an invite token or link.

## Purpose

Shared presentation and domain logic for the join flow: preview the club behind an invite token,
then join it. If the user isn't signed in, the invite is kept for after sign-in and Login is pushed
on the Join flow.

## Key Components

- **`JoinViewModel`**: `state: StateFlow<JoinState>`; `onTokenChanged()`, `previewInvite()`,
  `onJoinClicked()`, and `onConsume*()` intents for one-shot flags (`joinedClubId`, `joinError`).
  `joinedClubId` reports the club just joined: the full Join screen hands it to
  `onJoined(clubId)`, which `open`s the club in the Clubs tab; the Clubs tab's join sheet hands it
  to `ClubsViewModel.onClubJoined(clubId)`, since that ViewModel owns the sheet.
- **UseCases** (`domain/`):
  - `PreviewInviteUseCase`: token → `ClubPreview`
  - `JoinClubUseCase`: token → joined club ID
  - `JoinAfterSignInUseCase`: keeps the token as the pending invite (`JoinRepository`), joined by
    `PendingJoinCoordinator` once the user signs in
- **`JoinViewModelHelper`** (iosMain): iOS bridge, consumed by
  `iosApp/iosApp/Helpers/JoinViewModelWrapper.swift`.
- `joinFeatureModule`: Koin wiring.

`JoinViewModel` reads auth state from `AuthRepository` directly (an exception to the
ViewModel → UseCase rule).

Invite-link parsing (`InviteLink`) and resuming a join after sign-in (`PendingJoinCoordinator`)
live in `:shared`, not here.

## Dependencies

- `:core:model`
- `:core:data`
- `:core:auth`
- `:core:presentation`

## Usage

```kotlin
@Composable
fun JoinScreen(viewModel: JoinViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    // TextField(state.tokenInput, viewModel::onTokenChanged); preview via viewModel.previewInvite()
    state.preview?.let { PrimaryButton(text = "Join", onClick = viewModel::onJoinClicked) }
}
```
