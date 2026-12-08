package com.ivangarzab.kluvs.settings.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.auth.domain.AuthError
import com.ivangarzab.kluvs.auth.domain.SignOutUseCase
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.presentation.effect.NoticeKey
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.effect.SnackbarMessage
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import com.ivangarzab.kluvs.settings.domain.ChangePasswordUseCase
import com.ivangarzab.kluvs.settings.domain.DeleteAccountUseCase
import com.ivangarzab.kluvs.settings.domain.GetEditableProfileUseCase
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPermissionUseCase
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPreferencesUseCase
import com.ivangarzab.kluvs.settings.domain.UpdateAvatarUseCase
import com.ivangarzab.kluvs.notifications.domain.UpdateNotificationPreferencesUseCase
import com.ivangarzab.kluvs.settings.domain.UpdateUserProfileUseCase
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel for the Settings screen.
 *
 * Loads the current user's profile for editing and handles save operations, and the user's push
 * notification preferences.
 */
class SettingsViewModel(
    private val getEditableProfile: GetEditableProfileUseCase,
    private val updateUserProfile: UpdateUserProfileUseCase,
    private val updateAvatarUseCase: UpdateAvatarUseCase,
    private val changePasswordUseCase: ChangePasswordUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val getNotificationPreferences: GetNotificationPreferencesUseCase,
    private val updateNotificationPreferences: UpdateNotificationPreferencesUseCase,
    private val getNotificationPermission: GetNotificationPermissionUseCase
) : BaseViewModel<SettingsState, SettingsModal>(SettingsState()) {

    fun loadProfile(userId: String) {
        viewModelScope.launch {
            updateState { it.copy(isLoading = true, error = null) }

            getEditableProfile(userId)
                .onSuccess { profile ->
                    Bark.i("Settings profile loaded (Member ID: ${profile.memberId})")
                    updateState {
                        it.copy(
                            isLoading = false,
                            profile = profile,
                            editedName = profile.name,
                            editedHandle = profile.handle,
                            hasChanges = false
                        )
                    }
                }
                .onFailure { error ->
                    Bark.e("Failed to load profile for Settings screen.", error)
                    updateState { it.copy(isLoading = false, error = error.toDisplayMessage()) }
                }
        }
    }

    fun onNameChanged(name: String) {
        updateState { state ->
            state.copy(
                editedName = name,
                hasChanges = computeHasChanges(state.copy(editedName = name))
            )
        }
    }

    /**
     * Case is a soft transform — uppercase input is silently lowercased as the user types, since
     * the backend's handle format is lowercase-only. Any other out-of-charset character (e.g.
     * underscore, accented letters) is kept as typed and surfaced as [SettingsState.handleError]
     * instead, so the user sees exactly what they typed and why it's rejected. Full structural
     * validation (segment/hyphen rules, length) happens in [UpdateUserProfileUseCase] on save —
     * only the server can authoritatively confirm the handle is free.
     */
    fun onHandleChanged(handle: String) {
        val lowered = handle.lowercase()
        val handleError = if (HANDLE_CHARSET_REGEX.matches(lowered)) {
            null
        } else {
            "Handles can only contain lowercase letters, numbers, and hyphens"
        }
        updateState { state ->
            val updated = state.copy(editedHandle = lowered, handleError = handleError)
            updated.copy(hasChanges = computeHasChanges(updated))
        }
    }

    fun onSaveProfile() {
        val state = currentState
        if (state.isSaving || state.handleError != null) return
        val profile = state.profile ?: return

        viewModelScope.launch {
            updateState { it.copy(isSaving = true, saveError = null) }

            updateUserProfile(profile.memberId, state.editedName, state.editedHandle)
                .onSuccess {
                    Bark.i("Profile saved successfully (Member ID: ${profile.memberId})")
                    updateState {
                        it.copy(
                            isSaving = false,
                            profile = it.profile?.copy(name = it.editedName, handle = it.editedHandle),
                            hasChanges = false
                        )
                    }
                    send(ScreenEffect.ShowSnackbar(SnackbarMessage.Notice(NoticeKey.SAVE_SUCCESS)))
                }
                .onFailure { error ->
                    // Covers the 409 "handle already taken" case — AppError.Conflict carries the
                    // backend's own clean, human-readable detail via toDisplayMessage().
                    Bark.e("Failed to save profile (Member ID: ${profile.memberId}).", error)
                    updateState {
                        it.copy(isSaving = false, saveError = error.toDisplayMessage())
                    }
                }
        }
    }

    fun uploadAvatar(imageData: ByteArray) {
        viewModelScope.launch {
            updateState { it.copy(isUploadingAvatar = true) }

            val memberId = currentState.profile?.memberId
            if (memberId == null) {
                Bark.e("No member ID available to update avatar. Please retry.", null)
                updateState { it.copy(isUploadingAvatar = false) }
                send(ScreenEffect.ShowSnackbar.error("No member ID available"))
                return@launch
            }

            updateAvatarUseCase(memberId, imageData)
                .onSuccess { newAvatarUrl ->
                    Bark.i("Avatar uploaded successfully (ID: $memberId)")
                    updateState {
                        it.copy(profile = it.profile?.copy(avatarUrl = newAvatarUrl))
                    }
                }
                .onFailure { error ->
                    Bark.e("Failed to upload avatar (ID: $memberId). Please retry.", error)
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }

            updateState { it.copy(isUploadingAvatar = false) }
        }
    }

    /** Surfaces a failure that happened while reading/compressing a picked image, before upload was even attempted. */
    fun onAvatarPickFailed(reason: String?) {
        Bark.e("Failed to read picked avatar image. ${reason.orEmpty()}", null)
        send(ScreenEffect.ShowSnackbar.error("Failed to read selected image"))
    }

    fun onNewPasswordFieldChanged(value: String) {
        updateState { it.copy(newPasswordField = value, newPasswordError = null) }
    }

    fun onConfirmPasswordFieldChanged(value: String) {
        updateState { it.copy(confirmPasswordField = value, confirmPasswordError = null) }
    }

    fun onSubmitChangePassword() {
        val state = currentState
        if (state.isChangingPassword) return

        val newPasswordError = when {
            state.newPasswordField.isBlank() -> "Password is required"
            state.newPasswordField.length < 6 -> "Password must be at least 6 characters"
            else -> null
        }
        val confirmPasswordError = when {
            state.newPasswordField != state.confirmPasswordField -> "Passwords must match"
            else -> null
        }

        if (newPasswordError != null || confirmPasswordError != null) {
            updateState {
                it.copy(newPasswordError = newPasswordError, confirmPasswordError = confirmPasswordError)
            }
            return
        }

        viewModelScope.launch {
            updateState { it.copy(isChangingPassword = true, changePasswordGeneralError = null) }

            changePasswordUseCase(state.newPasswordField)
                .onSuccess {
                    Bark.i("Password changed successfully")
                    updateState {
                        it.copy(
                            isChangingPassword = false,
                            newPasswordField = "",
                            confirmPasswordField = ""
                        )
                    }
                    closeModal(ifShowing = SettingsSheet.ChangePassword)
                    send(ScreenEffect.ShowSnackbar(SnackbarMessage.Notice(NoticeKey.PASSWORD_UPDATED)))
                }
                .onFailure { error ->
                    Bark.e("Failed to change password.", error)
                    updateState {
                        it.copy(
                            isChangingPassword = false,
                            changePasswordGeneralError = (error as? AuthError) ?: AuthError.UnexpectedError
                        )
                    }
                }
        }
    }

    /**
     * Deletes the signed-in member's account, then signs out and clears local data on success.
     * AppCoordinator observes auth state and navigates to the auth flow automatically — the same
     * path taken after a normal sign-out (see MeViewModel.onSignOutDialogConfirmed).
     *
     * Runs [NonCancellable] so that if this ViewModel is cleared mid-request, the deletion and
     * the sign-out that follows still finish together. Otherwise the server could delete the
     * account while the client never signs out.
     */
    fun onDeleteAccountConfirmed() {
        val state = currentState
        if (state.isDeletingAccount) return
        val memberId = state.profile?.memberId ?: return

        viewModelScope.launch {
            // Close the dialog up front (same as MeViewModel's sign-out) — on iOS the dialog's
            // binding hides itself locally on confirm, so leaving it open would re-present it.
            onDismissModal()
            updateState { it.copy(isDeletingAccount = true) }

            withContext(NonCancellable) { deleteAccountUseCase(memberId) }
                .onSuccess {
                    Bark.i("Account deleted successfully (Member ID: $memberId)")
                    // SignOutUseCase clears the local session and cache even if the server call
                    // fails, so the user always lands on the auth flow from here.
                    withContext(NonCancellable) { signOutUseCase() }.onFailure { error ->
                        Bark.w("Server sign-out after account deletion failed; local session cleared anyway.", error)
                    }
                    updateState { it.copy(isDeletingAccount = false) }
                }
                .onFailure { error ->
                    updateState { it.copy(isDeletingAccount = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /** Loads the notification toggles, and whether the system permission is denied. */
    fun loadNotificationPreferences() {
        refreshNotificationPermission()
        viewModelScope.launch {
            updateState { it.copy(isLoadingNotificationPreferences = true, notificationPreferencesError = null) }

            getNotificationPreferences()
                .onSuccess { preferences ->
                    Bark.d("Notification preferences loaded for Settings")
                    updateState {
                        it.copy(isLoadingNotificationPreferences = false, notificationPreferences = preferences)
                    }
                }
                .onFailure { error ->
                    Bark.e("Failed to load notification preferences for Settings screen.", error)
                    updateState {
                        it.copy(
                            isLoadingNotificationPreferences = false,
                            notificationPreferencesError = error.toDisplayMessage()
                        )
                    }
                }
        }
    }

    /** The user tapped the link to turn notifications on in the system settings. */
    fun onOpenNotificationSettings() {
        Bark.i("User opened the system notification settings from Settings")
        send(PlatformEffect.OpenNotificationSettings)
    }

    /**
     * Re-reads the system notification permission, e.g. when the screen shows again after the
     * user went to system settings.
     */
    fun refreshNotificationPermission() {
        viewModelScope.launch {
            val denied = getNotificationPermission() == NotificationPermission.DENIED
            updateState { it.copy(isNotificationPermissionDenied = denied) }
        }
    }

    /**
     * Turns one notification toggle on or off. The switch moves right away and is saved in the
     * background; a failed save moves it back and shows a snackbar.
     */
    fun onNotificationToggleChanged(toggle: NotificationToggle, enabled: Boolean) {
        val preferences = currentState.notificationPreferences ?: return
        if (preferences.isEnabled(toggle) == enabled) return
        val updated = preferences.withToggle(toggle, enabled)
        updateState { it.copy(notificationPreferences = updated) }

        viewModelScope.launch {
            updateNotificationPreferences(updated)
                .onSuccess { Bark.i("Notification toggle saved ($toggle: $enabled)") }
                .onFailure { error ->
                    Bark.e("Failed to save notification toggle ($toggle: $enabled). Reverting it.", error)
                    updateState {
                        it.copy(notificationPreferences = it.notificationPreferences?.withToggle(toggle, !enabled))
                    }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    private fun computeHasChanges(state: SettingsState): Boolean {
        val profile = state.profile ?: return false
        return state.editedName != profile.name || state.editedHandle != profile.handle
    }

    companion object {
        // Charset-only check for live typing feedback — lowercase letters, digits, and hyphens.
        // Full structural validation (segment/hyphen placement, length) is enforced at save time
        // by UpdateUserProfileUseCase's HANDLE_REGEX, which matches the backend exactly.
        private val HANDLE_CHARSET_REGEX = Regex("^[a-z0-9-]*$")
    }

    /** Closing Change Password clears its fields, so it opens empty next time. */
    override fun onModalClosed(modal: SettingsModal) {
        if (modal != SettingsSheet.ChangePassword) return
        updateState {
            it.copy(
                newPasswordField = "",
                confirmPasswordField = "",
                newPasswordError = null,
                confirmPasswordError = null,
                changePasswordGeneralError = null
            )
        }
    }
}
