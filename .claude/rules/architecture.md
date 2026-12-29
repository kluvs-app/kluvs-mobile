---
paths:
  - "core/**"
  - "feature/**"
  - "shared/**"
  - "iosApp/iosApp/Helpers/**"
---

# Architecture: data → domain → UI

## Dependency direction
- `feature:*` depends only on `core:*`, never on another feature. Features reach data only through `:core:data` repositories, never `:core:database` or `:core:network` directly. Push notifications are the exception: features use `:core:notifications`'s UseCases. Using `:core:database` as a `commonTest` dependency for in-memory DBs in ViewModel tests is fine.
- `:core:model` and `:designsystem` are leaf modules. `:shared` aggregates every feature plus the core modules for the iOS framework and Koin setup.

## Layers
- **Repositories** (`core/data/.../repositories/`) do data access only: they coordinate remote data sources and the Room cache, map DTO → domain, and return `Result<T>`. No business rules.
  - Cache-first: serve Room data that's present, complete and within its `CacheTTL`, unless `forceRefresh = true` (pull-to-refresh). Otherwise fetch remote and write back. "Complete" matters: a `Club` cached incidentally from a Member response (no `members`) is incomplete and triggers a refresh.
  - On remote failure, return the cached value even if it's past its TTL (`recoverWithCache`), and surface the error only when nothing is cached. The fallback is silent to callers. The UI learns about it through `ConnectivityRepository.isOffline` → `ConnectivityCoordinator` ("Working offline" banner).
  - Pick on-device storage by what the data needs: local settings and flags go in `LocalStorage`, secrets in `SecureStorage` (both `:core:storage`). Only repositories and platform providers use them.
- **UseCases** (`feature/*/domain/`) hold all business logic: validation, role and permission rules, combining repositories. ViewModels call UseCases, never repositories, even when the UseCase is a plain pass-through (see `feature/auth/.../auth/domain/`). Form validation counts as business logic, so it belongs in a UseCase (`ValidateCredentialsUseCase`), not the ViewModel.
  - A UseCase needed by more than one feature lives once in core, in a `domain` package next to the repository it wraps: `core/data/.../data/domain/` (e.g. `SearchBooksUseCase`, `RegisterBookUseCase`), `core/auth/.../auth/domain/` (e.g. `SignOutUseCase`) or `core/notifications/.../notifications/domain/` (e.g. `UnregisterPushTokenUseCase`). Register it in that core module's Koin module, not in each feature. Never copy a UseCase between features. A feature that needs different logic wraps the shared one in its own UseCase.
