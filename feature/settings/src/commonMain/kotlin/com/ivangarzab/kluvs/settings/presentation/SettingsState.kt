package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.ThemePreference
import com.ivangarzab.kluvs.presentation.text.UiText

/** State of the Settings page: an index of rows, with Edit Profile as its sheet. */
data class SettingsState(
    val isLoading: Boolean = true,
    val error: UiText? = null,
    val profile: EditableProfile? = null,
    val isUploadingAvatar: Boolean = false,
    val theme: ThemePreference = ThemePreference.SYSTEM,
    /** The Notifications row's value; null until loaded, or when it can't be. */
    val notificationSummary: NotificationSummary? = null,
    /** The Account row's label. */
    val accountEmail: String? = null,
    /** The Account row's caption, in their fixed order; empty until loaded. */
    val signInMethods: List<AuthProvider> = emptyList(),
    val editProfile: EditProfileForm = EditProfileForm(),
)

/** The Edit Profile sheet's form. It starts from the profile each time the sheet opens. */
data class EditProfileForm(
    val name: String = "",
    val handle: String = "",
    /** Inline format validation for [handle] (e.g. disallowed characters); null when valid. */
    val handleError: UiText? = null,
    val isSaving: Boolean = false,
    val saveError: UiText? = null,
    /** Whether [name] or [handle] differ from the saved profile: Save is off until they do. */
    val hasChanges: Boolean = false,
)

/** The Settings page's modals: a bottom sheet or a confirmation dialog. At most one is open at a time. */
sealed class SettingsModal

/** Bottom sheets on the Settings page. */
sealed class SettingsSheet : SettingsModal() {
    data object EditProfile : SettingsSheet()
    data object Credits : SettingsSheet()
}

/** Confirmation dialogs on the Settings page. */
sealed class SettingsDialog : SettingsModal() {
    data object SignOut : SettingsDialog()
}
