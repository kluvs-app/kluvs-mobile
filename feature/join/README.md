# :feature:join

Join a club from an invite token or link.

## Purpose

Shared presentation and domain logic for the join flow: preview the club behind an invite token,
then join it. If the user isn't signed in, the invite is kept for after sign-in and Login is pushed
on the Join flow.

## Key Components

- **`JoinViewModel`**: serves the Join screen (`Destination.Join`), presented from an invite link
  (code pre-filled) or from "Join with a code" on the Clubs list (empty). `state:
  StateFlow<JoinState>`; `onTokenChanged()`, `previewInvite()`, `onJoinClicked()` and
  `onConsumeJoinError()`. `JoinState.canPreview` / `canJoin` drive the buttons, and the intents
  ignore taps they don't allow: Join does nothing until a club is previewed. A successful join
  `open`s the club in the Clubs tab, which closes the Join flow.
- **UseCases** (`domain/`), which ignore spaces around the code:
  - `PreviewInviteUseCase`: token → `ClubPreview`
  - `JoinClubUseCase`: token → joined club ID
  - `JoinAfterSignInUseCase`: keeps the token as the pending invite (`JoinRepository`), joined by
    `PendingJoinCoordinator` once the user signs in
- **`JoinViewModelHelper`** (iosMain): iOS bridge, consumed by
  `iosApp/iosApp/Helpers/JoinViewModelWrapper.swift`.
- `joinFeatureModule`: Koin wiring.

`JoinViewModel` reads auth state from `AuthRepository` directly (an exception to the
ViewModel → UseCase rule).

Invite-link building and parsing live in `:core:data` (`data/domain/`), and resuming a join after
sign-in (`PendingJoinCoordinator`) lives in `:shared`.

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
