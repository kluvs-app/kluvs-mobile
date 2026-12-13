package com.ivangarzab.kluvs.settings.domain

import com.ivangarzab.kluvs.data.repositories.ThemeRepository
import com.ivangarzab.kluvs.model.ThemePreference

/**
 * UseCase that saves the member's theme choice. The app root applies it right away.
 *
 * @param themeRepository Repository for the theme choice
 */
class SetThemePreferenceUseCase(
    private val themeRepository: ThemeRepository
) {
    suspend operator fun invoke(preference: ThemePreference) = themeRepository.setThemePreference(preference)
}
