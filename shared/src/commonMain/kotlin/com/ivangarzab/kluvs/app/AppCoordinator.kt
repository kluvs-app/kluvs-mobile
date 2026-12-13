package com.ivangarzab.kluvs.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.domain.CheckUpdateRequiredUseCase
import com.ivangarzab.kluvs.data.domain.ObserveThemePreferenceUseCase
import com.ivangarzab.kluvs.model.ThemePreference
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.HomeNavigation
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.EffectChannel
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Picks the app root's child ([Destination.Splash], [Destination.Update], [Destination.Login] or
 * [Destination.Home]) from app-wide conditions, and switches to it through the [Navigator]:
 * - Force updates: the installed app is older than the backend supports
 * - Authentication state (signed in or out)
 * - Future: Onboarding, etc.
 *
 * A cold start begins on [Destination.Splash], so it's never sent. Every other change is sent once,
 * so a platform root recreated while the process lives starts on [currentRoot] instead. The platform
 * ignores a switch to the child already showing, so a re-sent switch after a restore
 * is harmless.
 */
class AppCoordinator(
    private val authRepository: AuthRepository,
    private val checkUpdateRequired: CheckUpdateRequiredUseCase,
    observeThemePreference: ObserveThemePreferenceUseCase,
    private val navigator: Navigator,
    platformEffectHandler: PlatformEffectHandler
) : ViewModel(), HomeNavigation {

    private val platformEffects = EffectChannel<PlatformEffect>().apply { handleWith(viewModelScope, platformEffectHandler::handle) }

    private val authRestored = MutableStateFlow(false)
    private val _userId = MutableStateFlow<String?>(null)
    private val updateRequired = MutableStateFlow(false)

    /** The signed-in user's ID, or null when signed out. State, not navigation. */
    val userId: StateFlow<String?> = _userId.asStateFlow()

    private val _currentRoot = MutableStateFlow<Destination>(Destination.Splash)

    /**
     * The app root's child that shows. Changes only after the switch to it has been sent, so a
     * command sent in reaction to it (an invite, an auto-join) reaches the platform after the
     * switch.
     */
    val currentRoot: StateFlow<Destination> = _currentRoot.asStateFlow()

    override val isHomeShown: Flow<Boolean> = currentRoot.map { it == Destination.Home }

    /**
     * The member's theme choice from Settings, which each platform's app root applies.
     * [ThemePreference.SYSTEM] until it's read.
     */
    val themePreference: StateFlow<ThemePreference> = observeThemePreference()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemePreference.SYSTEM)

    init {
        Bark.d("Initializing app coordinator")
        // Runs alongside auth restore so a slow or failed check never delays launch
        viewModelScope.launch {
            if (checkUpdateRequired()) {
                Bark.i("Navigation: Update required")
                updateRequired.value = true
            }
        }
        viewModelScope.launch {
            // Initialize auth (restore session if exists)
            authRepository.initialize()

            // Observe auth state changes
            authRepository.currentUser.collect { user ->
                if (user != null) {
                    Bark.i("Navigation: User authenticated (ID: ${user.id})")
                } else {
                    Bark.i("Navigation: User unauthenticated")
                }
                _userId.value = user?.id
                authRestored.value = true
            }
        }
        viewModelScope.launch {
            combine(authRestored, _userId, updateRequired, ::rootFor)
                .distinctUntilChanged()
                .collect { root ->
                    if (root != Destination.Splash) navigator.switchTo(root)
                    _currentRoot.value = root
                }
        }
    }

    /** The user tapped Update on the force-update screen. */
    fun onUpdateApp() {
        Bark.i("User chose to update the app")
        platformEffects.send(PlatformEffect.OpenStoreListing)
    }

    /** [Destination.Update] takes priority over every auth state. */
    private fun rootFor(authRestored: Boolean, userId: String?, mustUpdate: Boolean): Destination = when {
        mustUpdate -> Destination.Update
        !authRestored -> Destination.Splash
        userId != null -> Destination.Home
        else -> Destination.Login
    }
}
