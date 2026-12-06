package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.auth.domain.AuthError
import com.ivangarzab.kluvs.model.NotificationPreferences

data class SettingsState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val profile: EditableProfile? = null,
    // Editable field values (user's in-progress edits)
    val editedName: String = "",
    val editedHandle: String = "",
    // Inline format validation for editedHandle (e.g. disallowed characters); null when valid
    val handleError: String? = null,
    // Save operation state
    val isSaving: Boolean = false,
    val saveError: String? = null,
    // Derived: are there unsaved changes?
    val hasChanges: Boolean = false,
    // Avatar upload state
    val isUploadingAvatar: Boolean = false,
    // Change password sheet state
    val newPasswordField: String = "",
    val confirmPasswordField: String = "",
    val newPasswordError: String? = null,
    val confirmPasswordError: String? = null,
    val isChangingPassword: Boolean = false,
    val changePasswordGeneralError: AuthError? = null,
    // Delete account state
    val isDeletingAccount: Boolean = false,
    // Push notification preferences; null until loaded
    val notificationPreferences: NotificationPreferences? = null,
    val isLoadingNotificationPreferences: Boolean = false,
    val notificationPreferencesError: String? = null,
    // The system notification permission is denied: notifications only come back from system settings
    val isNotificationPermissionDenied: Boolean = false
)

/**
 * The notification toggles on the Settings screen, in the order they show. Labels:
 * "Discussion reminders", "New discussions", "Session started", "New members".
 */
enum class NotificationToggle {
    DISCUSSION_REMINDERS,
    NEW_DISCUSSIONS,
    SESSION_STARTED,
    NEW_MEMBERS
}

/** Whether [toggle] is on in these preferences. */
fun NotificationPreferences.isEnabled(toggle: NotificationToggle): Boolean = when (toggle) {
    NotificationToggle.DISCUSSION_REMINDERS -> discussionReminders
    NotificationToggle.NEW_DISCUSSIONS -> newDiscussion
    NotificationToggle.SESSION_STARTED -> sessionStarted
    NotificationToggle.NEW_MEMBERS -> memberJoined
}

/** These preferences with [toggle] turned on or off. */
fun NotificationPreferences.withToggle(toggle: NotificationToggle, enabled: Boolean): NotificationPreferences =
    when (toggle) {
        NotificationToggle.DISCUSSION_REMINDERS -> copy(discussionReminders = enabled)
        NotificationToggle.NEW_DISCUSSIONS -> copy(newDiscussion = enabled)
        NotificationToggle.SESSION_STARTED -> copy(sessionStarted = enabled)
        NotificationToggle.NEW_MEMBERS -> copy(memberJoined = enabled)
    }

/** The Settings screen's modals: a bottom sheet or a confirmation dialog. At most one is open at a time. */
sealed class SettingsModal

/** Bottom sheets on the Settings screen. */
sealed class SettingsSheet : SettingsModal() {
    data object ChangePassword : SettingsSheet()
    data object Credits : SettingsSheet()
}

/** Confirmation dialogs on the Settings screen. */
sealed class SettingsDialog : SettingsModal() {
    data object DeleteAccount : SettingsDialog()
}
