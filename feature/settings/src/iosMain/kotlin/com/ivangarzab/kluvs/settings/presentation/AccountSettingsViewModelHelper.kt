package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModelHelper

/**
 * iOS bridge for [AccountSettingsViewModel].
 *
 * Wraps the shared ViewModel so SwiftUI can observe state and invoke actions.
 */
@Suppress("unused")
class AccountSettingsViewModelHelper : BaseViewModelHelper<AccountSettingsState, AccountSettingsModal>() {

    override val viewModel: AccountSettingsViewModel by viewModel()

    fun load(userId: String) = viewModel.load(userId)

    fun onLinkClicked(provider: AuthProvider) = viewModel.onLinkClicked(provider)

    fun onOAuthCallback(callbackUrl: String) = viewModel.onOAuthCallback(callbackUrl)

    fun onAppleIdTokenReceived(idToken: String) = viewModel.onAppleIdTokenReceived(idToken)

    fun onAppleSignInFailed(reason: String?) = viewModel.onAppleSignInFailed(reason)

    fun onUnlinkConfirmed(provider: AuthProvider) = viewModel.onUnlinkConfirmed(provider)

    fun onNewPasswordChanged(value: String) = viewModel.onNewPasswordChanged(value)

    fun onConfirmPasswordChanged(value: String) = viewModel.onConfirmPasswordChanged(value)

    fun onSubmitPassword() = viewModel.onSubmitPassword()

    fun onDeleteAccountConfirmed() = viewModel.onDeleteAccountConfirmed()
}