- **ViewModels** (`feature/*/presentation/`) orchestrate UseCases and expose screen state. No business logic.
- Every type in a feature or core module is one of the kinds this file names: repository, data source, mapper, UseCase, ViewModel, `{Screen}State` with its pure helpers, coordinator, manager, vendor interface, DI module. A plain `object`, another singleton, or a class with a new suffix (`Formatter`, `Helper`, `Token`) is a new kind: stop and ask before adding one. What this guards against is code that sits above the layers where anything can reach it. Top-level functions are fine: Kotlin extensions (grouped in an `Extensions.kt` when they're broad enough), mappers, functions that build a dependency for Koin (`getKluvsDatabase()`, `createPreferencesDataStore()`), and private helpers in the file that uses them. Fit the code into an existing kind first. Logic shared by a UseCase and an app-level coordinator is a UseCase both inject.
  - A **manager** is the one public door to a platform service that both shared code and the platform's OS entry points call (`PushNotificationManager`). UseCases and the entry points (a `FirebaseMessagingService`, a Swift delegate through its iOS Helper) call it; ViewModels never do. It may call repositories and the `Navigator`.
  - **Swappable tools sit behind an interface.** A third-party tool we might replace (push, crash reporting, later analytics or feature flags) is reached only through an interface named for what it does for the app, never for the vendor: `PushProvider`, not `FcmClient`. Only the implementations and the OS entry points import the vendor's SDK, so switching vendors replaces only them. Push: `PushProvider` (internal to `:core:notifications`, one implementation per platform). Crash reporting: barK's `Trainer`, implemented by `SentryTrainer`. The backend client (Supabase) is part of the backend, not a swappable tool.
- UseCases return domain models from `:core:model`, never presentation or UI models. When a rule's output fits no existing type, add a plain domain model to `:core:model` holding facts (typed values, IDs, no display text), e.g. `SessionTimeline`. Building a screen model from domain models (formatting, display text, UI flags) is a state helper's job: a pure function next to the screen models in `feature/*/presentation/` (`ClubOverview.toClubDetails()` in `ClubModels.kt`), called by the ViewModel.

## Errors
- Data layer: failures are classified into the closed `AppError` set via `Throwable.toAppError()` (`core:data`).
- Domain: when the app itself refuses an action, or one fails halfway, the UseCase fails with a case of a sealed `{Area}Error` that says what went wrong: `ClubError.CannotRemoveSelf`, `AccountError.HandleBlank`. They live in `:core:model` next to `AppError`; `AuthError` is the same idea in `:core:auth`. Their `message` is for logs only. A missing permission is `AppError.Forbidden`.
  - A form check returns an enum per field instead of failing (`CredentialError`), which the ViewModel maps to a `TextKey`.
  - A new case needs a `TextKey` in `toDisplayMessage()` (the compiler asks for it) and copy on both platforms: see `strings.md`.
- UI: the only way a failure becomes text is `Throwable.toDisplayMessage()` (`core:presentation`), which returns a `UiText`; auth failures use `toAuthErrorSnackbar()`. Error fields in state are `UiText?`, never `String?`. Log the raw throwable with Bark separately.

## ViewModel state
- Every screen ViewModel extends `BaseViewModel<{Screen}State, {Screen}Modal>` (`core/presentation/.../presentation/viewmodel/`), which owns the screen's one `state: StateFlow<S>` and its open modal (see "Modals" below). A screen with no modals passes `Nothing` as the modal type; adding one later only swaps that for a real type. Subclasses read it with `currentState` and change it with `updateState { it.copy(...) }`, never their own `MutableStateFlow`. User intents are `on<Event>()` functions.
  - The app-level coordinators in `shared/.../app/` (`AppCoordinator`, `ConnectivityCoordinator`, `PendingJoinCoordinator`) aren't screens, so they stay plain `ViewModel()`s that own their own flows. They're singletons that outlive every screen, and no screen-effect listener is attached to them. `AppCoordinator` also owns its `EffectChannel`.
  - `S` and `M` are bound to `Any` so Kotlin/Native exports them to Swift as typed generics (checked in the KT-363 spike). Keep the base's generics at class level: generic *functions* lose their types in Swift.
- **Side effects** are one-shot things a ViewModel wants to happen. There are three categories, named after who handles them. To pick one: could it run with no screen on top? It's a platform effect. Does it need this screen and disappear once it happens? It's a screen effect. Does it stay on screen? It's state.

  | | Platform effect | Screen effect | State |
  |---|---|---|---|
  | What | Something only the phone can do | A one-shot event the visible screen reacts to | Anything that stays visible |
  | Examples | Open a link or the store listing, copy, share | Show a snackbar | Sheets, dialogs, banners, loading |
  | Handled by | One Kotlin handler per platform | One shared listener per platform, in the screen scaffold | The screen, from `StateFlow` |

- **Platform effects** are cases of the sealed `PlatformEffect` class in `core/presentation/.../presentation/effect/`. A ViewModel calls the base's `protected send(PlatformEffect)`. `BaseViewModel` gets the `PlatformEffectHandler` from Koin (`by inject()`), so no ViewModel takes it as a constructor parameter or wires a channel; a test of a ViewModel that sends one starts Koin with a mock handler in `@BeforeTest` (see `ClubDetailsViewModelTest`). Each platform runs every case in its own Kotlin handler (`AndroidPlatformEffectHandler`, `IosPlatformEffectHandler`), so screens on either platform never open URLs, the clipboard or the share sheet themselves.
  - Add a new kind as a case on `PlatformEffect`, never per screen, and handle it in both platform handlers.
  - Name a case after what the phone does, never why the screen wants it: `ShareText(text)`, not `ShareClubInvite`; `OpenUrl(url)`, not `OpenPrivacyPolicy`. The screen-specific part (which text, which link, when) stays in the ViewModel. The list should grow with the phone's capabilities, not with the number of screens.
- **Screen effects** are cases of one shared sealed `ScreenEffect` class next to `PlatformEffect`, never per-screen types. A ViewModel calls the base's `protected send(ScreenEffect)`. They're delivered only while the screen is listening: one sent with no listener attached (a tab switched away from mid-request) is dropped, never shown later out of context. Platform effects are buffered instead, since they don't need a screen. One shared listener per platform shows them: each screen attaches it once, with no per-screen handling code. Snackbars show in the app's one root host, so one shown outlives its screen (see "Snackbars" in `navigation.md`). Same naming rule as platform effects: name a case after what the screen does (`ShowSnackbar`), not why.
  - Snackbars follow `design-system/docs/states.md` § Snackbar: the tone (success or danger) is the only style choice; duration and dismissal come from the design system, not from parameters. There are no toasts.
  - A snackbar's message is a `UiText`: a `TextKey` that each platform's `resolve()` maps to its own string resource (every success message, and auth failures, which `toAuthErrorSnackbar()` in `feature/auth` maps to `TextKey.Auth*`), or what `toDisplayMessage()` returned for an error. See `strings.md`.
  - Screens that haven't migrated yet still use state flags cleared by an `onDismiss<X>()` intent. Don't add new ones.
- **Modals (sheets and dialogs) are ViewModel state**, never `remember` / `@State` flags, so the same tap opens the same sheet on both platforms and it survives rotation.
  - `BaseViewModel` owns them: `activeModal: StateFlow<M?>`, kept apart from `state`, and the intents `onOpenModal(modal)` and `onDismissModal()`. Screens never define their own. The flow is lazy, so a `Nothing` screen never creates it.
  - At most one modal is open: opening one replaces any other. To go from a sheet to a dialog (Edit Club → Delete Club), dismiss the sheet, then open the dialog.
  - Each screen has a sealed `{Screen}Modal` with two sealed subclasses, `{Screen}Sheet` and `{Screen}Dialog`, one case per sheet or dialog; a case carries the ID it's about (`EditDiscussion(discussionId)`). See `ClubDetailsState`.
  - Every way of closing calls `onDismissModal()`: Cancel, the close button, swipe down, back, a tap outside.
  - Work tied to a modal opening or closing goes in the `onModalOpened` / `onModalClosed` hooks (Create Session resets its book search, Change Password clears its fields), never in a redefined intent. `onModalClosed` runs however the modal closed; replacing a modal doesn't run it.
  - A form sheet closes from the ViewModel when its save succeeds, via the base's `closeModal(ifShowing = …)`, which leaves alone a modal the user swapped to mid-save. A failed save leaves the sheet open. Because the sheet stays open while saving, ignore a repeat save while one is running.
  - Confirming a dialog closes it right away: the action intent (`onDeleteClub()`) calls `onDismissModal()` first.
  - What the user is typing inside a sheet can stay in local UI state.
- Sheets are never navigation destinations: a sheet is a layer over its screen and uses that screen's ViewModel. Only screens can be deep linked into. If a sheet ever needs a deep link, its own ViewModel or its own data, promote it to a full screen destination instead.
- When a refresh fails, keep the content already on screen and report the failure via a snackbar, not an error page (see `ClubDetailsViewModel`, `MeViewModel`).
- Keep a ViewModel's private fields few. Inputs loaded together that the screen doesn't show as is go in one private data class (`DiscussionDetailsViewModel.LoadedDiscussion`).
- Split autosave-like flows along the layers, never into a class of their own. What a save does (create, update, delete, skip, one at a time) is a UseCase (`SaveDiscussionNoteUseCase`). The last saved value is the repository's (`DiscussionNoteRepository.getSavedNote`). When to save (a pause in typing, focus lost, the screen closing, a retry) and the save status stay in the ViewModel.

## Models and Composable files
- A Composable or SwiftUI file holds views only. The models a component or screen takes (hollow component models such as `Attendee`, sealed statuses such as `AutosaveStatus`) live in a `{Family}State.kt` / `{Family}State.swift` next to it (`designsystem/.../attendance/AttendanceState.kt`), together with the pure helpers over them (sorting, grouping).
- There are two kinds of mapper. Data mappers (`core/data/.../mappers/`) turn DTOs into domain models. UI mappers turn presentation and domain types into hollow component types; they live in a `{Topic}UiMappers.kt` next to the screens that use them (`composeApp/.../ui/clubs/AttendanceUiMappers.kt`), not in the screen file.
- Screen state models stay in the feature's `{Screen}State.kt` (`feature/*/presentation/`).

## iOS bridge
- Each shared ViewModel gets a `{Name}ViewModelHelper` in `feature/{name}/src/iosMain/.../presentation/`. It extends `BaseViewModelHelper<{Screen}State, {Screen}Modal>` (`core/presentation/src/iosMain/`), which provides `observeState(callback): Closeable`, `observeModal(callback): Closeable`, `onOpenModal` and `onDismissModal`, and adds only 1:1 action passthroughs. Swift sees the concrete state and modal types through the generic base.
- The Helper owns its ViewModel's lifetime: declare it `override val viewModel: XViewModel by viewModel()`, never `by inject()`. That puts the ViewModel in the Helper's `ViewModelStore`, and `close()` clears it (cancels `viewModelScope`, runs `onCleared()`), as popping a back stack entry does on Android.
- SwiftUI consumes it through `iosApp/iosApp/Helpers/{Name}ViewModelWrapper.swift`, which mirrors state into `@Published` properties. Its `deinit` closes its `Closeable`s, then calls `helper.close()`.
- Screen effects: the wrapper exposes `screenEffectSource` (its Helper, as the non-generic `ScreenEffectSource`), and the view attaches `.screenEffects(viewModel.screenEffectSource)` once (`iosApp/iosApp/Components/ScreenEffectsModifier.swift`). That's the iOS counterpart of Android's `ScreenEffectHost`. It listens only while the view is on screen.
- A new ViewModel needs a Helper, a Wrapper, and a `{Name}ViewModelHelperTest` in `iosTest`.

## DI
- Register every injectable in its owning Koin module. The `koin-watcher` skill has the ownership table and scope rules. A new feature module must also be added to `initKoin` in `shared/.../di/KoinHelper.kt`.
