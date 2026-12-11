package com.ivangarzab.kluvs.settings.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.auth.domain.SignOutUseCase
import com.ivangarzab.kluvs.data.domain.GetAvatarUrlUseCase
import com.ivangarzab.kluvs.data.domain.GetMemberProfileUseCase
import com.ivangarzab.kluvs.data.domain.ObserveThemePreferenceUseCase
import com.ivangarzab.kluvs.model.ThemePreference
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPermissionUseCase
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPreferencesUseCase
import com.ivangarzab.kluvs.notifications.domain.UnregisterPushTokenUseCase
import com.ivangarzab.kluvs.presentation.effect.NoticeKey
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.effect.SnackbarMessage
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import com.ivangarzab.kluvs.settings.domain.GetAccountEmailUseCase
import com.ivangarzab.kluvs.settings.domain.GetSignInMethodsUseCase
import com.ivangarzab.kluvs.settings.domain.ManagesAnyClubUseCase
import com.ivangarzab.kluvs.settings.domain.SetThemePreferenceUseCase
import com.ivangarzab.kluvs.settings.domain.UpdateAvatarUseCase
import com.ivangarzab.kluvs.settings.domain.UpdateUserProfileUseCase
import kotlinx.coroutines.launch

/**
 * ViewModel for the Settings page: the profile row and its Edit Profile sheet, the theme, the
 * summaries of the Notifications and Account pages, and signing out.
 *
 * The summaries read through the same UseCases as their pages, whose repositories cache, so
 * showing both costs no extra request.
 */
