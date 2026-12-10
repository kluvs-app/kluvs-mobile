package com.ivangarzab.kluvs.settings.di

import com.ivangarzab.kluvs.settings.domain.ChangePasswordUseCase
import com.ivangarzab.kluvs.settings.domain.CompleteIdentityLinkUseCase
import com.ivangarzab.kluvs.settings.domain.DeleteAccountUseCase
import com.ivangarzab.kluvs.settings.domain.GetAccountEmailUseCase
import com.ivangarzab.kluvs.settings.domain.GetEditableProfileUseCase
import com.ivangarzab.kluvs.settings.domain.GetIdentityLinkUrlUseCase
import com.ivangarzab.kluvs.settings.domain.GetSignInMethodsUseCase
import com.ivangarzab.kluvs.settings.domain.LinkAppleIdentityUseCase
import com.ivangarzab.kluvs.settings.domain.ManagesAnyClubUseCase
import com.ivangarzab.kluvs.settings.domain.SetThemePreferenceUseCase
import com.ivangarzab.kluvs.settings.domain.UnlinkIdentityUseCase
import com.ivangarzab.kluvs.settings.domain.UpdateAvatarUseCase
import com.ivangarzab.kluvs.settings.domain.UpdateUserProfileUseCase
import com.ivangarzab.kluvs.settings.presentation.AccountSettingsViewModel
import com.ivangarzab.kluvs.settings.presentation.NotificationSettingsViewModel
import com.ivangarzab.kluvs.settings.presentation.SettingsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val settingsFeatureModule = module {
    factoryOf(::GetEditableProfileUseCase)
    factoryOf(::UpdateUserProfileUseCase)
    factoryOf(::UpdateAvatarUseCase)
    factoryOf(::ChangePasswordUseCase)
    factoryOf(::DeleteAccountUseCase)
    factoryOf(::SetThemePreferenceUseCase)
    factoryOf(::ManagesAnyClubUseCase)
    factoryOf(::GetAccountEmailUseCase)
    factoryOf(::GetSignInMethodsUseCase)
    factoryOf(::GetIdentityLinkUrlUseCase)
    factoryOf(::CompleteIdentityLinkUseCase)
    factoryOf(::LinkAppleIdentityUseCase)
    factoryOf(::UnlinkIdentityUseCase)
    factoryOf(::SettingsViewModel)
    factoryOf(::NotificationSettingsViewModel)
    factoryOf(::AccountSettingsViewModel)
}
