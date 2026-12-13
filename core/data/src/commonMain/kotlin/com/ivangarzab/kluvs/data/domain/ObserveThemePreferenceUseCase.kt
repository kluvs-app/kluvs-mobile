package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.kluvs.data.repositories.ThemeRepository
import com.ivangarzab.kluvs.model.ThemePreference
import kotlinx.coroutines.flow.Flow

/**
 * UseCase that follows the member's theme choice: the app root applies it, and Settings shows it.
 *
 * @param themeRepository Repository for the theme choice
 */
class ObserveThemePreferenceUseCase(
    private val themeRepository: ThemeRepository
) {
    operator fun invoke(): Flow<ThemePreference> = themeRepository.themePreference
}
