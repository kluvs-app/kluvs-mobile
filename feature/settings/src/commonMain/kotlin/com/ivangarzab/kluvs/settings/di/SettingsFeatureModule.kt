package com.ivangarzab.kluvs.settings.di

import com.ivangarzab.kluvs.settings.domain.ChangePasswordUseCase
import com.ivangarzab.kluvs.settings.domain.DeleteAccountUseCase
import com.ivangarzab.kluvs.settings.domain.GetEditableProfileUseCase
import com.ivangarzab.kluvs.settings.domain.GetNotificationPermissionUseCase
import com.ivangarzab.kluvs.settings.domain.GetNotificationPreferencesUseCase
import com.ivangarzab.kluvs.settings.domain.UpdateAvatarUseCase
import com.ivangarzab.kluvs.settings.domain.UpdateNotificationPreferencesUseCase
import com.ivangarzab.kluvs.settings.domain.UpdateUserProfileUseCase
import com.ivangarzab.kluvs.settings.presentation.SettingsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val settingsFeatureModule = module {
    factoryOf(::GetEditableProfileUseCase)
    factoryOf(::UpdateUserProfileUseCase)
    factoryOf(::UpdateAvatarUseCase)
    factoryOf(::ChangePasswordUseCase)
    factoryOf(::DeleteAccountUseCase)
    factoryOf(::GetNotificationPreferencesUseCase)
    factoryOf(::UpdateNotificationPreferencesUseCase)
    factoryOf(::GetNotificationPermissionUseCase)
    factoryOf(::SettingsViewModel)
}
