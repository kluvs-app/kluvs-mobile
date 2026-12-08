# :core:notifications

Push notifications: the device's push token, the system permission, notification preferences,
the app's pre-prompt, and opening the screen of a tapped notification.

## Purpose

Keeps everything push in one place, behind one door. `PushNotificationManager` is the only class
that touches the push provider (FCM today). Features reach it through UseCases. Each platform's
entry points hand it what the OS reports. Switching providers means replacing the provider's end
(`PushDeviceDataSource` implementations, `KluvsMessagingService`, the Swift
`PushNotificationDelegate`), not its callers.

## Key Components

- **`PushNotificationManager`** (interface, created at app start): registers the token after
  every sign-in and on token changes, records the permission answer, unregisters before
  sign-out, and opens a tapped notification's screen once `NavigationReadiness` says Home shows.
- **UseCases** for features: `ShouldPromptForNotificationsUseCase`,
  `RecordNotificationPromptAnswerUseCase`, `RecordNotificationPermissionAnswerUseCase`,
  `GetNotificationPermissionUseCase`, `UnregisterPushTokenUseCase`,
  `Get/UpdateNotificationPreferencesUseCase`.
- **Repositories**: `NotificationPreferencesRepository` (backend, cached in memory),
  `NotificationPromptRepository` (pre-prompt answers, `SecureStorage`), and the internal
  `PushTokenRepository` (device token and permission, backend registration).
- **`PushDeviceDataSource`** (internal, one per platform): Android reads Firebase Messaging and
  `NotificationManagerCompat`; iOS reads Swift's `PushDeviceCallbackDataSource`.
- **Android only**: `KluvsMessagingService` (FCM entry point, declared in this module's
  manifest) and `PushNotificationPresenter` (the channel, and notifications that arrive in the
  foreground).
- **iOS only**: `PushNotificationManagerHelper`, which the Swift `PushNotificationDelegate` calls.
- `coreNotificationsModule`: Koin wiring. It needs a `NavigationReadiness` and the app-wide
  `CoroutineScope`, both bound in `:shared`.

## Dependencies

- `:core:model` (api)
- `:core:navigation`, `:core:auth`, `:core:data`, `:core:network`, `:core:api`
- Android: Firebase Messaging

## Usage

ViewModels call the UseCases, never the Manager:

```kotlin
// feature/clubs/.../presentation/DiscussionDetailsViewModel.kt (simplified)
fun onNotificationPermissionAnswered(granted: Boolean) {
    appScope.launch { recordNotificationPermissionAnswer(granted) }
}
```
