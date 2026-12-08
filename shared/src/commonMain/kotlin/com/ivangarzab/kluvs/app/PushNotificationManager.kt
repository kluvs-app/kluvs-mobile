package com.ivangarzab.kluvs.app

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.domain.RegisterPushTokenUseCase
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.Navigator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Owns push notifications for the app, and is the one shared entry point each platform hands its
 * push events to:
 * - **Registration**: keeps this device's push token registered for the signed-in user, after
 *   every sign-in (a session restored at launch included) and whenever the platform issues a new
 *   token ([onPushTokenChanged]). Registration never blocks or undoes a sign-in. A newly granted
 *   permission registers from the screen that asked for it (`RecordNotificationPermissionAnswerUseCase`),
 *   and unregistering happens before sign-out, in the screen that signs out (`UnregisterPushTokenUseCase`).
 * - **Taps** ([onNotificationOpened]): a tapped notification's screen opens once Home shows, so a
 *   tap that launches the app waits out the splash.
 *
 * It reacts to the signed-in user and the app root by watching [AppCoordinator]'s flows, which
 * never calls it. A singleton for the app's lifetime, in [scope]: the platform creates it at
 * launch, so no sign-in is missed.
 */
class PushNotificationManager(
    appCoordinator: AppCoordinator,
    private val navigator: Navigator,
    private val registerPushToken: RegisterPushTokenUseCase,
    private val resolveNotificationDestination: ResolveNotificationDestinationUseCase,
    private val scope: CoroutineScope
) {

    private val userId = appCoordinator.userId
    private val pendingDestination = MutableStateFlow<Destination?>(null)

    init {
        Bark.d("Initializing push notification manager")
        scope.launch {
            var previousUserId: String? = null
            userId.collect { id ->
                if (id != null && id != previousUserId) launchRegistration()
                previousUserId = id
            }
        }
        scope.launch {
            combine(appCoordinator.currentRoot, pendingDestination, ::Pair).collect { (root, destination) ->
                if (destination != null && root == Destination.Home) {
                    pendingDestination.value = null
                    Bark.i("Navigation: Opening notification destination ($destination)")
                    navigator.open(destination)
                }
            }
        }
    }

    /**
     * The platform issued a new push token (Firebase `onNewToken`). Registered when a user is
     * signed in; otherwise the next sign-in registers the device's token.
     */
    fun onPushTokenChanged(token: String) {
        if (userId.value == null) return
        launchRegistration(token)
    }

    /**
     * The user tapped a push notification; [payload] is its data. A payload that names no known
     * screen just leaves the app opening normally.
     */
    fun onNotificationOpened(payload: Map<String, String>) {
        val destination = resolveNotificationDestination(payload)
        if (destination == null) {
            Bark.d("Notification opened with no destination (type: ${payload["type"]})")
            return
        }
        pendingDestination.value = destination
    }

    /** Runs on its own so registration never delays anything else. Never fails. */
    private fun launchRegistration(token: String? = null) {
        scope.launch { registerPushToken(token) }
    }
}
