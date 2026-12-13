package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.model.ThemePreference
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

    fun refreshSummaries() = viewModel.refreshSummaries()

    fun onThemeSelected(theme: ThemePreference) = viewModel.onThemeSelected(theme)

    fun onNotificationsClicked() = viewModel.onNotificationsClicked()

    fun onAccountClicked() = viewModel.onAccountClicked()

    fun onNameChanged(name: String) = viewModel.onNameChanged(name)

    fun onHandleChanged(handle: String) = viewModel.onHandleChanged(handle)

    fun onSaveProfile() = viewModel.onSaveProfile()

    fun uploadAvatar(imageData: ByteArray) = viewModel.uploadAvatar(imageData)

    fun onAvatarPickFailed(reason: String?) = viewModel.onAvatarPickFailed(reason)

    fun onSignOutConfirmed() = viewModel.onSignOutConfirmed()
}
