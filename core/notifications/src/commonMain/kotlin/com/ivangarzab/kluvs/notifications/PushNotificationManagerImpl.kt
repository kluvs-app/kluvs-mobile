package com.ivangarzab.kluvs.notifications

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavigationReadiness
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.notifications.data.PushTokenRepository
import com.ivangarzab.kluvs.notifications.domain.ResolveNotificationDestinationUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * [PushNotificationManager] over the device's push provider ([PushTokenRepository]).
 *
 * Registration never blocks or undoes a sign-in: it runs on its own in [scope], and a failure is
 * only logged, so the next sign-in or app start tries again. A tapped notification's destination
 * waits for [navigationReadiness], so a tap that launches the app waits out the splash.
 *
 * @param unregisterTimeout How long sign-out may wait for the backend in [unregisterDevice]
 */
internal class PushNotificationManagerImpl(
    private val authRepository: AuthRepository,
    navigationReadiness: NavigationReadiness,
    private val navigator: Navigator,
    private val pushTokenRepository: PushTokenRepository,
    private val resolveNotificationDestination: ResolveNotificationDestinationUseCase,
    private val scope: CoroutineScope,
    private val unregisterTimeout: Duration = UNREGISTER_TIMEOUT
) : PushNotificationManager {

    private val pendingDestination = MutableStateFlow<Destination?>(null)

    init {
        Bark.d("Initializing push notification manager")
        scope.launch {
            authRepository.currentUser
                .map { it?.id }
                .distinctUntilChanged()
                .collect { userId -> if (userId != null) launchRegistration() }
        }
        scope.launch {
            combine(
                navigationReadiness.isReady,
                pendingDestination,
                ::Pair
            ).collect { (ready, destination) ->
                if (ready && destination != null) {
                    pendingDestination.value = null
                    Bark.i("Navigation: Opening notification destination ($destination)")
                    navigator.open(destination)
                }
            }
        }
    }

    override suspend fun getPermission(): NotificationPermission = pushTokenRepository.getNotificationPermission()

    override suspend fun onPermissionAnswered(granted: Boolean) {
        Bark.i("Notification permission answered (granted: $granted)")
        pushTokenRepository.onNotificationPermissionAnswered()
        if (granted) register()
    }

    override suspend fun unregisterDevice() {
        try {
            val token = pushTokenRepository.getDeviceToken()
            if (token == null) {
                Bark.d("Skipping push token unregistration: the device has no push token")
                return
            }
            val result = withTimeoutOrNull(unregisterTimeout) { pushTokenRepository.unregister(token) }
            when {
                result == null -> Bark.w("Push token unregistration took over $unregisterTimeout. Signing out anyway.")
                result.isFailure -> Bark.w("Push token unregistration failed. Signing out anyway.", result.exceptionOrNull())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Bark.w("Push token unregistration failed unexpectedly. Signing out anyway.", e)
        }
    }

    override fun onPushTokenChanged(token: String) {
        if (authRepository.currentUser.value == null) return
        launchRegistration(token)
    }

    override fun onNotificationOpened(data: Map<String, String>) {
        val destination = resolveNotificationDestination(data)
        if (destination == null) {
            Bark.d("Notification opened with no destination (type: ${data["type"]})")
            return
        }
        Bark.i("Opened from a push notification (type: ${data["type"]}, club ID: ${data["club_id"]})")
        pendingDestination.value = destination
    }

    /** Runs on its own so registration never delays anything else. */
    private fun launchRegistration(token: String? = null) {
        scope.launch { register(token) }
    }

    /**
     * Registers [token], or the device's current one, when the permission is granted. Never fails
     * and never throws.
     */
    private suspend fun register(token: String? = null) {
        try {
            val permission = pushTokenRepository.getNotificationPermission()
            if (permission != NotificationPermission.GRANTED) {
                Bark.d("Skipping push token registration (Permission: $permission)")
                return
            }
            val deviceToken = token ?: pushTokenRepository.getDeviceToken()
            if (deviceToken == null) {
                Bark.d("Skipping push token registration: the device has no push token")
                return
            }
            pushTokenRepository.register(deviceToken, pushTokenRepository.devicePlatform)
                .onFailure { error -> Bark.w("Push token registration failed. Will retry on next app start.", error) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Bark.w("Push token registration failed unexpectedly. Will retry on next app start.", e)
        }
    }

    companion object {
        val UNREGISTER_TIMEOUT: Duration = 3.seconds
    }
}
