package com.ivangarzab.kluvs.app

import com.ivangarzab.kluvs.presentation.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * The purpose of this class is to wrap the [AppCoordinator] for easier
 * use and access on the iOS side.
 */
@Suppress("unused")
class AppCoordinatorHelper : KoinComponent {

    private val appCoordinator: AppCoordinator by inject()
    private val coroutineScope: CoroutineScope by inject()

    /**
     * iOS-friendly observation method for the signed-in user's ID (null when signed out).
     * Navigation doesn't come from here: `AppCoordinator` sends it through the `Navigator`.
     *
     * Returns a [Closeable] that can be used to cancel the observation.
     */
    fun observeUserId(callback: (String?) -> Unit): Closeable {
        val job = appCoordinator.userId.onEach { callback(it) }.launchIn(coroutineScope)
        return Closeable { job.cancel() }
    }

    fun onUpdateApp() = appCoordinator.onUpdateApp()

    fun onPushTokenChanged(token: String) = appCoordinator.onPushTokenChanged(token)

    fun onNotificationPermissionGranted() = appCoordinator.onNotificationPermissionGranted()

    fun onNotificationOpened(payload: Map<String, String>) = appCoordinator.onNotificationOpened(payload)
}
