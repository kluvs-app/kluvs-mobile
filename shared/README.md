# :shared

App integration module: Koin setup, app-level coordinators, and the iOS framework.

## Purpose

1. **iOS framework**: builds `Shared.framework` (static), exporting the modules the SwiftUI app
   needs.
2. **App coordination**: cross-platform coordinators that sit above individual features
   (the app root's child, invite links, connectivity).

## Key Components

- **`initKoin()`** (`di/KoinHelper.kt`): starts Koin with the app module, the core modules
  (network, data, notifications, navigation, presentation, auth) and every feature module. A new feature module must be added
  here.
- **`AppCoordinator`**: restores the session, checks for a required update, and switches the app
  root to `Update`, `Login` or `Home` through the `Navigator` (the platforms start on `Splash`).
  Exposes `currentRoot` and the signed-in `userId`, and implements `HomeNavigation` for
  `:core:notifications` (bound in `appModule`).
- **`PendingJoinCoordinator`**: holds an invite token from a link until Login or Home shows, then
  presents the Join flow. After a signed-out join, it joins the pending invite once Home shows
  and opens the club through the `Navigator` (failures in `autoJoinFailures`).
- **`ConnectivityCoordinator`**: forwards offline state to the shell for the "Working offline" banner.
- **`InviteLink`**: builds and parses invite URLs.
- **`initializeSentry()`**, **`SentryTrainer`**: crash reporting and the barK → Sentry bridge.
- **`*CoordinatorHelper`** (iosMain): iOS bridges for the coordinators, consumed by
  `iosApp/iosApp/Helpers/*CoordinatorWrapper.swift`.
- **`NavigatorHelper`** (iosMain): iOS bridge for the `Navigator`'s commands, observed once by
  `ContentView`, which applies them to `AppBackStacks`.

## iOS framework exports

`:core:model`, `:core:navigation`, `:core:auth`, `:core:data`, `:core:notifications`,
`:core:presentation`, and all six features
(`:feature:auth`, `:feature:clubs`, `:feature:member`, `:feature:settings`, `:feature:books`,
`:feature:join`), plus barK.

## Dependencies

- `:core:model`, `:core:navigation`, `:core:auth`, `:core:data`, `:core:notifications`,
  `:core:presentation` (api)
- `:core:network`
- `:feature:auth`, `:feature:clubs`, `:feature:member`, `:feature:settings`, `:feature:books`,
  `:feature:join` (api)

## Usage

```kotlin
// Android: composeApp/.../App.kt
initKoin { androidContext(this@App) }
```

```swift
// iOS: iosApp/iosApp/iOSApp.swift
KoinHelper_iosKt.doInitKoin(pushProviderCallbacks: PushNotificationDelegate.shared)
```
