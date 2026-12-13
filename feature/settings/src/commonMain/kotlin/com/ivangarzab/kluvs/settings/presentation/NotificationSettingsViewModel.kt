package com.ivangarzab.kluvs.settings.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPermissionUseCase
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPreferencesUseCase
import com.ivangarzab.kluvs.notifications.domain.RecordNotificationPermissionAnswerUseCase
import com.ivangarzab.kluvs.notifications.domain.UpdateNotificationPreferencesUseCase
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import com.ivangarzab.kluvs.settings.domain.ManagesAnyClubUseCase
import kotlinx.coroutines.launch

/**
 * ViewModel for the Notifications page of Settings: one switch per push the member can get, and
 * a notice when the system blocks them or hasn't been asked yet.
 */
class NotificationSettingsViewModel(
    private val getNotificationPreferences: GetNotificationPreferencesUseCase,
    private val updateNotificationPreferences: UpdateNotificationPreferencesUseCase,
    private val getNotificationPermission: GetNotificationPermissionUseCase,
    private val recordNotificationPermissionAnswer: RecordNotificationPermissionAnswerUseCase,
    private val managesAnyClub: ManagesAnyClubUseCase
) : BaseViewModel<NotificationSettingsState, Nothing>(NotificationSettingsState()) {

    /** Loads the switches, whether New members shows, and the system permission. */
    fun load(userId: String) {
        refreshPermission()
        viewModelScope.launch {
            managesAnyClub(userId)
                .onSuccess { manages -> updateState { it.copy(managesAnyClub = manages) } }
                .onFailure { error -> Bark.w("Couldn't tell whether the member runs a club; hiding New members.", error) }
        }
        viewModelScope.launch {
            updateState { it.copy(isLoading = true, error = null) }

            getNotificationPreferences()
                .onSuccess { preferences ->
                    Bark.d("Notification preferences loaded for Settings")
                    updateState { it.copy(isLoading = false, preferences = preferences) }
                }
                .onFailure { error ->
                    Bark.e("Failed to load notification preferences for the Notifications page.", error)
                    updateState { it.copy(isLoading = false, error = error.toDisplayMessage()) }
                }
        }
    }

    /**
     * Re-reads the system notification permission, each time the page shows again: the notice
     * goes away once the member allows notifications in the phone's settings.
     */
    fun refreshPermission() {
        viewModelScope.launch {
            val permission = getNotificationPermission()
            updateState { it.copy(permission = permission) }
        }
    }

    /** "Open Phone Settings" on the blocked notice. */
    fun onOpenNotificationSettings() {
        Bark.i("User opened the system notification settings from Settings")
        send(PlatformEffect.OpenNotificationSettings)
    }

    /**
     * The member answered the system prompt that "Turn On" asked for. The platform shows the
     * prompt; this records the answer and clears the notice on a grant.
     */
    fun onNotificationPermissionAnswered(granted: Boolean) {
        Bark.i("Notification permission answered from Settings (granted: $granted)")
        viewModelScope.launch {
            recordNotificationPermissionAnswer(granted)
            refreshPermission()
        }
    }

    /**
     * Turns one notification toggle on or off. The switch moves right away and is saved in the
     * background; a failed save moves it back and shows a snackbar.
     */
    fun onNotificationToggleChanged(toggle: NotificationToggle, enabled: Boolean) {
        if (!currentState.areTogglesEnabled) return
        val preferences = currentState.preferences ?: return
        if (preferences.isEnabled(toggle) == enabled) return
        val updated = preferences.withToggle(toggle, enabled)
        updateState { it.copy(preferences = updated) }

        viewModelScope.launch {
            updateNotificationPreferences(updated)
                .onSuccess { Bark.i("Notification toggle saved ($toggle: $enabled)") }
                .onFailure { error ->
                    Bark.e("Failed to save notification toggle ($toggle: $enabled). Reverting it.", error)
                    updateState {
                        it.copy(preferences = it.preferences?.withToggle(toggle, !enabled))
                    }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }
}
