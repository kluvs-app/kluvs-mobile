package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.model.ThemePreference
import com.ivangarzab.kluvs.storage.LocalStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart

/**
 * Repository for the member's theme choice on this device. Kept across sign-outs, like the
 * phone's own theme setting.
 */
interface ThemeRepository {

    /** The theme choice, [ThemePreference.SYSTEM] until one is made. Emits each change. */
    val themePreference: Flow<ThemePreference>

    suspend fun setThemePreference(preference: ThemePreference)
}

/**
 * Implementation of [ThemeRepository] on [LocalStorage]. The choice is read once, on the first
 * collection, and kept in memory after that. A read that fails reads as [ThemePreference.SYSTEM];
 * a write that fails still applies for as long as the app runs.
 */
internal class ThemeRepositoryImpl(
    private val localStorage: LocalStorage
) : ThemeRepository {

    // Null until read from storage
    private val preference = MutableStateFlow<ThemePreference?>(null)

    override val themePreference: Flow<ThemePreference> = preference
        .onStart { if (preference.value == null) preference.compareAndSet(null, read()) }
        .filterNotNull()

    override suspend fun setThemePreference(preference: ThemePreference) {
        this.preference.value = preference
        try {
            localStorage.setString(KEY_THEME, preference.name)
            Bark.i("Theme preference saved ($preference)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Bark.e("Failed to save theme preference (Key: $KEY_THEME). It applies until the app restarts.", e)
        }
    }

    private suspend fun read(): ThemePreference =
        try {
            localStorage.getString(KEY_THEME)
                ?.let { stored -> ThemePreference.entries.firstOrNull { it.name == stored } }
                ?: ThemePreference.SYSTEM
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Bark.e("Failed to read theme preference (Key: $KEY_THEME). Following the system theme.", e)
            ThemePreference.SYSTEM
        }

    private companion object {
        const val KEY_THEME = "theme_preference"
    }
}
