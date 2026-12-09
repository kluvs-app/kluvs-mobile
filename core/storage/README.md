# :core:storage

On-device key-value storage: `LocalStorage` for local settings and flags, `SecureStorage` for
secrets.

## Purpose

Gives the rest of the app one place to keep small values on the device, split by what the data
needs. Local settings and flags go in `LocalStorage`: it lives in the app's own files, so
uninstalling the app removes it, and it's never backed up or moved to a new phone. Secrets go in
`SecureStorage`, which is encrypted but can outlive the app (the iOS Keychain survives an
uninstall).

## Key Components

- **`LocalStorage`**: suspend get/set for string, boolean and long values, plus `remove(key)`.
  `DataStoreLocalStorage` implements it with DataStore Preferences, one file for the whole app
  (`kluvs.preferences_pb`: Android `filesDir/datastore/`, iOS `Library/Application Support/datastore/`).
- **`SecureStorage`**: Android `EncryptedSharedPreferences` (`AndroidSecureStorage`), iOS Keychain
  (`IosSecureStorage`). Nothing writes to it today; `:core:auth` only removes keys older app
  versions left there.
- `coreStorageModule`: Koin wiring. `storagePlatformModule` binds each platform's `SecureStorage`
  and the path of `LocalStorage`'s file.

## Dependencies

- No `project(...)` dependencies.
- DataStore Preferences, coroutines; Android: `security-crypto`

## Usage

Inject `LocalStorage` into a repository, never into a ViewModel or UseCase:

```kotlin
// core/notifications/.../data/NotificationPromptRepository.kt (simplified)
override suspend fun getSnoozedAt(): Instant? =
    localStorage.getLong(KEY_SNOOZED_AT)?.let { Instant.fromEpochMilliseconds(it) }
```

Android backs up nothing (`android:allowBackup="false"`, plus `composeApp`'s
`res/xml/data_extraction_rules.xml` for device-to-device transfer on Android 12+). iOS excludes
`LocalStorage`'s directory from backups when it creates it.
