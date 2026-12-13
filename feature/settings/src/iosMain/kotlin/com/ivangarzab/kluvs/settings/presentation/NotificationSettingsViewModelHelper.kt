package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModelHelper

/**
 * iOS bridge for [NotificationSettingsViewModel].
 *
 * Wraps the shared ViewModel so SwiftUI can observe state and invoke actions.
 */
@Suppress("unused")
class NotificationSettingsViewModelHelper : BaseViewModelHelper<NotificationSettingsState, Nothing>() {

    override val viewModel: NotificationSettingsViewModel by viewModel()

    fun load(userId: String) = viewModel.load(userId)

    fun refreshPermission() = viewModel.refreshPermission()

    fun onOpenNotificationSettings() = viewModel.onOpenNotificationSettings()

    fun onNotificationPermissionAnswered(granted: Boolean) = viewModel.onNotificationPermissionAnswered(granted)

    fun onNotificationToggleChanged(toggle: NotificationToggle, enabled: Boolean) =
        viewModel.onNotificationToggleChanged(toggle, enabled)
}
