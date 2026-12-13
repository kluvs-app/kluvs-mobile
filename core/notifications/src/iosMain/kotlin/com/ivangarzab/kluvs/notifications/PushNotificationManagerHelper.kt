package com.ivangarzab.kluvs.notifications

import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Wraps [PushNotificationManager] for Swift (`PushNotificationDelegate`), which hands it what iOS
 * reports: a new FCM token, and a tapped notification's data.
 */
@Suppress("unused")
class PushNotificationManagerHelper : KoinComponent {

    private val manager: PushNotificationManager by inject()

    fun onPushTokenChanged(token: String) = manager.onPushTokenChanged(token)

    fun onNotificationOpened(data: Map<String, String>) = manager.onNotificationOpened(data)
}
