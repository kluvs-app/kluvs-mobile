# :feature:join

Join a club from an invite token or link.

## Purpose

Shared presentation and domain logic for the join flow: preview the club behind an invite token,
then join it. If the user isn't signed in, the invite is kept for after sign-in and Login is pushed
on the Join flow.

## Key Components

- **`JoinViewModel`**: serves only the full Join screen. `state: StateFlow<JoinState>` (the
  shared `JoinFormState` plus `isAuthenticated`); `onTokenChanged()`, `previewInvite()`,
  `onJoinClicked()`. A join `open`s the club in the Clubs tab, which closes the Join flow.
- The "Join with a code" sheet on the Clubs list doesn't use this module: it runs on
  `ClubsViewModel`. Both share the form (`JoinFormState`, `:core:presentation`) and the
  `PreviewInviteUseCase` / `JoinClubUseCase` UseCases (`:core:data`).
- **UseCases** (`domain/`):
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
    // TextField(state.form.tokenInput, viewModel::onTokenChanged); preview via viewModel.previewInvite()
    state.form.preview?.let { PrimaryButton(text = "Join", onClick = viewModel::onJoinClicked) }
}
```
