# :core:presentation

Presentation utilities shared by every feature module.

## Purpose

Holds the one place errors become user-facing text, common screen state types, and the
state helpers used by more than one feature (reading progress).

## Key Components

- **`Throwable.toDisplayMessage()`**: the only way a failure becomes UI text.
  It returns a `UiText`: a `TextKey` for `ClubError`, `AccountError` and anything else, which is
  classified with `toAppError()` (`:core:data`), or the backend's own error text as `UiText.Raw`.
- **`ScreenState`**: `Loading`, `Error(message)`, `Empty`, `Content`.
- **`OwnProgressInfo`** + **`ReadingProgress.toOwnProgressInfo(pageCount)`**: the member's
  reading progress for a session, ready to display (used by `:feature:clubs` and
  `:feature:member`). The UseCases that load and save it live in `:core:data`.
- **`Closeable`** (iosMain): returned by every `{Name}ViewModelHelper.observeState()` so Swift can
  cancel observation.
- `corePresentationModule`: Koin wiring.

## Dependencies

- `:core:model` (api)
- `:core:navigation` (api): `BaseViewModel`'s `navigate()` / `back()` helpers
- `:core:data`
- `androidx.lifecycle.viewmodel` (api)

## Usage

```kotlin
getClubDetails(clubId)
    .onSuccess { details -> _state.update { it.copy(currentClubDetails = details) } }
    .onFailure { error ->
        Bark.e("Failed to load club (ID: $clubId)", error)
        _state.update { it.copy(error = error.toDisplayMessage()) }
    }
```
