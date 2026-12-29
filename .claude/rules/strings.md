---
paths:
  - "composeApp/**"
  - "designsystem/**"
  - "iosApp/**"
  - "core/presentation/**"
  - "feature/*/src/**/presentation/**"
---

# Strings

Every user-facing word lives in a string resource. Previews, logs, test fixtures and animation labels are exempt.

## Where copy lives
| The text… | Lives in | Looked up with |
|---|---|---|
| is a screen's own copy | App: `composeApp/.../res/values/strings.xml`, `iosApp/Localizable.xcstrings` | `stringResource` / `String(localized:)` in the screen; `String.localized("key", values)` on iOS when the copy takes values or a count |
| never changes between uses of a design-system component | Design system: `designsystem/.../res/values/strings.xml`, and the `DesignSystem` package's own catalog | the component itself (`String.ds("ds_key")` on iOS); callers pass nothing |
| is a message a ViewModel picks (a snackbar, an error, a field's validation) | App, through a `TextKey` | `UiText.resolve()` |
| depends on a fact from shared code (an age, a count, past or upcoming) | App | a UI mapper over the typed value |

Two files per platform, never one per feature. The one exception is `core/notifications`, which keeps its own `strings.xml` for the text it gives Android itself (the notification channels' names and descriptions): the module can't see the app's strings.

## Shared code writes no display text
- `UiText` (`core/presentation/.../presentation/text/`) is text shared code picks and a platform shows: `Res(TextKey)` for our copy, `Raw(String)` for text shown as is.
- `TextKey` has one case per message and carries its values: `WelcomeToClub(clubName)`, never a formatted sentence. A new case needs a branch in both platforms' `resolve()`: `UiTextMappers.kt` on Android, `UiTextMappers.swift` on iOS. Kotlin's `when` catches a missing one. **Swift can't**, because its `switch` needs a `default`, so add the key to `UiTextMappersTests.swift` too.
- Success snackbars are always `ShowSnackbar.success(TextKey.…)`.
- Use `UiText` only for messages a ViewModel picks. A screen's own copy never goes through it, and design-system components take a `String`: the screen resolves it first.
- State carries facts, not labels: `SavedAge.Minutes(5)`, `ProgressLabel.Pages(42, 169)`, `location = null`. Each platform words them in a `{Topic}UiMappers` file.
- Dates, times and years are facts too: state carries a `LocalDateTime`, `LocalDate` or `Int`, and `DateUiMappers` on each platform formats it for the phone's language and 12/24-hour clock.
- Errors and form validation follow the same path: UseCases say what went wrong (`ClubError`, `AccountError`, `AppError`, `CredentialError`), shared code picks the `TextKey`, and state holds a `UiText?`. An exception's `message` is for logs, never for the screen.
- `UiText.Raw` is only for text that comes from outside the app: today, the backend's own error detail. Never wrap an English literal in it.

## Writing resources
- **Names** are snake_case, `{screen or topic}_{element}`: `share_club_title`, `board_empty_body`. Actions used across screens are `button_{action}`. A name that takes a value ends in `_x`: `discussion_held_on_x`.
- **Design-system names start with `ds_`.** On Android an app string with the same name silently replaces the library's.
- **Use the same key on Android and iOS** when the copy matches.
- **Counts next to a word are plurals**: `plurals` on Android, plural variations in the iOS catalog. Never build one with `if (count == 1)`. Short ages ("5m") are plain strings.
- **Keep a sentence whole**, with placeholders for its values. Don't join fragments: word order changes between languages. To style part of one, find the value inside the finished sentence (`ReadyEntry`).
- **On iOS, use `Text(verbatim:)`** for text that is only values (`"@\(handle)"`). A plain `Text("…\(x)")` is a catalog key, and Xcode adds it to the catalog.
- **Write eyebrows in sentence case** and uppercase them in the UI.
