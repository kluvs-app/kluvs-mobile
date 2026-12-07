package com.ivangarzab.kluvs.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.app.AppCoordinator
import org.koin.android.ext.android.inject

/**
 * Receives FCM events: a new token for this device, and messages that arrive while the app is in
 * the foreground (FCM shows background ones in the tray itself).
 */
class KluvsMessagingService : FirebaseMessagingService() {

    private val appCoordinator: AppCoordinator by inject()

    override fun onNewToken(token: String) {
        Bark.i("FCM issued a new push token")
        appCoordinator.onPushTokenChanged(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        Bark.i("Push notification received in the foreground (type: ${message.data["type"]})")
        // The server sends the club name as the title and its own body: show what arrives
        PushNotifications.show(
            context = this,
            title = message.notification?.title,
            body = message.notification?.body,
            data = message.data
        )
    }
}
