package com.ivangarzab.kluvs.app

import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * Wraps [PushNotificationManager] for Swift (`PushNotificationDelegate`). Resolves the Manager as
 * soon as it's created, not on first use, because the Manager has to be running from launch to
 * register the push token on sign-in.
 */
@Suppress("unused")
class PushNotificationManagerHelper : KoinComponent {

    private val manager: PushNotificationManager = get()

    fun onPushTokenChanged(token: String) = manager.onPushTokenChanged(token)

    fun onNotificationOpened(payload: Map<String, String>) = manager.onNotificationOpened(payload)
}
