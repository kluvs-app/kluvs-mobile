package com.ivangarzab.kluvs.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.domain.CheckUpdateRequiredUseCase
import com.ivangarzab.kluvs.data.domain.RegisterPushTokenUseCase
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.EffectChannel
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Picks the app root's child ([Destination.Splash], [Destination.Update], [Destination.Login] or
 * [Destination.Home]) from app-wide conditions, and switches to it through the [Navigator]:
 * - Force updates: the installed app is older than the backend supports
 * - Authentication state (signed in or out)
 * - Future: Onboarding, etc.
 *
 * It also keeps this device's push token registered for the signed-in user: after every sign-in,
 * including a session restored at launch, and whenever the platform reports a new token or a newly
 * granted permission ([onPushTokenChanged], [onNotificationPermissionGranted]). Registration never
 * blocks or undoes a sign-in. Unregistering happens before sign-out, in the screen that signs out
 * (`UnregisterPushTokenUseCase`). A tapped notification opens its screen once Home shows
 * ([onNotificationOpened]).
 *
 * The platform starts on [Destination.Splash], so it's never sent. Every other change is sent once;
 * the platform ignores a switch to the child already showing, so a re-sent switch after a restore
 * is harmless.
 */
class AppCoordinator(
    private val authRepository: AuthRepository,
    private val checkUpdateRequired: CheckUpdateRequiredUseCase,
    private val navigator: Navigator,
    platformEffectHandler: PlatformEffectHandler,
    private val registerPushToken: RegisterPushTokenUseCase,
    private val resolveNotificationDestination: ResolveNotificationDestinationUseCase
) : ViewModel() {

    private val platformEffects = EffectChannel<PlatformEffect>().apply { handleWith(viewModelScope, platformEffectHandler::handle) }

    private val authRestored = MutableStateFlow(false)
    private val _userId = MutableStateFlow<String?>(null)
    private val updateRequired = MutableStateFlow(false)
    private val pendingNotificationDestination = MutableStateFlow<Destination?>(null)

    /** The signed-in user's ID, or null when signed out. State, not navigation. */
    val userId: StateFlow<String?> = _userId.asStateFlow()

    private val _currentRoot = MutableStateFlow<Destination>(Destination.Splash)

    /**
     * The app root's child that shows. Changes only after the switch to it has been sent, so a
     * command sent in reaction to it (an invite, an auto-join) reaches the platform after the
     * switch.
     */
    val currentRoot: StateFlow<Destination> = _currentRoot.asStateFlow()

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
                val signedIn = user != null && user.id != _userId.value
                _userId.value = user?.id
                authRestored.value = true
                if (signedIn) launchPushTokenRegistration()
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
        viewModelScope.launch {
            combine(_currentRoot, pendingNotificationDestination, ::Pair).collect { (root, destination) ->
                if (destination != null && root == Destination.Home) {
                    pendingNotificationDestination.value = null
                    Bark.i("Navigation: Opening notification destination ($destination)")
                    navigator.open(destination)
                }
            }
        }
    }

    /** The user tapped Update on the force-update screen. */
    fun onUpdateApp() {
        Bark.i("User chose to update the app")
        platformEffects.send(PlatformEffect.OpenStoreListing)
    }

    /**
     * The platform issued a new push token (Firebase `onNewToken`). Registered when a user is
     * signed in; otherwise the next sign-in registers the device's token.
     */
    fun onPushTokenChanged(token: String) {
        if (_userId.value == null) return
        launchPushTokenRegistration(token)
    }

    /** The user just granted the system notification permission: register the device's token. */
    fun onNotificationPermissionGranted() {
        if (_userId.value == null) return
        launchPushTokenRegistration()
    }

    /**
     * The user tapped a push notification; [payload] is its data. Its screen opens once Home
     * shows, so a tap that launches the app waits out the splash. A payload that names no known
     * screen just leaves the app opening normally.
     */
    fun onNotificationOpened(payload: Map<String, String>) {
        val destination = resolveNotificationDestination(payload)
        if (destination == null) {
            Bark.d("Notification opened with no destination (type: ${payload["type"]})")
            return
        }
        pendingNotificationDestination.value = destination
    }

    /** Runs on its own so registration never delays the switch to Home. Never fails. */
    private fun launchPushTokenRegistration(token: String? = null) {
        viewModelScope.launch { registerPushToken(token) }
    }

    /** [Destination.Update] takes priority over every auth state. */
    private fun rootFor(authRestored: Boolean, userId: String?, mustUpdate: Boolean): Destination = when {
        mustUpdate -> Destination.Update
        !authRestored -> Destination.Splash
        userId != null -> Destination.Home
        else -> Destination.Login
    }
}
