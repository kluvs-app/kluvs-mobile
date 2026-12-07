package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModelHelper

/**
 * iOS bridge for [SettingsViewModel].
 *
 * Wraps the shared ViewModel so SwiftUI can observe state and invoke actions.
 */
@Suppress("unused")
class SettingsViewModelHelper : BaseViewModelHelper<SettingsState, SettingsModal>() {

    override val viewModel: SettingsViewModel by viewModel()

    fun loadProfile(userId: String) = viewModel.loadProfile(userId)

    fun onNameChanged(name: String) = viewModel.onNameChanged(name)

    fun onHandleChanged(handle: String) = viewModel.onHandleChanged(handle)

    fun onSaveProfile() = viewModel.onSaveProfile()

    fun uploadAvatar(imageData: ByteArray) = viewModel.uploadAvatar(imageData)

    fun onAvatarPickFailed(reason: String?) = viewModel.onAvatarPickFailed(reason)

    fun onNewPasswordFieldChanged(value: String) = viewModel.onNewPasswordFieldChanged(value)

    fun onConfirmPasswordFieldChanged(value: String) = viewModel.onConfirmPasswordFieldChanged(value)

    fun onSubmitChangePassword() = viewModel.onSubmitChangePassword()

    fun onDeleteAccountConfirmed() = viewModel.onDeleteAccountConfirmed()

    fun loadNotificationPreferences() = viewModel.loadNotificationPreferences()

    fun refreshNotificationPermission() = viewModel.refreshNotificationPermission()

    fun onOpenNotificationSettings() = viewModel.onOpenNotificationSettings()

    fun onNotificationToggleChanged(toggle: NotificationToggle, enabled: Boolean) =
        viewModel.onNotificationToggleChanged(toggle, enabled)
}