class SettingsViewModel(
    private val getMemberProfile: GetMemberProfileUseCase,
    private val getAvatarUrl: GetAvatarUrlUseCase,
    private val updateUserProfile: UpdateUserProfileUseCase,
    private val updateAvatarUseCase: UpdateAvatarUseCase,
    private val observeThemePreference: ObserveThemePreferenceUseCase,
    private val setThemePreference: SetThemePreferenceUseCase,
    private val getNotificationPreferences: GetNotificationPreferencesUseCase,
    private val getNotificationPermission: GetNotificationPermissionUseCase,
    private val managesAnyClub: ManagesAnyClubUseCase,
    private val getSignInMethods: GetSignInMethodsUseCase,
    private val getAccountEmail: GetAccountEmailUseCase,
    private val unregisterPushToken: UnregisterPushTokenUseCase,
    private val signOutUseCase: SignOutUseCase
) : BaseViewModel<SettingsState, SettingsModal>(SettingsState()) {

    // The user the page was loaded for, to refresh the summaries with
    private var userId: String? = null

    init {
        viewModelScope.launch {
            observeThemePreference().collect { theme -> updateState { it.copy(theme = theme) } }
        }
    }

    fun loadProfile(userId: String) {
        this.userId = userId
        viewModelScope.launch {
            updateState { it.copy(isLoading = true, error = null) }

            getMemberProfile(userId)
                .map { member -> member.toEditableProfile(getAvatarUrl::invoke) }
                .onSuccess { profile ->
                    Bark.i("Settings profile loaded (Member ID: ${profile.memberId})")
                    updateState { it.copy(isLoading = false, profile = profile) }
                }
                .onFailure { error ->
                    Bark.e("Failed to load profile for Settings screen.", error)
                    updateState { it.copy(isLoading = false, error = error.toDisplayMessage()) }
                }
        }
        refreshSummaries()
    }

    /**
     * Reloads the Notifications and Account summaries, e.g. when the page shows again after one
     * of those pages, or the system settings.
     */
    fun refreshSummaries() {
        val userId = userId ?: return
        loadNotificationSummary(userId)
        loadAccountSummary()
    }

    private fun loadNotificationSummary(userId: String) {
        viewModelScope.launch {
            val permission = getNotificationPermission()
            val managesAnyClub = managesAnyClub(userId).getOrElse { error ->
                Bark.w("Couldn't tell whether the member runs a club; leaving New members out of the summary.", error)
                false
            }
            getNotificationPreferences()
                .onSuccess { preferences ->
                    updateState {
                        it.copy(notificationSummary = notificationSummary(preferences, permission, managesAnyClub))
                    }
                }
                .onFailure { error ->
                    // The row still opens the page, which shows the error
                    Bark.w("Failed to load notification preferences for the Settings summary.", error)
                    updateState { it.copy(notificationSummary = null) }
                }
        }
    }

    private fun loadAccountSummary() {
        updateState { it.copy(accountEmail = getAccountEmail()) }
        viewModelScope.launch {
            getSignInMethods()
                .onSuccess { identities ->
                    updateState { state -> state.copy(signInMethods = identities.map { it.provider }) }
                }
                .onFailure { error ->
                    Bark.w("Failed to load sign-in methods for the Settings summary.", error)
                }
        }
    }

    fun onThemeSelected(theme: ThemePreference) {
        if (theme == currentState.theme) return
        Bark.i("Theme selected ($theme)")
        viewModelScope.launch { setThemePreference(theme) }
    }

    fun onNotificationsClicked() = navigate(Destination.NotificationSettings)

    fun onAccountClicked() = navigate(Destination.AccountSettings)

    fun onNameChanged(name: String) {
        updateForm { it.copy(name = name) }
    }

    /**
     * Case is a soft transform — uppercase input is silently lowercased as the user types, since
     * the backend's handle format is lowercase-only. Any other out-of-charset character (e.g.
     * underscore, accented letters) is kept as typed and surfaced as [EditProfileForm.handleError]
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
        updateForm { it.copy(handle = lowered, handleError = handleError) }
    }

    fun onSaveProfile() {
        val form = currentState.editProfile
        if (form.isSaving || form.handleError != null || !form.hasChanges) return
        val profile = currentState.profile ?: return

        viewModelScope.launch {
            updateForm { it.copy(isSaving = true, saveError = null) }

            updateUserProfile(profile.memberId, form.name, form.handle)
                .onSuccess {
                    Bark.i("Profile saved successfully (Member ID: ${profile.memberId})")
                    updateState {
                        it.copy(
                            profile = it.profile?.copy(name = form.name, handle = form.handle),
                            editProfile = it.editProfile.copy(isSaving = false, hasChanges = false)
                        )
                    }
                    closeModal(ifShowing = SettingsSheet.EditProfile)
                    send(ScreenEffect.ShowSnackbar(SnackbarMessage.Notice(NoticeKey.SAVE_SUCCESS)))
                }
                .onFailure { error ->
                    // Covers the 409 "handle already taken" case — AppError.Conflict carries the
                    // backend's own clean, human-readable detail via toDisplayMessage().
                    Bark.e("Failed to save profile (Member ID: ${profile.memberId}).", error)
                    updateForm { it.copy(isSaving = false, saveError = error.toDisplayMessage()) }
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

    /** Signs out. AppCoordinator follows the auth state and goes to the auth flow. */
    fun onSignOutConfirmed() {
        viewModelScope.launch {
            Bark.i("Signing out user")
            onDismissModal()
            // Before signing out, while the session can still authorize it. Never fails or blocks for long.
            unregisterPushToken()
            signOutUseCase()
        }
    }

    /** Edit Profile opens on the saved profile, so a cancelled edit never comes back. */
    override fun onModalOpened(modal: SettingsModal) {
        if (modal != SettingsSheet.EditProfile) return
        val profile = currentState.profile ?: return
        updateState { it.copy(editProfile = EditProfileForm(name = profile.name, handle = profile.handle)) }
    }

    private fun updateForm(transform: (EditProfileForm) -> EditProfileForm) {
        updateState { state ->
            val form = transform(state.editProfile)
            val profile = state.profile
            val hasChanges = profile != null && (form.name != profile.name || form.handle != profile.handle)
            state.copy(editProfile = form.copy(hasChanges = hasChanges))
        }
    }

    companion object {
        // Charset-only check for live typing feedback — lowercase letters, digits, and hyphens.
        // Full structural validation (segment/hyphen placement, length) is enforced at save time
        // by UpdateUserProfileUseCase's HANDLE_REGEX, which matches the backend exactly.
        private val HANDLE_CHARSET_REGEX = Regex("^[a-z0-9-]*$")
    }
}
